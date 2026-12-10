package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySource;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.DynamoBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Dínamo: a cada tique, a rotação que a roda ou o moinho entrega vira Flux ({@code dynamo_output} 3,0 ÷ 3 ×
 * rotação, arredondado para baixo, como no IE) e sai como fonte de baixa tensão pelas faces que não são a frente. O
 * que ninguém usa se perde, como no IE.
 */
public class DynamoBlockEntity extends BlockEntity {
    /** {@code IEServerConfig.MACHINES.dynamo_output}. */
    private static final double DYNAMO_OUTPUT = 3.0;
    private final Output output = new Output();
    private long power;
    private long poweredTick = Long.MIN_VALUE;

    public DynamoBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.DYNAMO.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(DynamoBlock.FACING);
    }

    /** O dínamo que recebe a rotação de quem está em {@code from}, olhando para {@code toward} ({@code IRotationAcceptor}). */
    public static @Nullable DynamoBlockEntity acceptor(Level level, BlockPos from, Direction toward) {
        BlockPos pos = from.relative(toward);
        if (!level.isLoaded(pos)) return null;
        return level.getBlockEntity(pos) instanceof DynamoBlockEntity dynamo && dynamo.facing() == toward.getOpposite() ? dynamo : null;
    }

    /** {@code inputRotation}. */
    public void inputRotation(double rotation) {
        if (this.level == null) return;
        int flux = (int) (DYNAMO_OUTPUT / 3.0 * rotation);
        this.power = Voltages.power(Math.max(0, flux));
        this.poweredTick = this.level.getGameTime();
    }

    /** A potência deste tique ou do anterior (a rede pode andar antes ou depois de quem gira). */
    public long power() {
        if (this.level == null || this.level.getGameTime() - this.poweredTick > 1) return 0;
        return this.power;
    }

    public @Nullable EnergyNode node(@Nullable Direction side) {
        return side == null || side == facing() ? null : this.output;
    }

    private final class Output implements EnergySource {
        @Override
        public int outputVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long availablePower() {
            return power();
        }

        @Override
        public void drawPower(long drawn) {
        }
    }
}
