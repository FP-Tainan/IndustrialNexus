package net.industrialnexus.storage.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.api.MultimeterReadable;
import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Célula de energia da rede: uma reserva de 400 CWh que também recebe energia do Craft Energy (220 MV). Quando a
 * reserva do controlador não paga o tique, ele cobra das células da rede.
 */
public class EnergyCellBlockEntity extends MachineBlockEntity {
    public static final long CAPACITY = 400L * EnergyUnits.TICKS_PER_HOUR;
    public static final long MAX_INPUT = 4_400;

    private final MachineEnergy energy;

    public EnergyCellBlockEntity(BlockPos pos, BlockState state) {
        this(ASBlockEntities.ENERGY_CELL.get(), pos, state, CAPACITY);
    }

    /** O Receptor de Energia é só a entrada: guarda um décimo de uma célula. */
    public static EnergyCellBlockEntity acceptor(BlockPos pos, BlockState state) {
        return new EnergyCellBlockEntity(ASBlockEntities.ENERGY_ACCEPTOR.get(), pos, state, CAPACITY / 10);
    }

    /** A Célula de Energia Densa guarda oito vezes mais. */
    public static EnergyCellBlockEntity dense(BlockPos pos, BlockState state) {
        return new EnergyCellBlockEntity(ASBlockEntities.DENSE_ENERGY_CELL.get(), pos, state, CAPACITY * 8);
    }

    protected EnergyCellBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state, long capacity) {
        super(type, pos, state, 0);
        this.energy = new MachineEnergy(this, Voltages.LOW, capacity, MAX_INPUT);
    }

    @Override
    public void serverTick() {
    }

    public MachineEnergy energy() {
        return this.energy;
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
        return this.energy.lastReceived();
    }

    @Override
    public void multimeterReading(List<Double> values, List<String> units) {
        MultimeterReadable.electric(values, units, this.energy.voltage(), this.energy.lastReceived());
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        this.energy.save(output);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.energy.load(input);
    }
}
