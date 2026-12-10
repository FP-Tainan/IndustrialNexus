package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.nexus.Fuel;
import net.industrialnexus.steelworks.menu.AlloyKilnMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Forno de liga ({@code AlloySmelterLogic}): duas entradas, em qualquer ordem, viram a liga; queima qualquer
 * combustível de fornalha.
 */
public class AlloyKilnBlockEntity extends StoneFurnaceBlockEntity<SWRecipes.Alloy> {
    public static final int INPUT_A = 0;
    public static final int INPUT_B = 1;
    public static final int FUEL_SLOT = 2;
    public static final int OUTPUT_SLOT = 3;

    public AlloyKilnBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ALLOY_KILN.get(), pos, state, 4, FUEL_SLOT, new int[]{INPUT_A, INPUT_B}, new int[]{OUTPUT_SLOT});
    }

    @Override
    protected SWRecipes.@Nullable Alloy findRecipe() {
        return SWRecipes.alloy(this.inventory.getItem(INPUT_A), this.inventory.getItem(INPUT_B));
    }

    @Override
    protected int burnTimeOf(ItemStack fuel) {
        return Fuel.burnTime(this, fuel);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_A, INPUT_B -> true;
            case FUEL_SLOT -> Fuel.isFuel(stack);
            default -> false;
        };
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new AlloyKilnMenu(containerId, inventory, this);
    }
}
