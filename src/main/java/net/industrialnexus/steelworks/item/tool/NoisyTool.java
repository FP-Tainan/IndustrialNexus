package net.industrialnexus.steelworks.item.tool;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;

/**
 * Ferramenta com motor que faz barulho na mão ({@code INoisyTool} do IE): parado, trabalhando, morrendo, no golpe e o
 * som do bloco sendo cavado. Quem toca é o cliente ({@code NoisyToolSounds}).
 */
public interface NoisyTool {
    SoundEvent idleSound(ItemStack stack);

    SoundEvent busySound(ItemStack stack);

    SoundEvent fadingSound(ItemStack stack);

    SoundEvent attackSound(ItemStack stack);

    SoundEvent harvestSound(ItemStack stack);

    /** Se o motor liga (com combustível e ponta inteira, na furadeira). */
    boolean ableToMakeNoise(ItemStack stack);

    static boolean isAbleNoisyTool(ItemStack stack) {
        return stack.getItem() instanceof NoisyTool tool && tool.ableToMakeNoise(stack);
    }

    /** Se trocar de pilha na mão continua o mesmo som (a pilha muda a cada gota de combustível gasta). */
    default boolean noisySameStack(ItemStack main, ItemStack other) {
        return main.getItem() instanceof NoisyTool tool && tool == other.getItem()
                && tool.idleSound(main).equals(tool.idleSound(other)) && tool.busySound(main).equals(tool.busySound(other))
                && tool.fadingSound(main).equals(tool.fadingSound(other)) && tool.attackSound(main).equals(tool.attackSound(other))
                && tool.harvestSound(main).equals(tool.harvestSound(other));
    }
}
