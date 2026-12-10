package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyNode;
import net.minecraft.core.BlockPos;

/**
 * Nó do Craft Energy que fica num ponto de fio: dele saem, por ligação, os fios de energia presos naquele ponto. O
 * conector e o relé ({@link WireNode}) ficam na casa do ponto; os lados do transformador, não (o lado esquerdo mora
 * na casa de cima, para a rede achar os dois lados pelas faces).
 */
public interface WirePointNode extends EnergyNode {
    /** O ponto de fio deste nó, sabendo a casa em que o vértice dele está na rede. */
    ConnectionPoint wirePoint(BlockPos vertexPos);
}
