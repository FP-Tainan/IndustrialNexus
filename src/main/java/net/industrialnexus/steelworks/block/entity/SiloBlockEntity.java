package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.steelworks.multiblock.LayeredComparator;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Silo ({@code SiloLogic} do IE): 41.472 itens de um tipo só (648 pilhas). Canos põem e tiram pelo bloco do meio de
 * baixo e pelo do meio de cima; com sinal de redstone no de baixo, a cada 8 ticks solta um item para cada vizinho dele
 * (os quatro do lado e o de baixo). A chave de fenda nesse bloco inverte o sinal. Ao quebrar, derruba tudo o que tem.
 */
public class SiloBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled {
    public static final BlockPos IO = new BlockPos(1, 0, 1);
    public static final BlockPos TOP = new BlockPos(1, 6, 1);
    public static final int CAPACITY = 41_472;

    private final SingleVariantStorage<ItemVariant> storage = new SingleVariantStorage<>() {
        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant variant) {
            return CAPACITY;
        }

        @Override
        protected void onFinalCommit() {
            changed();
        }
    };
    private final LayeredComparator comparator = new LayeredComparator(6);
    /** Como no IE ({@code RSState.disabledByDefault}), só solta com sinal. */
    private boolean redstoneEnables = true;
    private boolean sync;

    public SiloBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SILO.get(), pos, state, 0);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        this.comparator.update(this, this.storage.amount, CAPACITY);
        if (!this.storage.isResourceBlank() && this.storage.amount > 0 && server.getGameTime() % 8 == 0 && enabled()) {
            BlockPos io = world(IO);
            for (Direction side : Direction.values()) {
                if (side == Direction.UP) continue;
                Storage<ItemVariant> target = ItemStorage.SIDED.find(server, io.relative(side), side.getOpposite());
                if (target == null) continue;
                StorageUtil.move(this.storage, target, variant -> true, 1, null);
                if (this.storage.amount == 0) break;
            }
        }
        if (this.sync) {
            this.sync = false;
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private void changed() {
        setChanged();
        this.sync = true;
    }

    /** Se solta os itens agora: o sinal no bloco de baixo bate com o controle. */
    public boolean enabled() {
        return this.level != null && this.redstoneEnables == this.level.hasNeighborSignal(world(IO));
    }

    @Override
    public boolean isRedstonePart(BlockPos local) {
        return local.equals(IO);
    }

    @Override
    public void toggleRedstone() {
        this.redstoneEnables = !this.redstoneEnables;
        setChanged();
    }

    @Override
    public boolean redstoneEnables() {
        return this.redstoneEnables;
    }

    /** Põe e tira: os blocos do meio de baixo e de cima. */
    public Storage<ItemVariant> storage() {
        return this.storage;
    }

    public ItemVariant item() {
        return this.storage.variant;
    }

    public long count() {
        return this.storage.amount;
    }

    @Override
    public int comparator(BlockPos local) {
        return this.comparator.read(local);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null || this.storage.isResourceBlank()) return;
        int stackSize = this.storage.variant.toStack().getMaxStackSize();
        for (long left = this.storage.amount; left > 0; left -= stackSize) {
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), this.storage.variant.toStack((int) Math.min(stackSize, left)));
        }
        this.storage.amount = 0;
        this.storage.variant = ItemVariant.blank();
    }

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("Item", ItemVariant.CODEC, this.storage.variant);
        output.putLong("Count", this.storage.amount);
        output.putBoolean("RedstoneEnables", this.redstoneEnables);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.storage.variant = input.read("Item", ItemVariant.CODEC).orElse(ItemVariant.blank());
        this.storage.amount = this.storage.variant.isBlank() ? 0 : input.getLongOr("Count", 0L);
        this.redstoneEnables = input.getBooleanOr("RedstoneEnables", true);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
