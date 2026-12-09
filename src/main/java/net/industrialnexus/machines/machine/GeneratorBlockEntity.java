package net.industrialnexus.machines.machine;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.MultimeterReadable;
import net.industrialnexus.machines.energy.GeneratorEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Gerador ({@code CustomGeneratorMachine} + {@code ElectricGenerator} da TeslaCoreLib): quando a energia do
 * combustível anterior acaba, consome outro; a energia é liberada no buffer aos poucos e sai para a rede na tensão
 * da potência máxima. Diferente do original, o combustível em andamento é salvo.
 */
public abstract class GeneratorBlockEntity extends MachineBlockEntity {
    /** Extras da GUI: segundos restantes e CW gerados. */
    public static final int EXTRA_SECONDS = 0;
    public static final int EXTRA_RATE = 1;

    /**
     * @param energy energia total do combustível, em CW·tick
     * @param rate   liberada por tick, em CW
     */
    public record Fuel(long energy, long rate) {}

    protected final GeneratorEnergy energy;
    private long pending;
    private long releaseRate;

    protected GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long bufferFe, long maxPowerFe) {
        super(type, pos, state, 0);
        long maxPower = Voltages.power(maxPowerFe);
        this.energy = new GeneratorEnergy(this, Voltages.forPower(maxPower), Voltages.energy(bufferFe), maxPower * 4);
    }

    /** Consome um combustível; null se não houver. */
    protected abstract @Nullable Fuel consumeFuel();

    /** Lógica de todo tick (slots de recipiente), antes de gerar. */
    protected void tickGenerator() {
    }

    @Override
    public void serverTick() {
        tickGenerator();
        if (this.pending <= 0 && this.energy.room() > 0) {
            Fuel fuel = consumeFuel();
            if (fuel != null && fuel.energy() > 0 && fuel.rate() > 0) {
                this.pending = fuel.energy();
                this.releaseRate = fuel.rate();
                setChanged();
            }
        }
        if (this.pending > 0) {
            long moved = this.energy.add(Math.min(this.releaseRate, this.pending));
            this.pending -= moved;
            if (this.pending <= 0) setChanged();
        }
    }

    public GeneratorEnergy energy() {
        return this.energy;
    }

    /** Energia do combustível atual que ainda falta liberar, em CW·tick. */
    public long pendingEnergy() {
        return this.pending;
    }

    /** CW liberados por tick agora (0 sem combustível). */
    public long releaseRate() {
        return this.pending > 0 ? this.releaseRate : 0;
    }

    @Override
    public EnergyNode energyNode() {
        return this.energy;
    }

    @Override
    protected long energyStored() {
        return this.energy.stored();
    }

    @Override
    protected long energyCapacity() {
        return this.energy.capacity();
    }

    @Override
    protected long lastPower() {
        return this.energy.lastDrawn();
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case EXTRA_SECONDS -> this.pending <= 0 ? 0 : clamp(this.pending / Math.max(1, this.releaseRate) / 20);
            case EXTRA_RATE -> clamp(releaseRate());
            default -> 0;
        };
    }

    @Override
    public void multimeterReading(List<Double> values, List<String> units) {
        MultimeterReadable.electric(values, units, this.energy.voltage(), this.energy.lastDrawn());
        super.multimeterReading(values, units);
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        this.energy.save(output);
        output.putLong("Pending", this.pending);
        output.putLong("ReleaseRate", this.releaseRate);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        this.energy.load(input);
        this.pending = Math.max(0, input.getLongOr("Pending", 0L));
        this.releaseRate = Math.max(0, input.getLongOr("ReleaseRate", 0L));
    }
}
