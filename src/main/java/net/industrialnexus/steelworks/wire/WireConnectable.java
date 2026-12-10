package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Bloco onde fios prendem ({@code IImmersiveConnectable} do IE): conectores, relés e, depois, transformadores. Fica no
 * block entity.
 */
public interface WireConnectable {
    /** O ponto que o rolo usa ao clicar em {@code hit} (relativo ao bloco); os de um ponto só devolvem o índice 0. */
    ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type);

    /** Se o ponto aceita mais este fio ({@code canConnectCable}): o tipo certo e lugar para mais um. */
    boolean canConnect(ConnectionPoint point, WireType type, int existing);

    /** Onde o fio prende no bloco, relativo ao canto ({@code getConnectionOffset}). */
    Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type);

    /** O nó do Craft Energy deste ponto, ou {@code null} se ele não leva energia. */
    @Nullable EnergyNode wireNode(int index);
}
