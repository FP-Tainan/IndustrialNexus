package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Alto-forno bruto ({@code BlastFurnaceLogic}): queima coque ou carvão vegetal e faz aço com escória. O aprimorado
 * herda daqui, com os pré-aquecedores e as saídas automáticas.
 */
public class CrudeBlastFurnaceBlockEntity extends StoneFurnaceBlockEntity<SWRecipes.BlastFurnace> {
    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int SLAG_SLOT = 3;

    public CrudeBlastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        this(SWBlockEntities.CRUDE_BLAST_FURNACE.get(), pos, state);
    }

    protected CrudeBlastFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, 4, FUEL_SLOT, new int[]{INPUT_SLOT}, new int[]{OUTPUT_SLOT, SLAG_SLOT});
    }

    @Override
    protected SWRecipes.@Nullable BlastFurnace findRecipe() {
        return SWRecipes.blastFurnace(this.inventory.getItem(INPUT_SLOT));
    }

    @Override
    protected int burnTimeOf(ItemStack fuel) {
        return SWRecipes.blastFuelTime(fuel);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> SWRecipes.isBlastFurnaceInput(stack);
            case FUEL_SLOT -> SWRecipes.blastFuelTime(stack) > 0;
            default -> false;
        };
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CrudeBlastFurnaceMenu(containerId, inventory, this);
    }
}
