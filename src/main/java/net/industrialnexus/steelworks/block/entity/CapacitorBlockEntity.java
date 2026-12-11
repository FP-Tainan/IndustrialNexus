package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.energy.content.CEComponents;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Capacitor: uma reserva de energia com uma entrada e uma saída, ligadas às faces conforme a configuração delas. As
 * faces de entrada mostram à rede o mesmo nó que recebe, e as de saída o mesmo nó que entrega, como a BatBox do
 * Industrial Core. Os números do IE em Flux passam ao Craft Energy pelas contas do Nexus (1 Flux/t = 100 CW).
 */
public class CapacitorBlockEntity extends BlockEntity {
    private final Input input = new Input();
    private final Output output = new Output();
    /** As tensões que o criativo escolhe, as do motor criativo. */
    public static final int[] CREATIVE_VOLTAGES = {220, 1_000, 2_400, 13_800};
    private long stored;
    private int voltageIndex;
    private int comparator;

    public CapacitorBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CAPACITOR.get(), pos, state);
    }

    private CapacitorBlock.Tier tier() {
        return ((CapacitorBlock) getBlockState().getBlock()).tier();
    }

    private boolean creative() {
        return tier().creative();
    }

    /** A tensão de entrada e saída: a da categoria, ou no criativo a escolhida. */
    public int voltage() {
        return creative() ? CREATIVE_VOLTAGES[this.voltageIndex] : tier().voltage();
    }

    /** Criativo: passa para a tensão seguinte. */
    public void cycleVoltage() {
        this.voltageIndex = (this.voltageIndex + 1) % CREATIVE_VOLTAGES.length;
        setChanged();
        if (this.level != null) net.industrialnexus.energy.fabric.CraftEnergyApi.markChanged(this.level, this.worldPosition);
    }

    public long capacity() {
        return Voltages.energy(tier().storage());
    }

    public long transferPower() {
        return Voltages.power(tier().transfer());
    }

    /** O criativo está sempre cheio ({@code InfiniteEnergyStorage}). */
    public long storedEnergy() {
        return creative() ? capacity() : this.stored;
    }

    public void setStoredEnergy(long energy) {
        if (creative()) return;
        this.stored = Math.max(0, Math.min(capacity(), energy));
        setChanged();
    }

    /** O nó que a rede vê pela face {@code side}: a entrada, a saída ou nada. */
    public @Nullable EnergyNode node(@Nullable Direction side) {
        if (side == null) return null;
        return switch (CapacitorBlock.config(getBlockState(), side)) {
            case INPUT -> this.input;
            case OUTPUT -> this.output;
            case NONE -> null;
        };
    }

    public int comparatorOutput() {
        return this.comparator;
    }

    /** A cada 32 tiques, em tiques diferentes conforme o lugar, o comparador é atualizado se o nível mudou ({@code tickServer}). */
    public void serverTick() {
        if (this.level == null) return;
        if (this.level.getGameTime() % 32L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 31)) {
            int level = (int) (15.0F * ((float) storedEnergy() / (float) capacity()));
            if (level != this.comparator) {
                this.comparator = level;
                this.level.updateNeighbourForOutputSignal(this.worldPosition, getBlockState().getBlock());
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        if (creative()) output.putInt("Voltage", this.voltageIndex);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = input.getLongOr("Energy", 0L);
        this.voltageIndex = Math.clamp(input.getIntOr("Voltage", 0), 0, CREATIVE_VOLTAGES.length - 1);
    }

    /** O IE leva toda a energia guardada para o item ({@code getBlockEntityDrop}). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.stored > 0 && !creative()) components.set(CEComponents.STORED_ENERGY.get(), this.stored);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Long energy = components.get(CEComponents.STORED_ENERGY.get());
        if (energy != null) this.stored = Math.max(0, Math.min(capacity(), energy));
    }

    /** Entrada: aceita até o limite do capacitor, em qualquer tensão até a dele. */
    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return voltage();
        }

        @Override
        public int minimumVoltage() {
            return 1;
        }

        @Override
        public long powerDemand() {
            // o criativo engole tudo o que chega
            return creative() ? transferPower() : Math.max(0, Math.min(transferPower(), capacity() - stored));
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power > 0) setStoredEnergy(stored + power);
        }
    }

    /** Saída, na tensão do capacitor. */
    private final class Output implements EnergySource {
        @Override
        public int outputVoltage() {
            return voltage();
        }

        @Override
        public long availablePower() {
            return Math.min(transferPower(), storedEnergy());
        }

        @Override
        public void drawPower(long power) {
            if (power > 0) setStoredEnergy(stored - power);
        }
    }
}
