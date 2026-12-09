package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Extrator de fluido de árvore ({@code TreeFluidExtractorTile}): sem energia, tira látex do tronco atrás dele a cada
 * 5 ticks. Cada extração tem 0,5% de chance de rachar o tronco; na 8ª rachadura o tronco some (extratores no mesmo
 * tronco racham juntos). Enche baldes com o látex.
 */
public class TreeFluidExtractorBlockEntity extends MachineBlockEntity {
    public static final int TANK_MB = 8_000;
    /** Rachaduras por tronco, por dimensão e posição (compartilhadas entre extratores). */
    private static final Map<String, Integer> CRACKS = new HashMap<>();

    private final MachineTank tank;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public TreeFluidExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.TREE_FLUID_EXTRACTOR.get(), pos, state, 0);
        this.tank = addTank("latex", TANK_MB, DyeColor.GRAY, 17, 25,
                variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.LATEX)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 44, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 44, 61, 1, stack -> false, true);
    }

    @Override
    public void serverTick() {
        Level level = this.level;
        if (level == null) return;
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.tank);
        if (this.tank.room() <= 0 || level.getGameTime() % 5 != 0) return;

        BlockPos logPos = this.worldPosition.relative(getBlockState().getValue(IMMachineBlock.FACING).getOpposite());
        String key = level.dimension() + "@" + logPos.asLong();
        int latex = ExtractorEntries.latexPerExtraction(level.getBlockState(logPos));
        if (latex <= 0) {
            CRACKS.remove(key);
            return;
        }
        this.tank.fill(IMFluids.fluid(IMFluids.Kind.LATEX), latex * MachineTank.MB);
        if (level.getRandom().nextDouble() <= ExtractorEntries.BREAK_CHANCE) {
            int cracks = CRACKS.merge(key, 1, Integer::sum);
            if (cracks > 7) {
                CRACKS.remove(key);
                level.destroyBlockProgress(logPos.hashCode(), logPos, -1);
                level.removeBlock(logPos, false);
            } else {
                level.destroyBlockProgress(logPos.hashCode(), logPos, cracks);
            }
        }
    }

    public MachineTank tank() {
        return this.tank;
    }
}
