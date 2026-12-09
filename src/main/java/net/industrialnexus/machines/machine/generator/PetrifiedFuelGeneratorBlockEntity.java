package net.industrialnexus.machines.machine.generator;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Gerador de combustível petrificado: aceita qualquer combustível da fornalha que renda pelo menos 1 FE/t, menos
 * balde de lava e recipientes de fluido. Até 800 FE/t (bloco de carvão) = 80.000 CW, sai a 2.400 MV.
 */
public class PetrifiedFuelGeneratorBlockEntity extends FuelGeneratorBlockEntity {
    public PetrifiedFuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.PETRIFIED_FUEL_GENERATOR.get(), pos, state, 800);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return isFuel(stack) && !stack.is(Items.LAVA_BUCKET) && burnTime(stack) / TIME_MODIFIER > 0
                && FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) == null;
    }
}
