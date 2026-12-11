package net.industrialnexus.steelworks.wire;

import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/**
 * {@code CapabilityRedstoneNetwork.RedstoneBundleConnection}: o lado de um bloco que fala com a rede de redstone pelos 16
 * canais de uma vez, através do conector de interface preso nele. O bloco marca a ligação suja quando o que ele manda
 * mudou; o conector vê isso na batida seguinte e soma a rede de novo.
 */
public class RedstoneBundle {
    private boolean dirty;

    /** {@code pollDirty}: devolve se estava suja e limpa. */
    public boolean pollDirty() {
        if (!this.dirty) return false;
        this.dirty = false;
        return true;
    }

    public void markDirty() {
        this.dirty = true;
    }

    /** A rede mudou: {@code externalInputs} é o que ela tem sem contar o próprio conector; {@code side} é o lado do bloco. */
    public void onChange(byte[] externalInputs, Direction side) {
    }

    /** O que o bloco manda à rede pelo lado {@code side}. */
    public void updateInput(byte[] signals, Direction side) {
    }

    /**
     * Mestre de uma estrutura com tomadas de 16 canais ({@code registerAt} do IE): a ligação da casa {@code local} do
     * molde pela face {@code side}.
     */
    public interface PartProvider {
        @Nullable RedstoneBundle bundle(net.minecraft.core.BlockPos local, Direction side);
    }

    /** Bloco com ligações de 16 canais ({@code REDSTONE_BUNDLE_CONNECTION}). */
    public interface Provider {
        @Nullable RedstoneBundle bundle(Direction side);
    }
}
