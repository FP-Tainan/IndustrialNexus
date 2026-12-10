package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Gerador termoelétrico ({@code ThermoelectricGenBlockEntity}): em cada um dos três eixos com blocos dos dois lados, a
 * diferença de temperatura entre eles dá √Δ ÷ 2 Flux/t ({@code thermoelectric_output} 1,0). A energia sai por todas
 * as faces, em baixa tensão; a que ninguém usa se perde. Recalcula quando um vizinho muda e a cada 1.024 tiques.
 */
public class ThermoelectricBlockEntity extends BlockEntity {
    /** As fontes de calor do IE ({@code thermoelectric/*.json}), em kelvin. */
    private static final Map<Block, Integer> BLOCKS = Map.of(
            Blocks.BLUE_ICE, 200, Blocks.PACKED_ICE, 240, Blocks.ICE, 260, Blocks.MAGMA_BLOCK, 1300);
    private static final TagKey<Block> URANIUM = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("c", "storage_blocks/uranium"));

    private final Output output = new Output();
    /** Flux/t, ou −1 sem nada. */
    private int energyOutput = -1;

    public ThermoelectricBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.THERMOELECTRIC.get(), pos, state);
    }

    public int energyOutput() {
        return this.energyOutput;
    }

    public void serverTick() {
        if (this.level.getGameTime() % 1024L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 1023)) recalculate();
    }

    /** {@code recalculateEnergyOutput}. */
    public void recalculate() {
        int energy = 0;
        for (Direction fd : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.WEST}) {
            if (this.level.isEmptyBlock(this.worldPosition.relative(fd)) || this.level.isEmptyBlock(this.worldPosition.relative(fd.getOpposite()))) continue;
            int temp0 = temperature(fd), temp1 = temperature(fd.getOpposite());
            if (temp0 > -1 && temp1 > -1) energy += (int) (Math.sqrt(Math.abs(temp0 - temp1)) / 2.0);
        }
        int old = this.energyOutput;
        this.energyOutput = energy == 0 ? -1 : energy;
        if (old != this.energyOutput) setChanged();
    }

    /** Fluido: a temperatura dele (água 300 K, lava 1.300 K); bloco: a tabela do IE; o resto, −1. */
    private int temperature(Direction side) {
        BlockPos pos = this.worldPosition.relative(side);
        BlockState state = this.level.getBlockState(pos);
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            Fluid type = fluid.getType() instanceof FlowingFluid flowing ? flowing.getSource().getType() : fluid.getType();
            return FluidVariantAttributes.getTemperature(FluidVariant.of(type));
        }
        Integer temp = BLOCKS.get(state.getBlock());
        if (temp != null) return temp;
        if (state.is(BlockTags.SNOW)) return 273;
        if (state.is(URANIUM)) return 2000;
        return -1;
    }

    public @Nullable EnergyNode node(@Nullable Direction side) {
        return this.output;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.energyOutput = input.getIntOr("energyOutput", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("energyOutput", this.energyOutput);
    }

    private final class Output implements EnergySource {
        @Override
        public int outputVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long availablePower() {
            return energyOutput > 0 ? Voltages.power(energyOutput) : 0;
        }

        @Override
        public void drawPower(long drawn) {
        }
    }
}
