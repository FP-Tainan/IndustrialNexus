package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Âncora Espacial: aparelho de rede que, com a rede ligada, mantém carregado o pedaço de mundo (chunk) em que está,
 * mesmo sem jogador por perto. Rede desligada ou âncora quebrada soltam o pedaço.
 */
public class SpatialAnchorBlockEntity extends MachineBlockEntity {
    public static final int PERIOD = 20;
    private int timer = PERIOD;
    private boolean holding;

    public SpatialAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.SPATIAL_ANCHOR.get(), pos, state, 0);
    }

    public boolean holding() {
        return this.holding;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(34, 30, menu -> Component.translatable(menu.extra(0) == 1 ? "gui.industrialnexus.spatial_anchor.holding" : "gui.industrialnexus.spatial_anchor.offline"));
    }

    @Override
    protected int extraData(int index) {
        return index == 0 && this.holding ? 1 : 0;
    }

    @Override
    public void serverTick() {
        if (++this.timer < PERIOD) return;
        this.timer = 0;
        refresh();
    }

    /** Confere a rede e prende ou solta o pedaço conforme ela esteja ligada. */
    public void refresh() {
        if (!(this.level instanceof ServerLevel level)) return;
        StorageNetwork network = StorageNetworks.find(level, this.worldPosition);
        hold(level, network != null && network.online());
    }

    private void hold(ServerLevel level, boolean wanted) {
        ChunkPos chunk = ChunkPos.containing(this.worldPosition);
        // o jogo guarda os pedaços presos com o mundo: confere lá, e não só na memória da âncora
        if (wanted != level.getForceLoadedChunks().contains(chunk.pack())) level.setChunkForced(chunk.x(), chunk.z(), wanted);
        this.holding = wanted;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel level) hold(level, false);
    }
}
