package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.storage.block.BuddingQuartzBlock;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Acelerador de Crescimento: aparelho de rede que, com a rede ligada, dá um tique de crescimento a mais por segundo a
 * cada Quartzo Brotador (ou ametista brotadora) encostado nele.
 */
public class GrowthAcceleratorBlockEntity extends MachineBlockEntity {
    public static final int PERIOD = 20;
    private int timer;
    private int working;

    public GrowthAcceleratorBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.GROWTH_ACCELERATOR.get(), pos, state, 0);
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(34, 30, menu -> menu.extra(0) < 0 ? Component.translatable("gui.industrialnexus.growth_accelerator.offline")
                : Component.translatable("gui.industrialnexus.growth_accelerator.working", menu.extra(0)));
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.working : 0;
    }

    @Override
    public void serverTick() {
        if (++this.timer < PERIOD || !(this.level instanceof ServerLevel level)) return;
        this.timer = 0;
        this.working = pulse(level);
    }

    /** Um tique a mais em cada brotador vizinho; devolve quantos eram, ou -1 sem rede ligada. */
    public int pulse(ServerLevel level) {
        StorageNetwork network = StorageNetworks.find(level, this.worldPosition);
        if (network == null || !network.online()) return -1;
        int count = 0;
        for (Direction direction : Direction.values()) {
            BlockPos pos = this.worldPosition.relative(direction);
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof BuddingQuartzBlock) && !state.is(Blocks.BUDDING_AMETHYST)) continue;
            state.randomTick(level, pos, level.getRandom());
            count++;
        }
        return count;
    }
}
