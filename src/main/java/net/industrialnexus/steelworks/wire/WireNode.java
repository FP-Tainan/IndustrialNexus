package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyConductor;
import net.minecraft.core.BlockPos;

/**
 * O nó de um ponto de fio na rede do Craft Energy (conector, relé): um condutor sem resistência que liga o bloco em
 * que o conector está preso (se estiver) aos fios do ponto. Os limites são os do conector daquela tensão.
 */
public final class WireNode implements EnergyConductor, WirePointNode {
    private final WireType.Category category;
    private final int index;
    private final double maxCurrent;

    public WireNode(WireType.Category category, int index, double maxCurrent) {
        this.category = category;
        this.index = index;
        this.maxCurrent = maxCurrent;
    }

    /** O índice do ponto no bloco (0 nos conectores e relés). */
    public int index() {
        return this.index;
    }

    @Override
    public ConnectionPoint wirePoint(BlockPos vertexPos) {
        return new ConnectionPoint(vertexPos, this.index);
    }

    public WireType.Category category() {
        return this.category;
    }

    @Override
    public int maxVoltage() {
        return this.category.voltage();
    }

    @Override
    public double maxCurrent() {
        return this.maxCurrent;
    }
}
