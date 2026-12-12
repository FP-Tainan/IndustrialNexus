package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.PowerpackItem;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

/**
 * Prender e soltar a mochila acumuladora do peitoral na bancada ({@code PowerpackRecipe}): a mochila com um peitoral sem
 * mochila dá o peitoral com ela presa; o peitoral com mochila, sozinho, dá o peitoral solto e devolve a mochila na grade.
 */
public class PowerpackAttachRecipe extends CustomRecipe {
    public static final PowerpackAttachRecipe INSTANCE = new PowerpackAttachRecipe();
    public static final MapCodec<PowerpackAttachRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, PowerpackAttachRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<PowerpackAttachRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    /** {@code powerpackForbidAttach}: peitorais em que a mochila não prende. */
    public static final TagKey<Item> FORBID_ATTACH = TagKey.create(Registries.ITEM, Steelworks.id("powerpack/forbid_attach"));

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("powerpack_attach"), SERIALIZER);
    }

    /**
     * {@code isValidArmor}: peça de armadura do peito (na 26.4 não há {@code ArmorItem}: o que se veste no peito e dá
     * armadura), fora a própria mochila e o rótulo de proibidos.
     */
    public static boolean isValidArmor(ItemStack stack) {
        if (stack.getItem() instanceof PowerpackItem || stack.is(FORBID_ATTACH)) return false;
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != EquipmentSlot.CHEST) return false;
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .anyMatch(entry -> entry.attribute().value() == Attributes.ARMOR.value());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack powerpack = ItemStack.EMPTY;
        ItemStack armor = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (powerpack.isEmpty() && stack.getItem() instanceof PowerpackItem) {
                powerpack = stack;
            } else {
                if (!armor.isEmpty() || !isValidArmor(stack)) return false;
                armor = stack;
            }
        }
        return !armor.isEmpty() && armor.has(SWComponents.CONTAINED_POWERPACK.get()) == powerpack.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack powerpack = ItemStack.EMPTY;
        ItemStack armor = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (powerpack.isEmpty() && stack.getItem() instanceof PowerpackItem) powerpack = stack;
            else if (armor.isEmpty() && isValidArmor(stack)) armor = stack;
        }
        if (!powerpack.isEmpty() && !armor.has(SWComponents.CONTAINED_POWERPACK.get())) {
            ItemStack output = armor.copy();
            output.set(SWComponents.CONTAINED_POWERPACK.get(), powerpack.copyWithCount(1));
            return output;
        }
        if (armor.has(SWComponents.CONTAINED_POWERPACK.get())) {
            ItemStack output = armor.copy();
            output.remove(SWComponents.CONTAINED_POWERPACK.get());
            return output;
        }
        return ItemStack.EMPTY;
    }

    /** O peitoral que solta a mochila deixa a mochila na casa dele. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < remaining.size(); i++) {
            ItemStack attached = input.getItem(i).get(SWComponents.CONTAINED_POWERPACK.get());
            if (attached != null) remaining.set(i, attached.copy());
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<PowerpackAttachRecipe> getSerializer() {
        return SERIALIZER;
    }
}
