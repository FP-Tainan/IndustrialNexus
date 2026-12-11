package net.industrialnexus.steelworks.block.entity;

import java.util.List;

import net.industrialnexus.steelworks.block.BlueprintShelfBlock;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Estante de plantas ({@code BlueprintShelfBlockEntity} do IE): nove vagas de uma planta cada. A vaga é a que se clica na
 * face (três colunas, três fileiras); com a mão vazia tira a planta para a mão, com outra coisa na mão ela cai no chão,
 * e com uma planta na mão numa vaga vazia ela é guardada. Quebrada, a estante cai vazia e as plantas caem soltas (o
 * saque do IE é o {@code drop_inv} mais o bloco; o {@code getBlockEntityDrop} com as plantas dentro não é usado).
 */
public class BlueprintShelfBlockEntity extends BlockEntity {
    public static final int SLOTS = 9;
    private final NonNullList<ItemStack> inventory = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public BlueprintShelfBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BLUEPRINT_SHELF.get(), pos, state);
    }

    public ItemStack slot(int slot) {
        return this.inventory.get(slot);
    }

    /** Guarda {@code stack} na vaga, sem jogador (para montar cenas). */
    public void put(int slot, ItemStack stack) {
        this.inventory.set(slot, stack.copyWithCount(1));
        if (this.level != null) update(slot, !stack.isEmpty());
    }

    /** A vaga na face {@code side} no ponto {@code local} (0 a 1 dentro do bloco), na conta do IE ({@code getTargetedSlot}). */
    public static int targetedSlot(Direction side, Vec3 local) {
        float u = (float) switch (side) {
            case SOUTH -> local.x;
            case DOWN, UP, NORTH -> 1.0 - local.x;
            case WEST -> local.z;
            case EAST -> 1.0 - local.z;
        };
        float v = (float) (side == Direction.UP ? local.z : local.y);
        int column = Math.min(2, Math.max(0, (int) Math.floor(u * 3.0F)));
        return column + (v < 0.33 ? 6 : v < 0.66 ? 3 : 0);
    }

    public boolean interact(Direction side, Player player, InteractionHand hand, ItemStack held, Vec3 local) {
        if (this.level == null) return false;
        int slot = targetedSlot(side, local);
        ItemStack inSlot = this.inventory.get(slot);
        if (!inSlot.isEmpty()) {
            if (!this.level.isClientSide()) {
                if (held.isEmpty()) player.setItemInHand(hand, inSlot);
                else player.spawnAtLocation((net.minecraft.server.level.ServerLevel) this.level, inSlot, 0.0F);
                this.inventory.set(slot, ItemStack.EMPTY);
                update(slot, false);
            }
            return true;
        }
        if (held.getItem() instanceof BlueprintItem) {
            if (!this.level.isClientSide()) {
                this.inventory.set(slot, held.copyWithCount(1));
                held.shrink(1);
                update(slot, true);
            }
            return true;
        }
        return false;
    }

    private void update(int slot, boolean filled) {
        setChanged();
        BlockState state = getBlockState().setValue(BlueprintShelfBlock.FILLED[slot], filled);
        this.level.setBlock(this.worldPosition, state, Block.UPDATE_ALL);
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    /** O nome da categoria da planta olhada ({@code getOverlayText}); vazio nas vagas livres. */
    public List<Component> overlay(Direction side, Vec3 local) {
        String category = BlueprintItem.category(this.inventory.get(targetedSlot(side, local)));
        if (category.isEmpty() || "invalid_blueprint".equals(category)) return List.of();
        return List.of(Component.translatableWithFallback("desc.industrialnexus.blueprint." + category, category));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.inventory);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int i = 0; i < SLOTS; i++) this.inventory.set(i, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, this.inventory);
    }

    /** Uma estante posta com plantas no item (do modo criativo) já nasce com elas ({@code onBEPlaced}). */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ItemContainerContents contents = components.get(DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(this.inventory);
    }

    /** As plantas caem soltas quando a estante sai ({@code drop_inv}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) net.minecraft.world.Containers.dropContents(this.level, pos, this.inventory);
    }

    /** Ao cliente vão as plantas, para a mira mostrar a categoria. */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
