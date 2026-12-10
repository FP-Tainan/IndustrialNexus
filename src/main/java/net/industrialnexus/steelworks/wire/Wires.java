package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.function.BiConsumer;

/**
 * Liga os fios à rede do Craft Energy: o conector aparece para o bloco de apoio pela face presa, e as ligações à
 * distância saem daqui. Um fio liga os nós das duas pontas; um ponto de fio liga os fios de energia que prendem nele.
 */
public final class Wires {
    private Wires() {}

    public static void register() {
        WireSync.register();
        CraftEnergyApi.NODE.registerForBlockEntity((connector, side) -> connector.attachedNode(side), SWBlockEntities.CONNECTOR.get());
        CraftEnergyApi.registerLinks(Wires::links);
    }

    private static void links(ServerLevel level, BlockPos pos, EnergyNode node, BiConsumer<BlockPos, EnergyNode> out) {
        if (node instanceof WireConductor wire) {
            Connection connection = wire.connection();
            for (ConnectionPoint end : new ConnectionPoint[]{connection.endA(), connection.endB()}) {
                // nunca carrega chunk para montar a rede
                if (!level.isLoaded(end.pos())) continue;
                if (level.getBlockEntity(end.pos()) instanceof WireConnectable connectable) {
                    EnergyNode endNode = connectable.wireNode(end.index());
                    if (endNode != null) out.accept(end.pos(), endNode);
                }
            }
        } else if (node instanceof WireNode point) {
            WireNetwork network = WireNetwork.get(level);
            for (Connection connection : network.at(new ConnectionPoint(pos, point.index()))) {
                if (connection.type().energy()) out.accept(connection.endA().pos(), network.conductor(connection));
            }
        }
    }
}
