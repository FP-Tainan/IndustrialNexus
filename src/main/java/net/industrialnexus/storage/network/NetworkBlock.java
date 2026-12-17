package net.industrialnexus.storage.network;

/**
 * Bloco que faz parte de uma rede de armazenamento. Blocos de rede encostados um no outro, por qualquer face, formam
 * uma rede só; o cabo de dados serve para ligar os que estão longe.
 */
public interface NetworkBlock {
    /** O cabo liga, mas não é aparelho: não gasta energia do controlador. */
    default boolean isDevice() {
        return true;
    }
}
