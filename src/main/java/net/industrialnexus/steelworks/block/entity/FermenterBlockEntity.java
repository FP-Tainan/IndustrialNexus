package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.menu.FermenterMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * Fermentador de etanol ({@code FermenterLogic} do IE): frutas, batatas, cana e mel viram etanol. Ao contrário da
 * espremedora, com o sinal de redstone desligando ele também não enfileira nem despeja; trabalhando, borbulha.
 */
public class FermenterBlockEntity extends FluidProcessBlockEntity {
    /** O borbulhar ({@code MultiblockSound} do IE), ligado pelo cliente. */
    public static Consumer<FermenterBlockEntity> clientSound = fermenter -> {};

    @Override
    protected boolean outputsNeedRedstone() {
        return true;
    }

    @Override
    public void clientTick() {
        clientSound.accept(this);
    }

    public boolean working() {
        return isActive();
    }

    public FermenterBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FERMENTER.get(), pos, state);
    }

    @Override
    protected SWRecipes.@Nullable Squeezer recipe(ItemStack stack) {
        return SWRecipes.fermenter(stack);
    }

    @Override
    protected SWRecipes.@Nullable Squeezer recipe(Identifier id) {
        return SWRecipes.fermenter(id);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FermenterMenu(id, inventory, this);
    }
}
