package net.industrialnexus.machines.machine.world;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Bomba de fluido ({@code FluidPumpTile}): trava no primeiro fluido que achar embaixo dela e esvazia o lago de baixo
 * para cima, a camada de baixo primeiro e os blocos mais longe antes, trocando cada fonte por pedregulho. A área é
 * uma camada logo abaixo da bomba, que cresce com o addon de alcance. Termina quando a camada mais baixa chega na
 * altura da bomba. 1.000 FE por balde a 40 FE/t.
 */
public class FluidPumpBlockEntity extends WorkingAreaMachineBlockEntity {
    private final MachineTank tank;
    private @Nullable Fluid fluid;
    private boolean finished;
    private int lowestY = Integer.MIN_VALUE;
    private @Nullable PriorityQueue<BlockPos> queue;

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.FLUID_PUMP.get(), pos, state, 1_000, 40, RangeType.UP, 11, 1, true);
        this.tank = addTank("tank", 32_000, DyeColor.ORANGE, 50, 25, variant -> true, false, true);
    }

    /** Uma camada abaixo da bomba com meio-lado ceil(r²/2). */
    @Override
    public AABB workingArea() {
        int radius = radius();
        int half = (int) Math.ceil(radius * radius / 2.0F);
        return new AABB(this.worldPosition).move(0, -1, 0).inflate(half, 0, half);
    }

    /** Não soma ações com velocidade: um balde por operação. */
    @Override
    protected float performWork() {
        return work();
    }

    @Override
    protected void tickMachine() {
        if (this.fluid != null || this.level == null) return;
        FluidState below = this.level.getFluidState(this.worldPosition.below());
        if (below.isEmpty()) return;
        Fluid type = below.getType();
        this.fluid = type instanceof FlowingFluid flowing ? flowing.getSource() : type;
        setChanged();
    }

    private boolean isSameFluid(BlockPos pos) {
        return this.fluid != null && this.level != null && this.level.getFluidState(pos).getType().isSame(this.fluid);
    }

    private boolean isSource(BlockPos pos) {
        return this.level != null && this.level.getFluidState(pos).isSource();
    }

    @Override
    protected float work() {
        if (this.level == null || this.finished || this.fluid == null) return 0;
        if (this.tank.room() < FluidConstants.BUCKET) return 0;
        if (this.lowestY == this.worldPosition.getY()) {
            this.finished = true;
            this.queue = null;
            setChanged();
            return 0;
        }
        if (this.queue == null || this.queue.isEmpty()) fillCache();
        while (!this.queue.isEmpty() && (this.level.isOutsideBuildHeight(this.queue.peek()) || !isSameFluid(this.queue.peek()) || !isSource(this.queue.peek()))) {
            this.queue.poll();
        }
        BlockPos head = this.queue.poll();
        if (head == null) return 0;
        BlockState state = this.level.getBlockState(head);
        if (!(state.getBlock() instanceof BucketPickup pickup) || this.level.getBlockEntity(head) != null) return 0;
        if (pickup.pickupBlock(null, this.level, head, state).isEmpty()) return 0;
        if (this.level.getBlockState(head).isAir()) this.level.setBlockAndUpdate(head, Blocks.COBBLESTONE.defaultBlockState());
        this.tank.fill(FluidVariant.of(this.fluid), FluidConstants.BUCKET);
        return 1;
    }

    /** Acha a camada de fluido mais baixa embaixo da área e enfileira as fontes dela, as mais longe primeiro. */
    private void fillCache() {
        BlockPos pos = this.worldPosition;
        this.lowestY = pos.getY();
        for (BlockPos column : areaPositions()) {
            BlockPos cursor = column;
            while (isSameFluid(cursor) && cursor.getY() > this.level.getMinY()) cursor = cursor.below();
            if (cursor.getY() < this.lowestY) this.lowestY = cursor.getY();
        }
        this.lowestY += 1;
        int layer = this.lowestY;
        this.queue = new PriorityQueue<>(Comparator.<BlockPos>comparingDouble(p -> p.distSqr(new BlockPos(pos.getX(), layer, pos.getZ()))).reversed());
        for (BlockPos column : areaPositions()) {
            BlockPos candidate = new BlockPos(column.getX(), layer, column.getZ());
            if (isSameFluid(candidate)) this.queue.add(candidate);
        }
    }

    public MachineTank tank() {
        return this.tank;
    }

    public boolean finished() {
        return this.finished;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 && this.fluid != null ? BuiltInRegistries.FLUID.getId(this.fluid) + 1 : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(76, 30, menu -> menu.extra(0) == 0 ? Component.translatable("gui.industrialnexus.pump.no_filter")
                : Component.translatable("gui.industrialnexus.pump.filter", FluidVariantAttributes.getName(FluidVariant.of(BuiltInRegistries.FLUID.byId(menu.extra(0) - 1)))));
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        if (this.fluid != null) output.putString("fluid", BuiltInRegistries.FLUID.getKey(this.fluid).toString());
        output.putBoolean("finished", this.finished);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        Identifier id = Identifier.tryParse(input.getStringOr("fluid", ""));
        this.fluid = id == null ? null : BuiltInRegistries.FLUID.getOptional(id).orElse(null);
        this.finished = input.getBooleanOr("finished", false);
    }
}
