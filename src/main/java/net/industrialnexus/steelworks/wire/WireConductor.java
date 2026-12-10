package net.industrialnexus.steelworks.wire;

import net.industrialnexus.energy.api.DetachedConductor;

/**
 * Um fio de energia na rede do Craft Energy: o condutor fica anotado na posição da ponta A e liga os nós das duas
 * pontas. Os limites são os do tipo de fio; a resistência cresce com o comprimento. Sobrecarregado, queima e some.
 */
public final class WireConductor implements DetachedConductor {
    private final WireNetwork network;
    private final Connection connection;

    WireConductor(WireNetwork network, Connection connection) {
        this.network = network;
        this.connection = connection;
    }

    public Connection connection() {
        return this.connection;
    }

    @Override
    public int maxVoltage() {
        return this.connection.type().voltage();
    }

    @Override
    public double maxCurrent() {
        return this.connection.type().wireCurrent();
    }

    @Override
    public double resistance() {
        return this.connection.type().resistancePerBlock() * this.connection.length();
    }

    @Override
    public void burn() {
        this.network.burn(this.connection);
    }
}
