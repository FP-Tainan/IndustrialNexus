package net.industrialnexus.steelworks.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.industrialnexus.steelworks.network.ScrollwheelPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

/**
 * A troca das ferramentas de rodinha ({@code ClientEventHandler} do IE): agachado, a rodinha do mouse com uma delas na
 * mão principal avisa o servidor em vez de trocar de casa na barra; a tecla de troca (sem tecla de fábrica, como no IE)
 * faz o mesmo para a frente.
 */
public final class ScrollwheelClient {
    /** {@code keybind_chemthrowerSwitch}: no IE ela nasceu para o lança-químicos e serve a todas. */
    private static KeyMapping toolSwitch;

    private ScrollwheelClient() {}

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(Steelworks.id("steelworks"));
        toolSwitch = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.industrialnexus.tool_switch", InputConstants.UNKNOWN.getValue(),
                category));
        ZoomClient.register(category);
        MagnetClient.register(category);
        ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
            while (toolSwitch.consumeClick()) {
                if (minecraft.player != null && minecraft.player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ScrollwheelTool tool
                        && tool.switchesByKey()) {
                    ClientPlayNetworking.send(new ScrollwheelPayload(true));
                }
            }
        });
    }

    /** A rodinha no jogo (sem tela aberta); {@code true} quando foi para a ferramenta. Com a luneta ligada, vai só para ela. */
    public static boolean onScroll(double delta) {
        if (ZoomClient.zooming()) return ZoomClient.onScroll(delta);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || delta == 0.0 || !player.isShiftKeyDown()) return false;
        if (!(player.getItemInHand(InteractionHand.MAIN_HAND).getItem() instanceof ScrollwheelTool)) return false;
        ClientPlayNetworking.send(new ScrollwheelPayload(delta < 0.0));
        return true;
    }
}
