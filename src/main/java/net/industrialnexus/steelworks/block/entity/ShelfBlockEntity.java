package net.industrialnexus.steelworks.block.entity;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.item.CrateItem;
import net.industrialnexus.steelworks.logic.ShelfCrates;
import net.industrialnexus.steelworks.menu.ShelfMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Estante de caixotes ({@code ShelfLogic} do IE): 24 vagas, oito por andar (quatro de largura, duas de fundo), cada uma
 * com um caixote, um caixote reforçado ou uma caixa de shulker. Clique com um deles numa vaga vazia põe; agachado e de
 * mão vazia tira; senão abre a tela do andar. Canos põem e tiram por uma fileira de caixotes conforme a face.
 *
 * <p>Enquanto está na estante, o conteúdo de cada caixote fica solto aqui (27 casas), e volta para o componente do
 * item quando ele sai; o item guardado vai sem conteúdo, que é o que chega ao cliente para o desenho e os nomes.
 */
public class ShelfBlockEntity extends StoneMultiblockBlockEntity {
    public static final int CRATES = 24, CRATE_SLOTS = 27;
    /** {@code ShelfMultiblock}: mestre na perna de trás à esquerda, martelo na passarela do meio da frente, no primeiro andar. */
    public static final BlockPos MASTER = BlockPos.ZERO, TRIGGER = new BlockPos(1, 1, 1);
    private final NonNullList<ItemStack> crates = NonNullList.withSize(CRATES, ItemStack.EMPTY);
    private final List<NonNullList<ItemStack>> contents = new ArrayList<>(CRATES);

