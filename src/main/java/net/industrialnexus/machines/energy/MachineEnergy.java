package net.industrialnexus.machines.energy;

import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Entrada de energia das máquinas: guarda até {@code capacity} CW·tick e puxa até {@code maxInput} CW por
 * tick da rede. Sobretensão explode, como no resto do pack.
 */
public class MachineEnergy implements EnergySink {
    private final BlockEntity owner;
    private final int voltage;
    private final long capacity;
    private final long maxInput;
    private long stored;
    private long lastReceived;

    public MachineEnergy(BlockEntity owner, int voltage, long capacity, long maxInput) {
        this.owner = owner;
        this.voltage = voltage;
        this.capacity = capacity;
        this.maxInput = maxInput;
    }

    @Override
    public int nominalVoltage() {
        return this.voltage;
    }

    @Override
    public long powerDemand() {
        return Math.max(0, Math.min(this.maxInput, this.capacity - this.stored));
    }

    @Override
    public void receivePower(long power, int voltage) {
        this.lastReceived = Math.max(0, power);
        if (power <= 0) return;
        this.stored = Math.min(this.capacity, this.stored + power);
        this.owner.setChanged();
    }

    @Override
    public void onOvervoltage(int voltage) {
        if (this.owner.getLevel() != null) {
            CraftEnergyApi.explodeFromOvervoltage(this.owner.getLevel(), this.owner.getBlockPos(), this.voltage);
        }
    }

    /** Gasta {@code amount} CW·tick se houver; senão não gasta nada. */
    public boolean use(long amount) {
        if (this.stored < amount) return false;
        this.stored -= amount;
        this.owner.setChanged();
        return true;
    }

    /** Energia que vem de fora da rede (addon de campo de energia). */
    public long add(long amount) {
        long added = Math.max(0, Math.min(amount, this.capacity - this.stored));
        this.stored += added;
        if (added > 0) this.owner.setChanged();
        return added;
    }

    /** Tira até {@code amount} CW·tick (o provedor de campo de energia enchendo addons); devolve quanto saiu. */
    public long extract(long amount) {
        long taken = Math.max(0, Math.min(amount, this.stored));
        this.stored -= taken;
        if (taken > 0) this.owner.setChanged();
        return taken;
    }

    public void setStored(long energy) {
        this.stored = Math.clamp(energy, 0L, this.capacity);
        this.owner.setChanged();
    }

    public long stored() {
        return this.stored;
    }

    public long capacity() {
        return this.capacity;
    }

    public long lastReceived() {
        return this.lastReceived;
    }

    public int voltage() {
        return this.voltage;
    }

    public void save(ValueOutput output) {
        output.putLong("Energy", this.stored);
    }

    public void load(ValueInput input) {
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, this.capacity);
    }
}
