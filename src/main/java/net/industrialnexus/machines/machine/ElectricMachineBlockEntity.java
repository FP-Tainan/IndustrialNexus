package net.industrialnexus.machines.machine;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.MultimeterReadable;
import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.item.AddonItem;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.item.EnergyFieldAddonItem;
import net.industrialnexus.machines.item.TransferAddonItem;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.world.EnergyFieldProviderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Máquina elétrica ({@code CustomElectricMachine} + {@code ElectricMachine} da TeslaCoreLib): puxa {@code energyRate}
 * por tick do buffer para a barra de trabalho; cheia ({@code energyForWork}, no mínimo 4 ticks), chama
 * {@link #work()}, que devolve a fração gasta (0 = nada a fazer, a barra fica cheia esperando).
 * Cada nível de upgrade de velocidade soma a taxa base e corta o mínimo de ticks pela metade.
 */
public abstract class ElectricMachineBlockEntity extends MachineBlockEntity {
    public static final int ADDON_SLOTS = 3;
    public static final int MIN_WORK_TICKS = 4;
    /** Buffer padrão do Industrial Foregoing: 50.000 FE. */
    public static final int BUFFER_FE = 50_000;

    protected final MachineEnergy energy;
    private final long energyForWork;
    private final long energyRate;
    private long workBar;

    protected ElectricMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int energyForWorkFe, int energyRateFe) {
        super(type, pos, state, ADDON_SLOTS);
        this.energyForWork = Math.max(1, Voltages.energy(energyForWorkFe));
        this.energyRate = Math.max(1, Voltages.power(energyRateFe));
        this.energy = new MachineEnergy(this, Voltages.forPower(this.energyRate), Voltages.energy(BUFFER_FE), this.energyRate * 6);
    }

    @Override
    public void serverTick() {
        tickEnergyField();
        tickTransferAddons();
        tickMachine();
        int speed = addonTier(AddonItem.Type.SPEED);
        long rate = this.energyRate * (1 + speed);
        int minTicks = Math.max(1, MIN_WORK_TICKS >> speed);
        long step = Math.min(Math.min(rate, Math.ceilDiv(this.energyForWork, minTicks)), this.energyForWork - this.workBar);
        if (step > 0 && this.energy.use(step)) this.workBar += step;
        if (this.workBar >= this.energyForWork) {
            float used = performWork();
            if (used > 0) {
                this.workBar = Math.max(0, this.workBar - Math.round(this.energyForWork * (double) Math.min(1.0F, used)));
                setChanged();
            }
        }
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.SPEED || type == AddonItem.Type.ENERGY_FIELD
                || type == AddonItem.Type.ITEM_TRANSFER || type == AddonItem.Type.FLUID_TRANSFER || super.acceptsAddon(type);
    }

    /** Addons de transferência: a cada 10 ticks empurram ou puxam do vizinho do lado escolhido. */
    private void tickTransferAddons() {
        if (this.level == null || this.level.isClientSide() || this.level.getGameTime() % TransferAddonItem.INTERVAL != 0) return;
        for (int slot = 0; slot < addons().getContainerSize(); slot++) {
            ItemStack stack = addons().getItem(slot);
            if (!(stack.getItem() instanceof TransferAddonItem addon)) continue;
            Direction side = TransferAddonItem.side(stack);
            int amount = TransferAddonItem.transferAmount(this.level, stack);
            BlockPos neighbor = this.worldPosition.relative(side);
            if (addon.fluid()) {
                Storage<FluidVariant> mine = fluidStorage(side);
                Storage<FluidVariant> other = FluidStorage.SIDED.find(this.level, neighbor, side.getOpposite());
                if (mine == null || other == null) continue;
                move(addon.push() ? mine : other, addon.push() ? other : mine, amount * 100L * MachineTank.MB);
            } else {
                Storage<ItemVariant> mine = itemStorage(side);
                Storage<ItemVariant> other = ItemStorage.SIDED.find(this.level, neighbor, side.getOpposite());
                if (mine == null || other == null) continue;
                move(addon.push() ? mine : other, addon.push() ? other : mine, amount);
            }
        }
    }

    private static <T> void move(Storage<T> from, Storage<T> to, long amount) {
        try (Transaction transaction = Transaction.openOuter()) {
            if (StorageUtil.move(from, to, resource -> true, amount, transaction) > 0) transaction.commit();
        }
    }

    /** Addon de campo de energia: passa energia para a máquina e se recarrega no provedor ligado, a cada 2 ticks. */
    private void tickEnergyField() {
        if (this.level == null || this.level.getGameTime() % 2 != 0) return;
        for (int slot = 0; slot < addons().getContainerSize(); slot++) {
            ItemStack stack = addons().getItem(slot);
            if (!(stack.getItem() instanceof EnergyFieldAddonItem)) continue;
            long before = EnergyFieldAddonItem.stored(stack);
            long stored = before - this.energy.add(Math.min(before, EnergyFieldAddonItem.TO_MACHINE));
            BlockPos linked = EnergyFieldAddonItem.linkedPos(stack);
            if (linked != null && this.level.isLoaded(linked) && this.level.getBlockEntity(linked) instanceof EnergyFieldProviderBlockEntity provider
                    && provider.workingArea().inflate(1).contains(Vec3.atLowerCornerOf(this.worldPosition))) {
                stored += provider.provide(Math.min(EnergyFieldAddonItem.CAPACITY - stored, EnergyFieldAddonItem.FROM_PROVIDER));
            }
            if (stored != before) {
                EnergyFieldAddonItem.setStored(stack, stored);
                addons().setChanged();
            }
            return;
        }
    }

    /** Lógica de todo tick (slots de recipiente, efeitos), antes do trabalho. */
    protected void tickMachine() {
    }

    protected float performWork() {
        return work();
    }

    /** Uma operação; devolve a fração da energia de trabalho gasta (0 a 1). */
    protected abstract float work();

    public MachineEnergy energy() {
        return this.energy;
    }

    /** Energia de uma operação, em CW·tick. */
    public long energyForWork() {
        return this.energyForWork;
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
    protected int workProgress() {
        return (int) Math.min(1_000, this.workBar * 1_000 / this.energyForWork);
    }

    @Override
    protected long lastPower() {
        return this.energy.lastReceived();
    }

    @Override
    public void multimeterReading(List<Double> values, List<String> units) {
        MultimeterReadable.electric(values, units, this.energy.voltage(), this.energy.lastReceived());
        super.multimeterReading(values, units);
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        this.energy.save(output);
        output.putLong("WorkBar", this.workBar);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        this.energy.load(input);
        this.workBar = Math.clamp(input.getLongOr("WorkBar", 0L), 0L, this.energyForWork);
    }
}
