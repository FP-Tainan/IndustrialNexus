package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.menu.SqueezerMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Espremedora ({@code SqueezerLogic} do IE): sementes viram óleo vegetal; o pistão de cima sobe e desce trabalhando. */
public class SqueezerBlockEntity extends FluidProcessBlockEntity {
    /** {@code tickClient}: o pistão anda 1/32 por tick entre 0 e 11/16. */
    public static final float PISTON_STEP = 0.03125F;
    public static final float PISTON_TOP = 0.6875F;

    private float piston = PISTON_TOP;
    private boolean pistonDown = true;

    /** {@code tickClient}: parado, o pistão sobe até o topo; trabalhando, desce e sobe sem parar. */
    @Override
    public void clientTick() {
        if (!isActive()) {
            this.piston = Math.min(PISTON_TOP, this.piston + PISTON_STEP);
            return;
        }
        this.piston = this.pistonDown ? Math.max(0.0F, this.piston - PISTON_STEP) : Math.min(PISTON_TOP, this.piston + PISTON_STEP);
        if (this.piston <= 0.0F && this.pistonDown) this.pistonDown = false;
        else if (this.piston >= PISTON_TOP && !this.pistonDown) this.pistonDown = true;
    }

    public float piston() {
        return this.piston;
    }

    public SqueezerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SQUEEZER.get(), pos, state);
    }

    @Override
    protected SWRecipes.@Nullable Squeezer recipe(ItemStack stack) {
        return SWRecipes.squeezer(stack);
    }

    @Override
    protected SWRecipes.@Nullable Squeezer recipe(Identifier id) {
        return SWRecipes.squeezer(id);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SqueezerMenu(id, inventory, this);
    }
}
