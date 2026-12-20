package net.industrialnexus.energy.content.item;

import net.industrialnexus.energy.content.CEComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Item que guarda energia (baterias, cristais, ferramentas elétricas).
 *
 * <p>A energia fica no componente {@code industrialnexus:stored_energy}, em CW·tick. Máquinas só
 * carregam ou descarregam itens de tensão igual ou menor que a sua (como os tiers do IC2);
 * use {@link EnergyItems} para mover energia respeitando essas regras.
 */
public interface EnergyItem {
    /** Capacidade em CW·tick. */
    long energyCapacity(ItemStack stack);

    /** Quanto o item aceita ou entrega por tick, em CW. */
    long transferLimit(ItemStack stack);

    /** Nível de tensão do item, em MV. */
    int voltage(ItemStack stack);

    default boolean canCharge(ItemStack stack) {
        return true;
    }

    default boolean canDischarge(ItemStack stack) {
        return true;
    }

    /** Itens descartáveis somem quando esvaziam. */
    default boolean consumedWhenEmpty(ItemStack stack) {
        return false;
    }

    /** Energia de um item recém-criado (descartáveis já vêm cheios). */
    default long initialEnergy(ItemStack stack) {
        return 0;
    }

    /**
     * Energia guardada, em CW·tick. Por padrão, no componente do próprio item; quem guarda noutro lugar (a mochila
     * acumuladora do Steelworks, no capacitor que leva dentro) sobrescreve este e {@link #setStoredEnergy}.
     */
    default long storedEnergy(ItemStack stack) {
        return stack.getOrDefault(CEComponents.STORED_ENERGY.get(), initialEnergy(stack));
    }

    /** Grava a energia, já limitada à capacidade por {@link EnergyItems#setStored}. */
    default void setStoredEnergy(ItemStack stack, long energy) {
        stack.set(CEComponents.STORED_ENERGY.get(), energy);
    }

    /** Volta à energia de recém-criado, sem o componente, para empilhar de novo com os novos. */
    default void resetStoredEnergy(ItemStack stack) {
        stack.remove(CEComponents.STORED_ENERGY.get());
    }
}
