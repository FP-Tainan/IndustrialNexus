package net.industrialnexus.steelworks.wire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWBlocks;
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
        ServerTickEvents.END_LEVEL_TICK.register(WireHazards::tick);
        CraftEnergyApi.NODE.registerForBlockEntity((connector, side) -> connector.attachedNode(side), SWBlockEntities.CONNECTOR.get());
        // o transformador mostra os dois lados pela face de cima das casas 0 e 1, que dão para ele mesmo
        CraftEnergyApi.NODE.registerForBlocks((level, pos, state, entity, side) -> {
            int part = state.getValue(TransformerBlock.PART);
            return level.getBlockEntity(pos.below(part)) instanceof TransformerBlockEntity transformer ? transformer.nodeAtPart(part, side) : null;
        }, SWBlocks.TRANSFORMER.get(), SWBlocks.TRANSFORMER_HV.get());
        // o transformador de poste não mostra nó por face nenhuma (o do IE só liga por fio): os dois lados são sementes soltas
        CraftEnergyApi.registerLooseNodes((level, pos, out) -> {
            if (level.getBlockState(pos).is(SWBlocks.POST_TRANSFORMER.get()) && level.getBlockEntity(pos) instanceof TransformerBlockEntity transformer) {
                for (int i = 0; i < 2; i++) out.accept(transformer.wireNode(i));
            }
        });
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
                    if (endNode != null) out.accept(connectable.wireNodePos(end), endNode);
                }
            }
        } else if (node instanceof WirePointNode point) {
            WireNetwork network = WireNetwork.get(level);
            ConnectionPoint here = point.wirePoint(pos);
            for (Connection connection : network.at(here)) {
                if (connection.type().energy()) out.accept(connection.endA().pos(), network.conductor(connection));
            }
            if (level.getBlockEntity(here.pos()) instanceof WireConnectable connectable) connectable.internalLinks(here, out);
        }
    }
}
