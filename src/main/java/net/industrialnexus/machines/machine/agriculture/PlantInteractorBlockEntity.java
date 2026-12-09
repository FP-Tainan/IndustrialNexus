package net.industrialnexus.machines.machine.agriculture;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Catador de plantas e frutas ({@code PlantInteractorTile}): clica com a mão vazia nas plantas das colunas da área (5
 * de altura) e guarda o que sai (bagas, cacau...), fazendo 10 CL de lodo por item. 400 FE por operação a 40 FE/t.
 */
public class PlantInteractorBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int SLUDGE_PER_ITEM = 10;

    private final MachineTank sludge;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public PlantInteractorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.PLANT_INTERACTOR.get(), pos, state, 400, 40, RangeType.FRONT, 11, 4, true);
        this.sludge = addTank("sludge", 8_000, DyeColor.BLACK, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.SLUDGE)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.ORANGE, 93, 25, 4, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.sludge);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        List<BlockPos> positions = areaPositions();
        int columns = positions.size() / (areaHeight() + 1);
        if (this.pointer >= columns) this.pointer = 0;
        boolean worked = false;
        if (this.pointer < columns) {
            BlockPos base = positions.get(this.pointer);
            for (int dy = 0; dy <= areaHeight(); dy++) {
                BlockPos plant = base.above(dy);
                BlockState state = serverLevel.getBlockState(plant);
                if (!(state.getBlock() instanceof BonemealableBlock) || !IMFakePlayer.canBreak(serverLevel, plant)) continue;
                FakePlayer player = IMFakePlayer.get(serverLevel, plant.above());
                player.getInventory().clearContent();
                state.useWithoutItem(serverLevel, player, new BlockHitResult(Vec3.atCenterOf(plant), Direction.UP, plant, false));
                int items = 0;
                for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
                    if (stack.isEmpty()) continue;
                    items += stack.getCount();
                    this.output.insert(stack.copy(), false);
                }
                player.getInventory().clearContent();
                for (ItemEntity entity : serverLevel.getEntitiesOfClass(ItemEntity.class, new AABB(plant).inflate(1.5), e -> e.getAge() < 2)) {
                    items += entity.getItem().getCount();
                    this.output.insert(entity.getItem().copy(), false);
                    entity.discard();
                }
                if (items > 0) {
                    this.sludge.fill(IMFluids.fluid(IMFluids.Kind.SLUDGE), (long) SLUDGE_PER_ITEM * items * MachineTank.MB);
                    worked = true;
                }
            }
        }
        this.pointer++;
        return worked ? 1 : 0.1F;
    }

    public MachineInventory output() {
        return this.output;
    }

    public MachineTank sludge() {
        return this.sludge;
    }
}
