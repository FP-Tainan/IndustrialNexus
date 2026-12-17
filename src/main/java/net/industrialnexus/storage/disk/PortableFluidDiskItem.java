package net.industrialnexus.storage.disk;

/**
 * Disco Portátil de Fluidos: um disco de fluidos que troca com tanques direto da mão (clique num tanque: se tem
 * fluido, despeja; vazio, enche). Guarda a metade de um disco comum do mesmo tamanho e também serve na Baia de Discos.
 */
public class PortableFluidDiskItem extends FluidDiskItem {
    public PortableFluidDiskItem(Properties properties, int kilo) {
        super(properties, kilo);
    }

    @Override
    public long capacity() {
        return super.capacity() / 2;
    }
}
