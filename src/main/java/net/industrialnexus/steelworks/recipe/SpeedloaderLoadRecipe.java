package net.industrialnexus.steelworks.recipe;

import com.mojang.serialization.MapCodec;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.SpeedloaderItem;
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
 * Carregar o carregador rápido na bancada ({@code SpeedloaderLoadRecipe}): os cartuchos nas oito casas em volta dele
 * entram nas câmaras, a partir da de cima e no sentido do relógio; casa já ocupada no carregador não aceita outro.
 */
public class SpeedloaderLoadRecipe extends CustomRecipe {
    public static final SpeedloaderLoadRecipe INSTANCE = new SpeedloaderLoadRecipe();
    public static final MapCodec<SpeedloaderLoadRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, SpeedloaderLoadRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<SpeedloaderLoadRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);
    /** {@code offsetPattern}: a volta em x; a de y é a mesma, seis casas adiante. */
    private static final byte[] OFFSET_PATTERN = {0, 1, 1, 1, 0, -1, -1, -1};

    public static void register() {
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Steelworks.id("speedloader_load"), SERIALIZER);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        int speedloaderX = -1, speedloaderY = -1;
        boolean hasSpeedloader = false, hasBullets = false;
        NonNullList<ItemStack> loaded = null;
        int width = input.width();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof SpeedloaderItem speedloader) {
                if (hasSpeedloader) return false;
                if (!SpeedloaderItem.isEmpty(stack)) loaded = speedloader.loadedBullets(stack);
                speedloaderX = i % width;
                speedloaderY = i / width;
                hasSpeedloader = true;
            } else {
                if (!(stack.getItem() instanceof BulletItem)) return false;
                hasBullets = true;
            }
        }
        if (!hasSpeedloader || !hasBullets) return false;
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).isEmpty()) continue;
            int dy = i / width - speedloaderY;
            int dx = i % width - speedloaderX;
            if (dy == 0 && dx == 0) continue;
            if (Math.abs(dy) > 1 || Math.abs(dx) > 1) return false;
            // a câmara que essa casa enche, na conta do IE
            if (loaded != null && !loaded.get(3 + (dx <= 0 && (dx != 0 || dy >= 0) ? -1 : 1) * (dx + dy - 2)).isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        int width = input.width(), height = input.height();
        ItemStack speedloader = ItemStack.EMPTY;
        int speedloaderX = -1, speedloaderY = -1;
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).getItem() instanceof SpeedloaderItem) {
                speedloader = input.getItem(i);
                speedloaderX = i % width;
                speedloaderY = i / width;
                break;
            }
        }
        if (speedloader.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = speedloader.copy();
        NonNullList<ItemStack> fill = ((SpeedloaderItem) out.getItem()).loadedBullets(out);
        for (int i = 0; i < SpeedloaderItem.BULLETS; i++) {
            int y = speedloaderY + OFFSET_PATTERN[(i + 6) % 8];
            if (y < 0 || y >= height) continue;
            int x = speedloaderX + OFFSET_PATTERN[i];
            if (x < 0 || x >= width) continue;
            ItemStack bullet = input.getItem(width * y + x);
            if (!bullet.isEmpty()) fill.set(i, bullet.copyWithCount(1));
        }
        SpeedloaderItem.setBullets(out, fill);
        return out;
    }

    @Override
    public RecipeSerializer<SpeedloaderLoadRecipe> getSerializer() {
        return SERIALIZER;
    }
}
