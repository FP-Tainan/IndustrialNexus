package net.industrialnexus.steelworks.item.tool;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Ferramenta que muda alguma coisa com a rodinha do mouse, agachado, ou com a tecla de troca ({@code IScrollwheel} do
 * IE): a serra circular troca de lâmina; o revólver gira o tambor. O cliente só avisa; quem troca é o servidor ({@code MessageScrollwheelItem}).
 */
public interface ScrollwheelTool {
    /** {@code forward}: a rodinha para baixo, ou a tecla. */
    void onScrollwheel(ItemStack stack, Player player, boolean forward);

    /** Se a tecla de troca também vale: no IE o revólver só gira o tambor pela rodinha ({@code MessageRevolverRotate}). */
    default boolean switchesByKey() {
        return true;
    }
}
