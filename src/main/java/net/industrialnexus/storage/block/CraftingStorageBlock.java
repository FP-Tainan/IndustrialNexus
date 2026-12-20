package net.industrialnexus.storage.block;

/** Armazenamento de Fabricação: na rede, cada "k" deixa a fila do controlador guardar mais 1024 passos. */
public class CraftingStorageBlock extends NetworkDeviceBlock {
    private final int kilo;

    public CraftingStorageBlock(Properties properties, int kilo) {
        super(properties);
        this.kilo = kilo;
    }

    public int kilo() {
        return this.kilo;
    }
}
