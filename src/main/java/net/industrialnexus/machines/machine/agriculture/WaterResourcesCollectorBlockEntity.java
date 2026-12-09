package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Pescador de recursos ({@code WaterResourcesCollectorTile}): em cima de uma piscina 3×3 de água parada, pesca com a
 * tabela de pesca do Minecraft. Em 25% das operações não pesca nada (como no original). 5.000 FE a 80 FE/t.
 */
public class WaterResourcesCollectorBlockEntity extends WorkingAreaMachineBlockEntity {
    private final MachineInventory output;

    public WaterResourcesCollectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.WATER_RESOURCES_COLLECTOR.get(), pos, state, 5_000, 80, RangeType.UP, 1, 0, false);
        this.output = addInventory("output", 18, DyeColor.GREEN, 54, 25, 6, stack -> false, true);
    }

    /** Piscina 3×3 logo abaixo da máquina (o livro do original pede 3×3; o código olhava só o bloco de baixo). */
    @Override
    protected AABB adjustArea(AABB area) {
        BlockPos pos = this.worldPosition;
        return new AABB(pos.getX() - 1, pos.getY() - 1, pos.getZ() - 1, pos.getX() + 2, pos.getY(), pos.getZ() + 2);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        if (serverLevel.getRandom().nextBoolean() && serverLevel.getRandom().nextBoolean()) return 1;
        for (BlockPos pos : areaPositions()) {
            FluidState fluid = serverLevel.getFluidState(pos);
            if (!fluid.is(Fluids.WATER) || !fluid.isSource()) return 0;
        }
        LootParams params = new LootParams.Builder(serverLevel)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(this.worldPosition.below()))
                .withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD))
                .create(LootContextParamSets.FISHING);
        for (ItemStack stack : serverLevel.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params)) {
            this.output.insert(stack, false);
        }
        return 1;
    }

    public MachineInventory output() {
        return this.output;
    }
}
