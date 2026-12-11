package net.industrialnexus.steelworks.block.deco;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * O martelo na escada de metal, na passarela, no suporte de parede e no poste, e a chave de fenda nas luzes. No IE é o item que chama o bloco; aqui vai pelo evento de
 * uso, porque agachado e com algo na mão o jogo pula o bloco e vai direto ao item.
 */
public final class DecoTools {
    private DecoTools() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) return InteractionResult.PASS;
            ItemStack stack = player.getItemInHand(hand);
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (stack.is(CEItems.HAMMER.get()) && state.getBlock() instanceof MetalLadderBlock ladder)
                return ladder.useHammer(state, level, hit.getBlockPos(), player);
            if (stack.is(CEItems.HAMMER.get()) && state.getBlock() instanceof PostBlock post) {
                InteractionResult result = post.useHammer(state, level, hit.getBlockPos(), player, hand, hit);
                if (result != InteractionResult.PASS) return result;
            }
            if (stack.is(CEItems.HAMMER.get()) && state.getBlock() instanceof WallmountBlock wallmount) {
                InteractionResult result = wallmount.useHammer(state, level, hit.getBlockPos(), player);
                if (result != InteractionResult.PASS) return result;
            }
            if (stack.is(CEItems.HAMMER.get()) && state.getBlock() instanceof CatwalkBlock catwalk)
                return catwalk.useHammer(state, level, hit.getBlockPos(), player, hit.getLocation());
            if (stack.is(SWItems.SCREWDRIVER.get()) && state.getBlock() instanceof LampBlock lamp)
                return lamp.useScrewdriver(state, level, hit.getBlockPos(), player);
            return InteractionResult.PASS;
        });
    }
}
