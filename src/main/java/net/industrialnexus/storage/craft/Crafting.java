package net.industrialnexus.storage.craft;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.network.StorageNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Uma fabricação de padrão feita direto na rede: tira os ingredientes, põe o resultado e o que a receita devolve. */
public final class Crafting {
    private Crafting() {}

    /** De onde uma fabricação tira os ingredientes e onde põe o que faz. */
    public interface Stock {
        /** Tira até {@code amount}; devolve quanto saiu (ou sairia, simulando). */
        long take(ItemVariant variant, long amount, boolean simulate);

        void give(ItemVariant variant, long amount);
    }

    /** A rede como estoque: o que não couber nela cai no chão em {@code overflow}. */
    public static Stock networkStock(ServerLevel level, StorageNetwork network, BlockPos overflow) {
        return new Stock() {
            @Override
            public long take(ItemVariant variant, long amount, boolean simulate) {
                return network.extract(variant, amount, simulate);
            }

            @Override
            public void give(ItemVariant variant, long amount) {
                long left = amount - network.insert(variant, amount, false);
                while (left > 0) {
                    int drop = (int) Math.min(left, variant.toStack().getMaxStackSize());
                    Block.popResource(level, overflow, variant.toStack(drop));
                    left -= drop;
                }
            }
        };
    }

    /** O que a grade do padrão dá hoje, pelas receitas do jogo; vazio se não é mais uma receita. */
    public static ItemStack result(ServerLevel level, CraftPattern pattern) {
        CraftingInput input = pattern.input();
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        return recipe.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    /**
     * Faz uma fabricação. Devolve falso, sem mexer em nada, se a receita não vale mais ou falta ingrediente. O que
     * não couber na rede cai no chão em {@code overflow}.
     */
    public static boolean craftOnce(ServerLevel level, StorageNetwork network, CraftPattern pattern, BlockPos overflow) {
        return craftOnce(level, networkStock(level, network, overflow), pattern);
    }

    /** O mesmo, tirando de {@code stock} e pondo nele. */
    public static boolean craftOnce(ServerLevel level, Stock stock, CraftPattern pattern) {
        CraftingInput input = pattern.input();
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isEmpty()) return false;
        ItemStack result = recipe.get().value().assemble(input);
        if (result.isEmpty()) return false;
        Map<ItemVariant, Long> needs = pattern.needs();
        for (Map.Entry<ItemVariant, Long> need : needs.entrySet()) {
            if (stock.take(need.getKey(), need.getValue(), true) < need.getValue()) return false;
        }
        List<ItemStack> made = new ArrayList<>();
        made.add(result);
        for (ItemStack remaining : recipe.get().value().getRemainingItems(input)) {
            if (!remaining.isEmpty()) made.add(remaining.copy());
        }
        needs.forEach((variant, amount) -> stock.take(variant, amount, false));
        for (ItemStack stack : made) stock.give(ItemVariant.of(stack), stack.getCount());
        return true;
    }
}
