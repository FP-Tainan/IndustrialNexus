package net.industrialnexus.steelworks.block.entity;

import net.minecraft.core.BlockPos;

/** Estrutura com controle de redstone que a chave de fenda inverte ({@code RedstoneControl} do IE). */
public interface RedstoneControlled {
    /** Se a casa {@code local} é a que lê o sinal (e aceita a chave de fenda). */
    boolean isRedstonePart(BlockPos local);

    void toggleRedstone();

    /** O {@code rsEnablesMachine} do IE: se é o sinal que liga a máquina. A mensagem da chave chama isso de "invertido". */
    boolean redstoneEnables();
}
