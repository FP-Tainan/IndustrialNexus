package net.industrialnexus.steelworks.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.industrialnexus.steelworks.client.render.WornGearLayer;
import net.industrialnexus.steelworks.item.EarmuffsItem;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/**
 * O protetor de ouvido no cliente ({@code EarmuffHandler} do IE): a cada tique, quanto cada categoria de som fica com o
 * protetor de quem joga, e o volume das que mudaram é refeito; a dica do capacete com protetor; e a camada que desenha o
 * protetor e o planador no corpo.
 */
public final class EarmuffsClient {
    private static final Map<SoundSource, Float> LAST_MULTIPLIERS = defaults();

    private EarmuffsClient() {}

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void register() {
        WornGearLayer.registerLayers();
        ClientTickEvents.START_CLIENT_TICK.register(EarmuffsClient::tick);
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> attachedTooltip(stack, lines));
        // {@code addIELayer}: os bichos de corpo humano, o suporte de armadura e o jogador
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof HumanoidMobRenderer || renderer instanceof ArmorStandRenderer || renderer instanceof AvatarRenderer) {
                helper.register(new WornGearLayer(renderer, context.getModelSet()));
            }
        });
    }

    private static Map<SoundSource, Float> defaults() {
        Map<SoundSource, Float> result = new EnumMap<>(SoundSource.class);
        for (SoundSource source : SoundSource.values()) result.put(source, 1.0F);
        return result;
    }

    /** {@code updateEarmuffMultipliers}: sem jogador não muda nada; o volume que fica nunca abaixo de 5%. */
    private static void tick(Minecraft minecraft) {
        if (minecraft.player == null) return;
        Map<SoundSource, Float> next = defaults();
        ItemStack earmuffs = EarmuffsItem.worn(minecraft.player);
        if (!earmuffs.isEmpty()) {
            EarmuffsItem.EarmuffData data = EarmuffsItem.data(earmuffs);
            for (SoundSource source : SoundSource.values()) {
                if (EarmuffsItem.CATEGORIES.contains(source.getName()) && data.affectedCategories().contains(source.getName())) {
                    next.put(source, Math.max(EarmuffsItem.MIN_MULTIPLIER, data.volumeMod()));
                }
            }
        }
        for (SoundSource source : SoundSource.values()) {
            if (LAST_MULTIPLIERS.get(source).floatValue() != next.get(source).floatValue()) {
                LAST_MULTIPLIERS.put(source, next.get(source));
                minecraft.getSoundManager().refreshCategoryVolume(source);
            }
        }
    }

    /** {@code getVolumeMultiplier}: quanto o som fica (a lista de sons ignorados do IE vem vazia). */
    public static float multiplier(SoundInstance sound) {
        return multiplier(sound.getSource());
    }

    public static float multiplier(SoundSource source) {
        return LAST_MULTIPLIERS.get(source);
    }

    /** {@code ClientEventHandler.onItemTooltip}: o nome do protetor preso, em cinza, no fim da dica do capacete. */
    private static void attachedTooltip(ItemStack stack, List<Component> lines) {
        ItemStack earmuffs = stack.get(SWComponents.CONTAINED_EARMUFF.get());
        if (earmuffs != null && !earmuffs.isEmpty()) lines.add(earmuffs.getHoverName().copy().withStyle(ChatFormatting.GRAY));
    }
}
