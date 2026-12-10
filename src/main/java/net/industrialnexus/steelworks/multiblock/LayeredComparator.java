package net.industrialnexus.steelworks.multiblock;

import net.industrialnexus.steelworks.block.entity.StoneMultiblockBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Saída de comparador em camadas do tanque de chapa e do silo ({@code LayeredComparatorOutput.makeForSiloLike} do IE):
 * o bloco do meio de baixo dá o total, de 0 a 15; os blocos de fora da camada {@code y} dão quanto daquela fatia da
 * altura já está cheia, também de 0 a 15.
 */
public final class LayeredComparator {
    private static final BlockPos MASTER = new BlockPos(1, 0, 1);
    private final int layers;
    private final int[] outputs;
    private int master;
    private long last = -1;

    public LayeredComparator(int layers) {
        this.layers = layers;
        this.outputs = new int[layers];
    }

    /** Recalcula com o conteúdo {@code value} de {@code max}; avisa os comparadores das casas que mudaram. */
    public void update(StoneMultiblockBlockEntity machine, long value, long max) {
        if (value == this.last) return;
        this.last = value;
        int total = (int) (15 * value / max);
        if (total != this.master) {
            this.master = total;
            notify(machine, MASTER);
        }
        double layerSize = (double) max / this.layers;
        for (int layer = 0; layer < this.layers; layer++) {
            int output = (int) Math.clamp(15.0 * (value - layer * layerSize) / layerSize, 0.0, 15.0);
            if (output == this.outputs[layer]) continue;
            this.outputs[layer] = output;
            for (int x = 0; x <= 2; x++) {
                for (int z = 0; z <= 2; z++) {
                    if (x != 1 || z != 1) notify(machine, new BlockPos(x, layer, z));
                }
            }
        }
    }

    /** O sinal da casa {@code local}. */
    public int read(BlockPos local) {
        if (local.equals(MASTER)) return this.master;
        boolean center = local.getX() == 1 && local.getZ() == 1;
        return !center && local.getY() >= 0 && local.getY() < this.layers ? this.outputs[local.getY()] : 0;
    }

    private static void notify(StoneMultiblockBlockEntity machine, BlockPos local) {
        Level level = machine.getLevel();
        if (level == null) return;
        BlockPos pos = machine.world(local);
        level.updateNeighbourForOutputSignal(pos, level.getBlockState(pos).getBlock());
    }
}
