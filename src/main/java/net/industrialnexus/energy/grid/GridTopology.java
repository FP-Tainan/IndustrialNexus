package net.industrialnexus.energy.grid;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.Side;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Como o construtor de redes enxerga o mundo. No jogo, {@code P} é a posição do bloco;
 * nos testes, qualquer tipo de coordenada.
 */
public interface GridTopology<P> {
    /** Nó exposto pela face {@code side} do bloco em {@code pos}, ou {@code null} se não conecta. */
    EnergyNode nodeAt(P pos, Side side);

    /** Posição vizinha na direção {@code side}. */
    P offset(P pos, Side side);

    /**
     * Ligações além das faces: fios entre conectores que não são vizinhos. Para cada vértice que
     * {@code node} em {@code pos} alcança assim, chama {@code out} com a posição e o nó dele. As
     * ligações têm de ser mútuas (o outro lado devolve este). Padrão: nenhuma.
     */
    default void links(P pos, EnergyNode node, BiConsumer<P, EnergyNode> out) {
    }

    /**
     * Nós do bloco em {@code pos} que não saem por face nenhuma, só por {@link #links}: servem de semente da rede,
     * que senão só começa num nó de face. Padrão: nenhum.
     */
    default void looseNodes(P pos, Consumer<EnergyNode> out) {
    }
}
