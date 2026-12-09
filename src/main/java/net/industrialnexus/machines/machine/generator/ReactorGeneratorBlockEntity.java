package net.industrialnexus.machines.machine.generator;

import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.GeneratorBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Geradores a fluido ({@code AbstractReactorGeneratorTile}): queimam 1 CL a cada 7 ticks e geram a potência
 * configurada (biocombustível 160 FE/t, proteína 320 FE/t); buffer de 1.000.000 FE.
 */
public abstract class ReactorGeneratorBlockEntity extends GeneratorBlockEntity {
    public static final int TICKS_PER_MB = 7;

    protected final MachineTank tank;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final long powerFe;

    protected ReactorGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int powerFe) {
        super(type, pos, state, 1_000_000, powerFe);
        this.powerFe = powerFe;
        this.tank = addTank("fuel", 8_000, DyeColor.PURPLE, 58, 25, variant -> variant.isOf(fluid()), true, false);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 82, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 82, 61, 1, stack -> false, true);
    }

    protected abstract Fluid fluid();

    @Override
    protected void tickGenerator() {
        MachineFluids.drainIntoTank(this.containerIn.container(), this.containerOut.container(), this.tank.exposed());
    }

    @Override
    protected @Nullable Fuel consumeFuel() {
        if (!this.tank.has(fluid(), MachineTank.MB)) return null;
        this.tank.drain(MachineTank.MB);
        return new Fuel(Voltages.energy(this.powerFe * TICKS_PER_MB), Voltages.power(this.powerFe));
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(106, 44, menu -> Component.translatable("gui.industrialnexus.producing", EnergyUnits.formatPower(menu.extra(EXTRA_RATE))));
    }

    public MachineTank tank() {
        return this.tank;
    }
}
