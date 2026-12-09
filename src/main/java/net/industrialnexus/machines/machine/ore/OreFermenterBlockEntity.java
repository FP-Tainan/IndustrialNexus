package net.industrialnexus.machines.machine.ore;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.OreFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Estação de fermentação ({@code OreFermenterTile}): 1 CL de carne de minério crua vira 2 CL fermentada, 20 vezes por
 * operação. Precisa de calor embaixo (lava, magma ou fogo) e de frio em algum outro lado (água, gelo ou neve).
 * 1.000 FE a 40 FE/t.
 */
public class OreFermenterBlockEntity extends ElectricMachineBlockEntity {
    public static final int STEPS = 20;

    private final MachineTank input;
    private final MachineTank output;

    public OreFermenterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ORE_FERMENTER.get(), pos, state, 1_000, 40);
        this.input = addTank("input", 1_000, DyeColor.BLUE, 60, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.RAW_ORE)), true, false);
        this.output = addTank("output", 1_000, DyeColor.ORANGE, 115, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.FERMENTED_ORE)), false, true);
    }

    public boolean hasHotSource() {
        if (this.level == null) return false;
        BlockPos below = this.worldPosition.below();
        BlockState state = this.level.getBlockState(below);
        return this.level.getFluidState(below).is(FluidTags.LAVA) || state.is(Blocks.MAGMA_BLOCK) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
    }

    public boolean hasColdSource() {
        if (this.level == null) return false;
        for (Direction direction : new Direction[] {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            BlockPos pos = this.worldPosition.relative(direction);
            BlockState state = this.level.getBlockState(pos);
            if (this.level.getFluidState(pos).is(FluidTags.WATER) || state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE)
                    || state.is(Blocks.BLUE_ICE) || state.is(Blocks.SNOW_BLOCK)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected float work() {
        if (!hasHotSource() || !hasColdSource()) return 0;
        String material = OreFluids.material(this.input.variant);
        if (material == null) return 0;
        FluidVariant fermented = OreFluids.fermented(material);
        boolean worked = false;
        for (int step = 0; step < STEPS; step++) {
            if (this.input.amount < MachineTank.MB || !this.output.accepts(fermented, 2 * MachineTank.MB)) break;
            this.input.drain(MachineTank.MB);
            this.output.fill(fermented, 2 * MachineTank.MB);
            worked = true;
        }
        return worked ? 1 : 0;
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> hasHotSource() ? 1 : 0;
            case 1 -> hasColdSource() ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(8, 82, menu -> Component.translatable(menu.extra(0) != 0 ? "gui.industrialnexus.fermenter.heat_found" : "gui.industrialnexus.fermenter.heat_missing")
                .withStyle(menu.extra(0) != 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        gui.text(90, 82, menu -> Component.translatable(menu.extra(1) != 0 ? "gui.industrialnexus.fermenter.cold_found" : "gui.industrialnexus.fermenter.cold_missing")
                .withStyle(menu.extra(1) != 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
    }

    public MachineTank input() {
        return this.input;
    }

    public MachineTank output() {
        return this.output;
    }
}
