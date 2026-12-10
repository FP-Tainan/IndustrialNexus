package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/**
 * Pré-aquecedor ({@code BlastFurnacePreheaterBlockEntity}): a cada batida em que o alto-forno aprimorado trabalha, gasta
 * 32 Flux (3.200 CW, a 220 MV) e soma 1 à velocidade dele. Sem energia, apaga. Guarda 8.000 Flux (800 CWh).
 */
public class PreheaterBlockEntity extends BlockEntity {
    public static final float ANGLE_PER_TICK = (float) Math.toRadians(20.0);
    /** {@code preheater_consumption} do IE: 32 Flux por batida. */
    public static final long CONSUMPTION = Voltages.power(32);
    /** Som em laço enquanto aceso; o cliente põe aqui o que toca (o servidor não carrega classes de som). */
    public static Consumer<PreheaterBlockEntity> clientSound = heater -> {};

    private final MachineEnergy energy = new MachineEnergy(this, Voltages.forPower(CONSUMPTION), Voltages.energy(8_000), CONSUMPTION * 6);
    /** Giro da hélice, só no cliente. */
    public float angle;

    public PreheaterBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BLAST_FURNACE_PREHEATER.get(), pos, state);
    }

    public MachineEnergy energy() {
        return this.energy;
    }

    public boolean isActive() {
        return getBlockState().getValue(PreheaterBlock.ACTIVE);
    }

    /** O alto-forno pede ajuda nesta batida: com energia, acende e devolve 1; sem, apaga e devolve 0. */
    public int doSpeedup() {
        if (this.energy.use(CONSUMPTION)) {
            setActive(true);
            return 1;
        }
        turnOff();
        return 0;
    }

    public void turnOff() {
        setActive(false);
    }

    private void setActive(boolean active) {
        if (this.level != null && isActive() != active) {
            this.level.setBlock(this.worldPosition, getBlockState().setValue(PreheaterBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
        }
    }

    public void clientTick() {
        if (isActive()) this.angle = (this.angle + ANGLE_PER_TICK) % (float) (2 * Math.PI);
        clientSound.accept(this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        this.energy.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energy.load(input);
    }
}
