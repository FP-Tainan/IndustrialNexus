package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.storage.block.LevelEmitterBlock;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Map;

/**
 * Emissor de nível: soma quanto a rede tem dos itens de amostra e liga o sinal de redstone quando a soma chega ao
 * limite escolhido nos botões. Com a rede parada, ou sem amostra, o sinal fica desligado.
 */
public class LevelEmitterBlockEntity extends BusBlockEntity {
    public static final long MAX_THRESHOLD = 1_000_000_000L;
    private static final int[] STEPS = {-1_000, -64, -1, 1, 64, 1_000};

    private long threshold = 1;

    public LevelEmitterBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.LEVEL_EMITTER.get(), pos, state, DyeColor.RED, "gui.industrialnexus.level_emitter.filter");
    }

    public long threshold() {
        return this.threshold;
    }

    public void setThreshold(long threshold) {
        this.threshold = Math.clamp(threshold, 1, MAX_THRESHOLD);
        setChanged();
    }

    @Override
    protected void buildGui(MachineGui gui) {
        super.buildGui(gui);
        gui.text(8, 66, menu -> Component.translatable("gui.industrialnexus.level_emitter.threshold", String.format("%,d", menu.extra(0))));
        String[] labels = {"-1k", "-64", "-1", "+1", "+64", "+1k"};
        for (int i = 0; i < STEPS.length; i++) {
            String label = labels[i];
            gui.button(i, 8 + i * 27, 78, 25, 12, menu -> Component.literal(label));
        }
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id < 0 || id >= STEPS.length) return false;
        setThreshold(this.threshold + STEPS[id]);
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? clamp(this.threshold) : 0;
    }

    @Override
    public void serverTick() {
        if (this.level == null || (this.level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        boolean powered = false;
        if (network != null && network.online()) {
            Map<ItemVariant, Long> contents = network.contents();
            long total = 0;
            boolean any = false;
            for (ItemVariant sample : filters()) {
                any = true;
                total += contents.getOrDefault(sample, 0L);
            }
            powered = any && total >= this.threshold;
        }
        BlockState state = getBlockState();
        if (state.getValue(LevelEmitterBlock.POWERED) != powered) {
            this.level.setBlock(this.worldPosition, state.setValue(LevelEmitterBlock.POWERED, powered), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putLong("Threshold", this.threshold);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.threshold = Math.clamp(input.getLongOr("Threshold", 1L), 1, MAX_THRESHOLD);
    }
}
