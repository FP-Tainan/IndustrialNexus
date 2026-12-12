package net.industrialnexus.steelworks.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.item.PlatedShieldItem;
import net.industrialnexus.steelworks.network.MagnetEquipPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * A luva magnética do escudo ({@code onPlayerTick} do {@code ClientEventHandler} do IE): dois toques na tecla (de fábrica
 * o S, como no IE) em sete tiques trazem o escudo com a luva do inventário para a mão esquerda, ou o devolvem para a casa
 * de onde veio.
 */
public final class MagnetClient {
    private static KeyMapping magnetEquip;
    private static int toggleTimer;
    private static boolean wasDown;

    private MagnetClient() {}

    public static void register(KeyMapping.Category category) {
        magnetEquip = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.industrialnexus.magnet_equip", InputConstants.KEY_S, category));
        ClientTickEvents.END_CLIENT_TICK.register(MagnetClient::tick);
    }

    private static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null) return;
        if (toggleTimer > 0) toggleTimer--;
        boolean down = magnetEquip.isDown();
        if (down && !wasDown) {
            if (toggleTimer <= 0) {
                toggleTimer = 7;
            } else {
                ItemStack held = player.getOffhandItem();
                if (held.getItem() instanceof PlatedShieldItem) {
                    if (PlatedShieldItem.prevSlot(held) >= 0) ClientPlayNetworking.send(new MagnetEquipPayload(-1));
                } else {
                    // como no IE, pede cada escudo com luva que achar; o último fica na mão
                    var items = player.getInventory().getNonEquipmentItems();
                    for (int i = 0; i < items.size(); i++) {
                        if (PlatedShieldItem.hasMagnet(items.get(i))) ClientPlayNetworking.send(new MagnetEquipPayload(i));
                    }
                }
            }
        }
        wasDown = down;
    }
}
