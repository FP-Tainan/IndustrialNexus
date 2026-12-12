package net.industrialnexus.steelworks.item.tool;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ferramenta que mira de perto ({@code ZoomHandler.IZoomTool} do IE): com ela na mão, a tecla do zoom (de fábrica, o
 * botão do meio do mouse) liga e desliga a luneta, e a rodinha passa pelos degraus.
 */
public interface ZoomTool {
    boolean canZoom(ItemStack stack, Player player);

    /** Os degraus do zoom, como fração do campo de visão (0,5 = 2×). */
    float[] zoomSteps(ItemStack stack, Player player);
}
