package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.ItemBatcherBlock;
import net.industrialnexus.steelworks.menu.ItemBatcherMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.wire.RedstoneBundle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * O loteador de itens ({@code ItemBatcherBlockEntity} do IE). Nove filtros com quantidade e, debaixo de cada um, uma casa
 * de espera que só aceita o item do filtro. A cada oito batidas, sem redstone, entrega pela frente: no modo «tudo», só
 * quando todos os filtros estão cheios, e então um lote de cada; no modo «um», cada filtro cheio manda o seu. Cada casa
 * tem uma cor de redstone, acesa pelo conector de interface quando todas as casas daquela cor estão cheias.
 */
public class ItemBatcherBlockEntity extends BlockEntity implements RedstoneBundle.Provider, ExtendedMenuProvider<BlockPos> {
    public static final int NUM_SLOTS = 9;

    public enum BatchMode { SINGLE, ALL }

    private final SimpleContainer filters = new SimpleContainer(NUM_SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ItemBatcherBlockEntity.this.changed();
        }
    };
    private final SimpleContainer buffers = new SimpleContainer(NUM_SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return isSameIgnoreDurability(filters.getItem(slot), stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ItemBatcherBlockEntity.this.changed();
        }
    };
    private final Storage<ItemVariant> insertion = FilteringStorage.insertOnlyOf(ContainerStorage.of(this.buffers, null));
    private BatchMode batchMode = BatchMode.ALL;
    private final DyeColor[] redstoneColors = new DyeColor[NUM_SLOTS];
    private final RedstoneBundle bundle = new RedstoneBundle() {
        @Override
        public void updateInput(byte[] signals, Direction side) {
            for (DyeColor dye : redstoneOutputs()) signals[dye.getId()] = (byte) Math.max(signals[dye.getId()], 15);
        }
    };

    public ItemBatcherBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ITEM_BATCHER.get(), pos, state);
        java.util.Arrays.fill(this.redstoneColors, DyeColor.WHITE);
    }

    private void changed() {
        setChanged();
        this.bundle.markDirty();
    }

    public SimpleContainer filters() {
        return this.filters;
    }

    public SimpleContainer buffers() {
        return this.buffers;
    }

    public Direction facing() {
        return getBlockState().getValue(ItemBatcherBlock.FACING);
    }

    /** Só por trás se põe ({@code facing == getFacing().getOpposite()}), e nada se tira. */
    public @Nullable Storage<ItemVariant> storage(@Nullable Direction side) {
        return side == facing().getOpposite() ? this.insertion : null;
    }

    @Override
    public RedstoneBundle bundle(Direction side) {
        return this.bundle;
    }

    public BatchMode batchMode() {
        return this.batchMode;
    }

    public void setBatchMode(BatchMode mode) {
        this.batchMode = mode;
        setChanged();
    }

    public DyeColor color(int slot) {
        return this.redstoneColors[slot];
    }

    public void setColor(int slot, DyeColor color) {
        this.redstoneColors[slot] = color;
        changed();
    }

    /** {@code ItemUtils.isSameIgnoreDurability}: apesar do nome, o desgaste das ferramentas tem de ser o mesmo. */
    public static boolean isSameIgnoreDurability(ItemStack a, ItemStack b) {
        if (a == b) return true;
        if (a.isEmpty() != b.isEmpty()) return false;
        if (a.isEmpty()) return true;
        if (!a.is(b.getItem())) return false;
        return !a.isDamageableItem() || a.getDamageValue() == b.getDamageValue();
    }

    /** {@code isFilterMatched}: a casa de espera tem o item do filtro, ao menos na quantidade dele. */
    public boolean isFilterMatched(int slot) {
        ItemStack filter = this.filters.getItem(slot);
        ItemStack buffer = this.buffers.getItem(slot);
        return isSameIgnoreDurability(filter, buffer) && buffer.getCount() >= filter.getCount();
    }

    /** {@code tickServer}: a cada oito batidas, sem redstone, manda os lotes prontos para a frente. */
    public void serverTick() {
        if (this.level == null || this.level.getGameTime() % 8L != 0L || this.level.hasNeighborSignal(this.worldPosition)) return;
        Direction facing = facing();
        Storage<ItemVariant> output = ItemStorage.SIDED.find(this.level, this.worldPosition.relative(facing), facing.getOpposite());
        if (output == null) return;
        boolean matched = true;
        if (this.batchMode == BatchMode.ALL) {
            for (int slot = 0; slot < NUM_SLOTS; slot++) {
                if (!this.filters.getItem(slot).isEmpty()) matched &= isFilterMatched(slot);
            }
        }
        if (!matched) return;
        boolean anySent = false;
        for (int slot = 0; slot < NUM_SLOTS; slot++) {
            ItemStack filter = this.filters.getItem(slot);
            if (filter.isEmpty() || (this.batchMode != BatchMode.ALL && !isFilterMatched(slot))) continue;
            ItemStack buffer = this.buffers.getItem(slot);
            long sent = 0;
            if (!buffer.isEmpty()) {
                try (Transaction transaction = Transaction.openOuter()) {
                    sent = output.insert(ItemVariant.of(buffer), Math.min(filter.getCount(), buffer.getCount()), transaction);
                    transaction.commit();
                }
            }
            buffer.shrink((int) sent);
            if (buffer.isEmpty()) this.buffers.setItem(slot, ItemStack.EMPTY);
            anySent = true;
        }
        if (anySent) {
            this.buffers.setChanged();
            this.bundle.markDirty();
        }
    }

    /** {@code calculateRedstoneOutputs}: as cores em que todas as casas com filtro estão cheias. */
    public List<DyeColor> redstoneOutputs() {
        Map<DyeColor, Boolean> map = new EnumMap<>(DyeColor.class);
        for (int slot = 0; slot < NUM_SLOTS; slot++) {
            if (this.filters.getItem(slot).isEmpty()) continue;
            DyeColor dye = this.redstoneColors[slot];
            Boolean before = map.get(dye);
            map.put(dye, before != null ? before && isFilterMatched(slot) : isFilterMatched(slot));
        }
        List<DyeColor> on = new ArrayList<>();
        map.forEach((dye, value) -> { if (value) on.add(dye); });
        return on;
    }

    /** Quebrado, o loteador solta o que esperava ({@code drop_inv}); os filtros são só cópias e somem. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.buffers);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("filters", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(this.filters.getItems()));
        output.store("buffers", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(this.buffers.getItems()));
        output.putByte("batchMode", (byte) this.batchMode.ordinal());
        List<Integer> colors = new ArrayList<>();
        for (DyeColor color : this.redstoneColors) colors.add(color.getId());
        output.store("redstoneColors", Codec.INT.listOf(), colors);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        load(input.read("filters", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of()), this.filters.getItems());
        load(input.read("buffers", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of()), this.buffers.getItems());
        int mode = input.getByteOr("batchMode", (byte) BatchMode.ALL.ordinal());
        this.batchMode = BatchMode.values()[Math.floorMod(mode, BatchMode.values().length)];
        List<Integer> colors = input.read("redstoneColors", Codec.INT.listOf()).orElse(List.of());
        if (colors.size() >= NUM_SLOTS) for (int i = 0; i < NUM_SLOTS; i++) this.redstoneColors[i] = DyeColor.byId(colors.get(i));
    }

    private static void load(List<ItemStack> from, NonNullList<ItemStack> into) {
        for (int i = 0; i < into.size(); i++) into.set(i, i < from.size() ? from.get(i) : ItemStack.EMPTY);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ItemBatcherMenu(containerId, inventory, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }
}
