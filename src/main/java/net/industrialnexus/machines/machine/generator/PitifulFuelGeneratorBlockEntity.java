package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Gerador de combustível lamentável: só queima madeira (troncos, tábuas, lajes, escadas, cercas, portões, portas e
 * gravetos). Até 15 FE/t = 1.500 CW, sai a 220 MV.
 */
public class PitifulFuelGeneratorBlockEntity extends FuelGeneratorBlockEntity {
    public PitifulFuelGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.PITIFUL_FUEL_GENERATOR.get(), pos, state, 15);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return isFuel(stack) && (stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS) || stack.is(ItemTags.WOODEN_SLABS)
                || stack.is(ItemTags.WOODEN_STAIRS) || stack.is(ItemTags.WOODEN_FENCES) || stack.is(ItemTags.FENCE_GATES)
                || stack.is(ItemTags.WOODEN_DOORS) || stack.is(Items.STICK));
    }
}
