package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Locale;

/** O que o Monitor de Armazenamento mostra: o item de amostra e quanto a rede tem dele (-1 com a rede parada). */
public class StorageMonitorBlockEntity extends BlockEntity {
    public static final int PERIOD = 20;
    private ItemStack sample = ItemStack.EMPTY;
    private long amount = -1;
    private int timer = PERIOD;

    public StorageMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.STORAGE_MONITOR.get(), pos, state);
    }

    public ItemStack sample() {
        return this.sample;
    }

    public long amount() {
        return this.amount;
    }

    public void setSample(ItemStack stack) {
        this.sample = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        this.timer = PERIOD;
        sync();
    }

    public void serverTick() {
        if (++this.timer < PERIOD || this.level == null) return;
        this.timer = 0;
        refresh();
    }

    /** Conta de novo na rede e avisa o cliente se mudou. */
    public void refresh() {
        if (getBlockState().getBlock() instanceof net.industrialnexus.storage.block.CraftingMonitorBlock) {
            refreshCrafting();
            return;
        }
        long now = -1;
        if (!this.sample.isEmpty() && this.level != null) {
            StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
            if (network != null && network.online()) now = network.count(ItemVariant.of(this.sample));
        }
        if (now == this.amount) return;
        this.amount = now;
        sync();
    }

    /** O Monitor de Fabricação: o primeiro item da fila do controlador e quantos dele faltam. */
    private void refreshCrafting() {
        ItemStack nowSample = ItemStack.EMPTY;
        long now = -1;
        StorageNetwork network = this.level == null ? null : StorageNetworks.find(this.level, this.worldPosition);
        if (network != null && network.online() && !network.controllers().isEmpty()
                && this.level.getBlockEntity(network.controllers().get(0)) instanceof NetworkControllerBlockEntity controller) {
            var head = controller.queueSummary().entrySet().stream().findFirst();
            if (head.isPresent()) {
                nowSample = head.get().getKey().toStack();
                now = head.get().getValue();
            }
        }
        if (now == this.amount && ItemStack.isSameItemSameComponents(nowSample, this.sample)) return;
        this.sample = nowSample;
        this.amount = now;
        sync();
    }

    /** "1.5K", "2.3M": o que cabe na frente do bloco. */
    public static String format(long amount) {
        if (amount < 0) return "--";
        if (amount >= 1_000_000_000L) return String.format(Locale.ROOT, "%.1fB", amount / 1_000_000_000.0);
        if (amount >= 1_000_000L) return String.format(Locale.ROOT, "%.1fM", amount / 1_000_000.0);
        if (amount >= 10_000L) return String.format(Locale.ROOT, "%.1fK", amount / 1_000.0);
        return String.valueOf(amount);
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("sample", ItemStack.OPTIONAL_CODEC, this.sample);
        output.putLong("amount", this.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.sample = input.read("sample", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        this.amount = input.getLongOr("amount", -1);
    }
}
