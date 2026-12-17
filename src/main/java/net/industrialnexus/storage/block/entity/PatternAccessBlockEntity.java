package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Terminal de Acesso a Padrões: conhece os Provedores de Padrões da rede. A tela ({@code PatternAccessMenu}) mostra os
 * padrões de todos eles numa grade só, uma linha por provedor.
 */
public class PatternAccessBlockEntity extends MachineBlockEntity {
    public static final int PERIOD = 20;

    private List<BlockPos> providers = List.of();
    private int timer = PERIOD;

    public PatternAccessBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.PATTERN_ACCESS.get(), pos, state, 0);
    }

    public List<BlockPos> providers() {
        return this.providers;
    }

    @Override
    public void serverTick() {
        if (++this.timer < PERIOD) return;
        this.timer = 0;
        refresh();
    }

    /** Lê de novo os provedores da rede, em ordem fixa (para a grade não embaralhar). */
    public void refresh() {
        List<BlockPos> found = new ArrayList<>();
        StorageNetwork network = this.level == null ? null : StorageNetworks.find(this.level, this.worldPosition);
        if (network != null && network.online()) {
            for (PatternProviderBlockEntity provider : network.providers()) found.add(provider.getBlockPos());
        }
        found.sort(Comparator.comparingLong(BlockPos::asLong));
        this.providers = found;
    }
}
