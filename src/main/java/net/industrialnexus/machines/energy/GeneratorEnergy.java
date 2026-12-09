package net.industrialnexus.machines.energy;

import net.industrialnexus.energy.api.EnergySource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Saída dos geradores: buffer interno entregue à rede até {@code maxOutput} CW por tick. */
public class GeneratorEnergy implements EnergySource {
    private final BlockEntity owner;
    private final int voltage;
    private final long capacity;
    private final long maxOutput;
    private long stored;
    private long lastDrawn;

    public GeneratorEnergy(BlockEntity owner, int voltage, long capacity, long maxOutput) {
        this.owner = owner;
        this.voltage = voltage;
        this.capacity = capacity;
        this.maxOutput = maxOutput;
    }

    @Override
    public int outputVoltage() {
        return this.voltage;
    }

    @Override
    public long availablePower() {
        return Math.min(this.maxOutput, this.stored);
    }

    @Override
    public void drawPower(long power) {
        this.lastDrawn = Math.max(0, power);
        if (power <= 0) return;
        this.stored = Math.max(0, this.stored - power);
        this.owner.setChanged();
    }

    /** Soma energia gerada; devolve quanto coube. */
    public long add(long amount) {
        long added = Math.max(0, Math.min(amount, this.capacity - this.stored));
        this.stored += added;
        if (added > 0) this.owner.setChanged();
        return added;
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

    public long room() {
        return this.capacity - this.stored;
    }

    public long lastDrawn() {
        return this.lastDrawn;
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
