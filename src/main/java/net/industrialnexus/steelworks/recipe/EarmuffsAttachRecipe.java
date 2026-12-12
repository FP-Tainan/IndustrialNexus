package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.EarmuffsItem;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;

/**
 * Prender e soltar o protetor de ouvido do capacete na bancada ({@code EarmuffsRecipe}): o protetor com um capacete sem
 * protetor dá o capacete com ele preso; o capacete com protetor, sozinho, dá o capacete solto e devolve o protetor na
 * grade.
 */
public class EarmuffsAttachRecipe extends CustomRecipe {
    public static final EarmuffsAttachRecipe INSTANCE = new EarmuffsAttachRecipe();
    public static final MapCodec<EarmuffsAttachRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, EarmuffsAttachRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<EarmuffsAttachRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("earmuffs_attach"), SERIALIZER);
    }

    /**
     * {@code ArmorItem} da cabeça: na 26.4 é o que se veste na cabeça e dá armadura (o casco de tartaruga entra; a
     * abóbora e as cabeças, não).
     */
    public static boolean isHelmet(ItemStack stack) {
        if (stack.getItem() instanceof EarmuffsItem) return false;
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != EquipmentSlot.HEAD) return false;
        return stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
                .anyMatch(entry -> entry.attribute().value() == Attributes.ARMOR.value());
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack earmuffs = ItemStack.EMPTY;
        ItemStack armor = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (earmuffs.isEmpty() && stack.getItem() instanceof EarmuffsItem) {
                earmuffs = stack;
            } else {
                if (!armor.isEmpty() || !isHelmet(stack)) return false;
                armor = stack;
            }
        }
        return !armor.isEmpty() && armor.has(SWComponents.CONTAINED_EARMUFF.get()) == earmuffs.isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack earmuffs = ItemStack.EMPTY;
        ItemStack armor = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (earmuffs.isEmpty() && stack.getItem() instanceof EarmuffsItem) earmuffs = stack;
            else if (armor.isEmpty() && isHelmet(stack)) armor = stack;
        }
        if (!earmuffs.isEmpty()) {
            if (armor.isEmpty()) return earmuffs.copy();
            ItemStack output = armor.copy();
            output.set(SWComponents.CONTAINED_EARMUFF.get(), earmuffs.copyWithCount(1));
            return output;
        }
        if (armor.has(SWComponents.CONTAINED_EARMUFF.get())) {
            ItemStack output = armor.copy();
            output.remove(SWComponents.CONTAINED_EARMUFF.get());
            return output;
        }
        return ItemStack.EMPTY;
    }

    /** O capacete que solta o protetor deixa o protetor na casa dele. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = super.getRemainingItems(input);
        for (int i = 0; i < remaining.size(); i++) {
            ItemStack attached = input.getItem(i).get(SWComponents.CONTAINED_EARMUFF.get());
            if (attached != null) remaining.set(i, attached.copy());
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<EarmuffsAttachRecipe> getSerializer() {
        return SERIALIZER;
    }
}
