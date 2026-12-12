package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.JerrycanItem;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Encher pela bancada com o galão ({@code JerrycanRefillRecipe}): o galão com fluido e um outro recipiente que ainda não
 * está cheio e aceita aquele fluido (a furadeira, a serra, o lança-químicos, um balde vazio...). O resultado é o
 * recipiente com o que coube, e o galão fica na grade com isso a menos.
 */
public class JerrycanRefillRecipe extends CustomRecipe {
    public static final JerrycanRefillRecipe INSTANCE = new JerrycanRefillRecipe();
    public static final MapCodec<JerrycanRefillRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, JerrycanRefillRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<JerrycanRefillRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("jerrycan_refill"), SERIALIZER);
    }

    /** {@code getComponents}: o primeiro galão com fluido e o outro recipiente; a terceira coisa desfaz o par. */
    private static ItemStack[] components(CraftingInput input) {
        ItemStack[] found = {ItemStack.EMPTY, ItemStack.EMPTY};
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (found[0].isEmpty() && stack.getItem() instanceof JerrycanItem && ItemFluidStorage.amount(stack) > 0) {
                found[0] = stack;
            } else {
                if (!found[1].isEmpty() || storage(stack.copyWithCount(1)) == null) return found;
                found[1] = stack;
            }
        }
        return found;
    }

    /** O tanque de um recipiente solto (sem inventário por trás): o que se faz nele fica na cópia. */
    private static Storage<FluidVariant> storage(ItemStack stack) {
        return ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack[] found = components(input);
        if (found[0].isEmpty() || found[1].isEmpty() || input.ingredientCount() != 2) return false;
        return fill(found[0], found[1]).amount > 0;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack[] found = components(input);
        if (found[0].isEmpty() || found[1].isEmpty()) return ItemStack.EMPTY;
        return fill(found[0], found[1]).container;
    }

    /** {@code getRemainingItems}: o galão fica, com o que foi para o recipiente a menos; o resto some. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = NonNullList.withSize(input.size(), ItemStack.EMPTY);
        ItemStack[] found = components(input);
        long moved = found[0].isEmpty() || found[1].isEmpty() ? 0 : fill(found[0], found[1]).amount;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack == found[0]) {
                ItemStack jerrycan = stack.copyWithCount(1);
                ItemFluidStorage.set(jerrycan, ItemFluidStorage.fluid(stack), ItemFluidStorage.amount(stack) - moved);
                remaining.set(i, jerrycan);
                break;
            }
        }
        return remaining;
    }

    private record Fill(ItemStack container, long amount) {
    }

    /**
     * {@code handler.fill}: o fluido do galão no recipiente, quanto couber. O recipiente que já tinha o tanque cheio, ou
     * que não aceita esse fluido, não enche nada.
     */
    private static Fill fill(ItemStack jerrycan, ItemStack target) {
        FluidVariant fluid = ItemFluidStorage.fluid(jerrycan);
        long available = ItemFluidStorage.amount(jerrycan);
        ItemStack[] held = {target.copyWithCount(1)};
        SingleSlotStorage<ItemVariant> slot = new SingleStackStorage() {
            @Override
            protected ItemStack getStack() {
                return held[0];
            }

            @Override
            protected void setStack(ItemStack stack) {
                held[0] = stack;
            }
        };
        Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
        if (storage == null) return new Fill(ItemStack.EMPTY, 0);
        long moved;
        try (Transaction transaction = Transaction.openOuter()) {
            moved = storage.insert(fluid, available, transaction);
            transaction.commit();
        }
        // cheio, ou com outro fluido, não entra nada: a receita não combina
        return moved <= 0 ? new Fill(ItemStack.EMPTY, 0) : new Fill(held[0], moved);
    }

    @Override
    public RecipeSerializer<JerrycanRefillRecipe> getSerializer() {
        return SERIALIZER;
    }
}
