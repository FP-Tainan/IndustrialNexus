package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.machine.GeneratorBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Geradores a combustível sólido ({@code AbstractFuelGenerator}): gera tempo de queima ÷ 20 FE/t e cada item vale
 * tempo de queima × 75 FE, então todo combustível queima por uns 1.500 ticks.
 */
public abstract class FuelGeneratorBlockEntity extends GeneratorBlockEntity {
    public static final int TIME_MODIFIER = 20;
    public static final double BURN_TIME_MULTIPLIER = 0.75;

    protected final MachineInventory fuel;

    protected FuelGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, long maxPowerFe) {
        super(type, pos, state, 50_000, maxPowerFe);
        this.fuel = addInventory("fuel", 3, DyeColor.GREEN, 61, 25, 1, this::accepts, false);
    }

    /** Se o item serve de combustível para este gerador. */
    public abstract boolean accepts(ItemStack stack);

    protected int burnTime(ItemStack stack) {
        return this.level == null ? 0 : this.level.fuelValues().burnDuration(stack);
    }

    protected boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && this.level != null && this.level.fuelValues().isFuel(stack);
    }

    @Override
    protected @Nullable Fuel consumeFuel() {
        for (int slot = 0; slot < this.fuel.size(); slot++) {
            ItemStack stack = this.fuel.getItem(slot);
            if (stack.isEmpty()) continue;
            int burnTime = burnTime(stack);
            if (burnTime / TIME_MODIFIER <= 0) continue;
            stack.shrink(1);
            this.fuel.container().setChanged();
            return new Fuel(Voltages.energy((long) (burnTime * 100 * BURN_TIME_MULTIPLIER)), Voltages.power(burnTime / TIME_MODIFIER));
        }
        return null;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(88, 30, menu -> {
            int seconds = menu.extra(EXTRA_SECONDS);
            return Component.translatable("gui.industrialnexus.burning", String.format("%02d:%02d", seconds / 60, seconds % 60));
        });
        gui.text(88, 44, menu -> Component.translatable("gui.industrialnexus.producing", EnergyUnits.formatPower(menu.extra(EXTRA_RATE))));
    }

    public MachineInventory fuel() {
        return this.fuel;
    }
}
