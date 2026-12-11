package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.FluidPlacerBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;

/**
 * A saída de fluido ({@code FluidPlacerBlockEntity} do IE): tanque de 4 baldes. A cada 16 tiques, com um balde no
 * tanque, põe uma fonte na casa vazia mais baixa ligada às faces de saída (até 64 blocos de distância), atravessando o
 * próprio fluido já posto; a cada 512 tiques refaz a busca. Um sinal de redstone desliga.
 */
public class FluidPlacerBlockEntity extends BlockEntity {
    public static final long TANK = 4 * FluidConstants.BUCKET;

    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return TANK;
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    /** {@code makeFluidInput}: só entra. */
    private final Storage<FluidVariant> input = FilteringStorage.insertOnlyOf(this.tank);
    private boolean redstoneInverted;
    private int tickCount;
    private final Set<BlockPos> checkedPositions = new HashSet<>();
    private final TreeMap<Integer, Queue<BlockPos>> layers = new TreeMap<>();
    private final Queue<BlockPos> tempFluids = new ArrayDeque<>();

    public FluidPlacerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FLUID_PLACER.get(), pos, state);
    }

    /** O que se vê por {@code side}: o tanque, só pelas faces de entrada (ou sem lado). */
    public @Nullable Storage<FluidVariant> storage(@Nullable Direction side) {
        return side == null || FluidPlacerBlock.config(getBlockState(), side) == SideConfig.INPUT ? this.input : null;
    }

    public void serverTick() {
        if (this.level == null || this.level.hasNeighborSignal(this.worldPosition) != this.redstoneInverted) return;
        if (this.tickCount % 16 == 0) {
            if (this.tickCount % 512 == 0) prepareAreaCheck();
            if (this.tank.amount >= FluidConstants.BUCKET && !this.layers.isEmpty()) {
                Queue<BlockPos> lowest = this.layers.firstEntry().getValue();
                if (lowest != null && !lowest.isEmpty()) {
                    BlockPos target = lowest.poll();
                    if (canFill(target) && placeable() && place(target)) {
                        addConnectedSpaces(target);
                        handleTempFluids();
                    }
                } else {
                    this.layers.pollFirstEntry();
                }
            }
        }
        this.tickCount++;
    }

    private Fluid tankFluid() {
        return this.tank.variant.getFluid();
    }

    /** {@code canBePlacedInLevel}: o fluido tem bloco. */
    private boolean placeable() {
        return !tankFluid().defaultFluidState().createLegacyBlock().isAir();
    }

    /** Põe um balde: o balde do fluido se esvazia na casa ({@code BucketItem.emptyContents}). */
    private boolean place(BlockPos pos) {
        if (this.tank.amount < FluidConstants.BUCKET) return false;
        Item item = BuiltInRegistries.ITEM.getValue(tankFluid().getBucket());
        if (!(item instanceof BucketItem bucket)) return false;
        if (!bucket.emptyContents(null, this.level, pos, null)) return false;
        try (Transaction transaction = Transaction.openOuter()) {
            this.tank.extract(this.tank.variant, FluidConstants.BUCKET, transaction);
            transaction.commit();
        }
        bucket.checkExtraContent(null, this.level, new ItemStack(item), pos);
        return true;
    }

    public void prepareAreaCheck() {
        this.checkedPositions.clear();
        this.layers.clear();
        this.tempFluids.clear();
        addConnectedSpaces(this.worldPosition);
        handleTempFluids();
    }

    /** As casas em volta (menos a de cima); da própria saída, só pelas faces de saída. */
    private void addConnectedSpaces(BlockPos pos) {
        for (Direction facing : Direction.values()) {
            if (facing == Direction.UP) continue;
            if (pos.equals(this.worldPosition) && FluidPlacerBlock.config(getBlockState(), facing) != SideConfig.OUTPUT) continue;
            addToQueue(pos.relative(facing));
        }
    }

    private void addToQueue(BlockPos pos) {
        if (this.level == null || this.level.isOutsideBuildHeight(pos) || !this.checkedPositions.add(pos)
                || pos.distSqr(this.worldPosition) >= 4096.0) return;
        if (fluidMatches(pos)) this.tempFluids.add(pos);
        if (canFill(pos)) this.layers.computeIfAbsent(pos.getY(), y -> new ArrayDeque<>()).add(pos);
    }

    private boolean fluidMatches(BlockPos pos) {
        if (!this.level.isLoaded(pos) || this.tank.variant.isBlank()) return false;
        return this.level.getBlockState(pos).getFluidState().getType() == tankFluid();
    }

    /** Casa que não é fonte e não é sólida, ou que aceita o fluido dentro (a que se encharca). */
    private boolean canFill(BlockPos pos) {
        if (!this.level.isLoaded(pos)) return false;
        BlockState state = this.level.getBlockState(pos);
        if (state.getFluidState().isSource()) return false;
        boolean canFill = !state.isSolid();
        if (!canFill && state.getBlock() instanceof LiquidBlockContainer container) {
            canFill = container.canPlaceLiquid(null, this.level, pos, state, tankFluid().defaultFluidState());
        }
        return canFill;
    }

    private void handleTempFluids() {
        while (!this.tempFluids.isEmpty()) addConnectedSpaces(this.tempFluids.poll());
    }

    /** A chave de fenda: devolve se ficou invertido. */
    public boolean toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
        return this.redstoneInverted;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    public void setFluid(FluidVariant variant, long amount) {
        this.tank.variant = amount <= 0 ? FluidVariant.blank() : variant;
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        if (this.tank.amount > 0) output.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        StoredFluid fluid = input.read("Fluid", StoredFluid.CODEC).orElse(null);
        if (fluid == null) setFluid(FluidVariant.blank(), 0);
        else setFluid(fluid.variant(), fluid.amount());
    }
}
