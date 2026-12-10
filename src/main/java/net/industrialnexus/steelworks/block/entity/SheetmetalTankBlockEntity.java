package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * Tanque de chapa ({@code SheetmetalTankLogic} do IE): 512 baldes de um fluido só. Entra e sai pelo bloco do meio de
 * baixo e só entra pelo do meio de cima; com sinal de redstone no de baixo, empurra até um balde por tick para cada
 * vizinho dele (os quatro do lado e o de baixo). A chave de fenda nesse bloco inverte o sinal. Balde em qualquer casa
 * enche ou esvazia; o comparador lê o total no bloco de baixo e cada camada nos blocos de fora dela.
 */
public class SheetmetalTankBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled {
    public static final BlockPos IO = new BlockPos(1, 0, 1);
    public static final BlockPos INPUT = new BlockPos(1, 4, 1);
    public static final long MB = FluidConstants.BUCKET / 1000;
    public static final int CAPACITY_MB = 512_000;
    /** Até um balde por vizinho por tick. */
    private static final long PUSH = 1000 * MB;

    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return CAPACITY_MB * MB;
        }

        @Override
        protected void onFinalCommit() {
            changed();
        }
    };
    private final Storage<FluidVariant> inputOnly = FilteringStorage.insertOnlyOf(this.tank);
    private final LayeredComparator comparator = new LayeredComparator(4);
    /** Como no IE ({@code RSState.disabledByDefault}), só solta o fluido com sinal. */
    private boolean redstoneEnables = true;
    private boolean sync;

    public SheetmetalTankBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SHEETMETAL_TANK.get(), pos, state, 0);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        this.comparator.update(this, this.tank.amount, this.tank.getCapacity());
        if (enabled() && !this.tank.isResourceBlank() && this.tank.amount > 0) {
            BlockPos io = world(IO);
            for (Direction side : Direction.values()) {
                if (side == Direction.UP) continue;
                Storage<FluidVariant> target = FluidStorage.SIDED.find(server, io.relative(side), side.getOpposite());
                if (target == null) continue;
                StorageUtil.move(this.tank, target, variant -> true, Math.min(PUSH, this.tank.amount), null);
                if (this.tank.amount == 0) break;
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

    /** Se solta o fluido agora: o sinal no bloco de baixo bate com o controle. */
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

    /** Entra e sai: o bloco do meio de baixo. */
    public Storage<FluidVariant> tank() {
        return this.tank;
    }

    /** Só entra: o bloco do meio de cima. */
    public Storage<FluidVariant> input() {
        return this.inputOnly;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    /** Quanto está cheio, de 0 a 1. */
    public float ratio() {
        return (float) this.tank.amount / this.tank.getCapacity();
    }

    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        return FluidStorageUtil.interactWithFluidStorage(this.tank, player, hand) ? InteractionResult.SUCCESS
                : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    public int comparator(BlockPos local) {
        return this.comparator.read(local);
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
        output.store("Fluid", FluidVariant.CODEC, this.tank.variant);
        output.putLong("Amount", this.tank.amount);
        output.putBoolean("RedstoneEnables", this.redstoneEnables);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.tank.variant = input.read("Fluid", FluidVariant.CODEC).orElse(FluidVariant.blank());
        this.tank.amount = this.tank.variant.isBlank() ? 0 : input.getLongOr("Amount", 0L);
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
