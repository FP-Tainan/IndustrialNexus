package net.industrialnexus.storage.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.nexus.Fuel;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Câmara de Vibração: queima combustível de fornalha e entrega a energia direto à rede em que está ligada, sem
 * precisar de fio do Craft Energy. Para a rede ela é uma célula pequena que se enche sozinha; não aceita energia
 * de fora e só acende o próximo combustível quando há onde guardar.
 */
public class VibrationChamberBlockEntity extends EnergyCellBlockEntity {
    /** O que ela gera por tique enquanto queima. */
    public static final long RATE = 1_200;
    public static final long BUFFER = 5L * EnergyUnits.TICKS_PER_HOUR;

    private final MachineInventory fuel;
    private int burn;
    private int burnTotal;

    public VibrationChamberBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.VIBRATION_CHAMBER.get(), pos, state, BUFFER);
        this.fuel = addInventory("fuel", 1, DyeColor.ORANGE, 79, 36, 1, Fuel::isFuel, false);
    }

    public MachineInventory fuelSlot() {
        return this.fuel;
    }

    public boolean burning() {
        return this.burn > 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/vibchamber.png", 176, 168).noBars().progressSprite(99, 36, 176, 14, 6, 18);
        gui.text(8, 60, menu -> menu.extra(0) > 0 ? Component.translatable("gui.industrialnexus.vibration_chamber.burning", EnergyUnits.formatPower(RATE))
                : Component.translatable("gui.industrialnexus.vibration_chamber.idle"));
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.burn : 0;
    }

    @Override
    protected int workProgress() {
        return this.burnTotal == 0 ? 0 : this.burn * 1000 / this.burnTotal;
    }

    @Override
    public void serverTick() {
        if (this.burn > 0) {
            this.burn--;
            energy().add(RATE);
            setChanged();
            return;
        }
        ItemStack stack = this.fuel.getItem(0);
        if (stack.isEmpty() || energy().stored() + RATE > energy().capacity()) return;
        int time = Fuel.burnTime(this, stack);
        if (time <= 0) return;
        net.minecraft.world.item.ItemStackTemplate rest = stack.getItem().getCraftingRemainder();
        stack.shrink(1);
        if (stack.isEmpty() && rest != null) this.fuel.container().setItem(0, rest.create());
        this.burn = this.burnTotal = time;
        setChanged();
    }

    /** Não é tomada: a energia dela só vem do combustível. */
    @Override
    public EnergyNode energyNode() {
        return null;
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("Burn", this.burn);
        output.putInt("BurnTotal", this.burnTotal);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.burn = input.getIntOr("Burn", 0);
        this.burnTotal = input.getIntOr("BurnTotal", 0);
    }
}
