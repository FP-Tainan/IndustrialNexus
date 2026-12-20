package net.industrialnexus.storage.block;

/**
 * Ponto de Acesso Sem Fio: um aparelho da rede que atende os Terminais Sem Fio vinculados a ele, até
 * {@link #RANGE} blocos de distância, na mesma dimensão.
 */
public class WirelessAccessPointBlock extends NetworkPortBlock {
    /** Alcance, em blocos, medido do ponto até o jogador. */
    public static final int RANGE = 48;

    public WirelessAccessPointBlock(Properties properties) {
        super(properties);
    }
}