    public ShelfBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SHELF.get(), pos, state, 0);
        for (int i = 0; i < CRATES; i++) this.contents.add(NonNullList.withSize(CRATE_SLOTS, ItemStack.EMPTY));
    }

    /** {@code getCrateIndex}: oito por andar, a partir do primeiro (o chão só tem as pernas). */
    public static int crateIndex(BlockPos local) {
        return (local.getY() - 1) * 8 + local.getX() * 2 + local.getZ();
    }

    /** O caixote da vaga, sem o conteúdo (vazio se a vaga estiver livre). */
    public ItemStack crate(int index) {
        return this.crates.get(index);
    }

    public NonNullList<ItemStack> contents(int index) {
        return this.contents.get(index);
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    @Override
    public void serverTick() {
    }

    @Override
    public boolean hasMenu() {
        return false;
    }

    // ── caixotes entrando e saindo ────────────────────────────────────────────────────────

    /** Põe {@code stack} na vaga, abrindo o conteúdo dele. */
    public void put(int index, ItemStack stack) {
        NonNullList<ItemStack> list = this.contents.get(index);
        list.replaceAll(s -> ItemStack.EMPTY);
        ItemContainerContents packed = stack.get(DataComponents.CONTAINER);
        if (packed != null) packed.copyInto(list);
        ItemStack stored = stack.copy();
        stored.remove(DataComponents.CONTAINER);
        this.crates.set(index, stored);
        changed();
    }

    /** O caixote da vaga com o conteúdo de volta no item, como sai da estante. */
    public ItemStack packed(int index) {
        ItemStack stack = this.crates.get(index).copy();
        if (stack.isEmpty()) return stack;
        NonNullList<ItemStack> list = this.contents.get(index);
        if (list.stream().allMatch(ItemStack::isEmpty)) {
            if (stack.getPrototype().has(DataComponents.CONTAINER)) stack.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            else stack.remove(DataComponents.CONTAINER);
        } else {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list.stream().map(ItemStack::copy).toList()));
        }
        if (stack.getItem() instanceof CrateItem) CrateItem.updateEquippable(stack);
        return stack;
    }

    /** Tira o caixote da vaga, com o conteúdo. */
    public ItemStack take(int index) {
        ItemStack stack = packed(index);
        this.crates.set(index, ItemStack.EMPTY);
        this.contents.get(index).replaceAll(s -> ItemStack.EMPTY);
        changed();
        return stack;
    }

    private void changed() {
        setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** {@code ShelfLogic.click}: no chão nada; nos andares, tirar, pôr ou abrir a tela do andar. */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        if (local.getY() < 1) return InteractionResult.PASS;
        if (this.level == null || this.level.isClientSide()) return InteractionResult.SUCCESS;
        int index = crateIndex(local);
        ItemStack held = player.getItemInHand(hand);
        ItemStack stored = this.crates.get(index);
        if (player.isCrouching() && held.isEmpty() && !stored.isEmpty()) {
            player.setItemInHand(hand, take(index));
        } else if (ShelfCrates.isCrate(held.getItem()) && stored.isEmpty()) {
            put(index, held);
            player.setItemInHand(hand, ItemStack.EMPTY);
        } else if (player instanceof ServerPlayer serverPlayer) {
            clicked(world(local));
            serverPlayer.openMenu(this);
        }
        return InteractionResult.SUCCESS;
    }

    /** O nome do caixote olhado ({@code getOverlayText}); vazio no chão e nas vagas livres. */
    public List<Component> overlay(BlockPos local) {
        if (local.getY() < 1) return List.of();
        ItemStack crate = this.crates.get(crateIndex(local));
        return crate.isEmpty() ? List.of() : List.of(crate.getHoverName());
    }

    // ── tela ──────────────────────────────────────────────────────────────────────────────

    /**
     * {@code getMenuItemHandler}: as quatro vagas da fileira clicada no andar dela, da esquerda para a direita de quem
     * olha daquele lado, e depois as quatro da fileira de trás.
     */
    public static int[] menuCrates(BlockPos local) {
        int front = (local.getY() - 1) * 8 + local.getZ();
        int back = front + (local.getZ() > 0 ? -1 : 1);
        return local.getZ() > 0
                ? new int[]{front, front + 2, front + 4, front + 6, back, back + 2, back + 4, back + 6}
                : new int[]{front + 6, front + 4, front + 2, front, back + 6, back + 4, back + 2, back};
    }

    /** A casa local da parte em {@code pos} (a clicada); a do martelo, se ela já não for da estante. */
    public BlockPos localOf(BlockPos pos) {
        if (this.level == null) return TRIGGER;
        BlockState state = this.level.getBlockState(pos);
        return state.getBlock() instanceof StoneMultiblockBlock block ? block.local(state) : TRIGGER;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        BlockPos local = localOf(clickedPos());
        return new ShelfMenu(id, inventory, this, local.getY() < 1 ? TRIGGER : local);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return clickedPos();
    }

    /** As 27 casas de cada caixote de {@code indices}, uma atrás da outra. */
    public Container crateLine(int[] indices) {
        return new CrateLine(indices);
    }

    // ── canos ─────────────────────────────────────────────────────────────────────────────

    /**
     * {@code State.getItemHandler}: pela frente ou por trás, os dois caixotes da fileira; pelos lados, os quatro; por
     * cima (só no último andar), a coluna de três. Sempre a partir do caixote encostado na face, e só os que há.
     */
    public @Nullable Storage<ItemVariant> storage(BlockPos local, Direction side) {
        if (local.getY() == 0 || side == Direction.DOWN) return null;
        Direction toward = worldToTemplate(side, facing());
        List<BlockPos> line = new ArrayList<>();
        if (toward == Direction.UP) {
            if (local.getY() != 3) return null;
            for (int y = 3; y >= 1; y--) line.add(new BlockPos(local.getX(), y, local.getZ()));
        } else {
            BlockPos outside = local.relative(toward);
            if (outside.getX() >= 0 && outside.getX() <= 3 && outside.getZ() >= 0 && outside.getZ() <= 1) return null;
            int length = toward.getAxis() == Direction.Axis.X ? 4 : 2;
            for (int i = 0; i < length; i++) line.add(local.relative(toward, -i));
        }
        int[] indices = line.stream().mapToInt(ShelfBlockEntity::crateIndex).filter(i -> !this.crates.get(i).isEmpty()).toArray();
        return ContainerStorage.of(crateLine(indices), null);
    }

    /** O contrário de {@code SWMultiblocks.templateToWorld}: a direção no molde de uma face do mundo. */
    public static Direction worldToTemplate(Direction world, Direction facing) {
        if (world.getAxis().isVertical()) return world;
        Direction result = world;
        for (Direction step = Direction.SOUTH; step != facing; step = step.getClockWise()) result = result.getCounterClockWise();
        return result;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    // ── salvar, sincronizar e derrubar ───────────────────────────────────────────────────

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        for (int i = 0; i < CRATES; i++) {
            if (this.crates.get(i).isEmpty()) continue;
            Containers.dropItemStack(this.level, pos.getX(), pos.getY(), pos.getZ(), packed(i));
            this.crates.set(i, ItemStack.EMPTY);
            this.contents.get(i).replaceAll(s -> ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int i = 0; i < CRATES; i++) {
            if (this.crates.get(i).isEmpty()) continue;
            output.store("Crate" + i, ItemStack.CODEC, this.crates.get(i));
            output.store("Contents" + i, ItemContainerContents.CODEC,
                    ItemContainerContents.fromItems(this.contents.get(i).stream().map(ItemStack::copy).toList()));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int i = 0; i < CRATES; i++) {
            this.crates.set(i, input.read("Crate" + i, ItemStack.CODEC).orElse(ItemStack.EMPTY));
            NonNullList<ItemStack> list = this.contents.get(i);
            list.replaceAll(s -> ItemStack.EMPTY);
            input.read("Contents" + i, ItemContainerContents.CODEC).ifPresent(packed -> packed.copyInto(list));
        }
    }

    /** Ao cliente vão só os caixotes, sem o que têm dentro ({@code writeSyncNBT}: nome e item de cada vaga). */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        for (int i = 0; i < CRATES; i++) tag.remove("Contents" + i);
        return tag;
    }

    /** {@code ShelfItemHandler}: as casas dos caixotes de uma fileira, vistas como um inventário só. */
    private final class CrateLine implements Container {
        private final int[] indices;

        private CrateLine(int[] indices) {
            this.indices = indices;
        }

        private NonNullList<ItemStack> list(int slot) {
            return ShelfBlockEntity.this.contents.get(this.indices[slot / CRATE_SLOTS]);
        }

        @Override
        public int getContainerSize() {
            return this.indices.length * CRATE_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int index : this.indices) {
                for (ItemStack stack : ShelfBlockEntity.this.contents.get(index)) if (!stack.isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot < 0 || slot >= getContainerSize() ? ItemStack.EMPTY : list(slot).get(slot % CRATE_SLOTS);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack removed = ContainerHelper.removeItem(list(slot), slot % CRATE_SLOTS, amount);
            if (!removed.isEmpty()) setChanged();
            return removed;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ContainerHelper.takeItem(list(slot), slot % CRATE_SLOTS);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            list(slot).set(slot % CRATE_SLOTS, stack);
            setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return CrateBlockEntity.allowed(stack);
        }

        @Override
        public void setChanged() {
            ShelfBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (int index : this.indices) ShelfBlockEntity.this.contents.get(index).replaceAll(s -> ItemStack.EMPTY);
        }
    }
}
