package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.bullet.Bullets;
import net.industrialnexus.steelworks.item.bullet.PotionBullet;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Encher o cartucho de frasco ({@code PotionBulletFillRecipe}): um cartucho e uma poção, soltos na bancada, dão um
 * cartucho com a poção. O frasco de arremesso ou persistente dá o cartucho do mesmo tipo.
 */
public class PotionBulletFillRecipe extends CustomRecipe {
    public static final PotionBulletFillRecipe INSTANCE = new PotionBulletFillRecipe();
    public static final MapCodec<PotionBulletFillRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, PotionBulletFillRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<PotionBulletFillRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("potion_bullet_fill"), SERIALIZER);
    }

    private static boolean isPotionBullet(ItemStack stack) {
        return stack.getItem() instanceof BulletItem bullet && bullet.type() == Bullets.POTION;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        boolean hasBullet = false, hasPotion = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (isPotionBullet(stack)) {
                if (hasBullet) return false;
                hasBullet = true;
            } else {
                if (!(stack.getItem() instanceof PotionItem) || hasPotion) return false;
                hasPotion = true;
            }
        }
        return hasBullet && hasPotion;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack bullet = ItemStack.EMPTY, potion = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (bullet.isEmpty() && isPotionBullet(stack)) bullet = stack;
            else if (potion.isEmpty() && stack.getItem() instanceof PotionItem) potion = stack;
        }
        if (bullet.isEmpty() || potion.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = bullet.copyWithCount(1);
        out.set(DataComponents.POTION_CONTENTS, potion.get(DataComponents.POTION_CONTENTS));
        PotionBullet.Kind kind = PotionBullet.Kind.of(potion);
        if (kind != null) out.set(SWComponents.POTION_BULLET_KIND.get(), kind);
        else out.remove(SWComponents.POTION_BULLET_KIND.get());
        return out;
    }

    @Override
    public RecipeSerializer<PotionBulletFillRecipe> getSerializer() {
        return SERIALIZER;
    }
}
