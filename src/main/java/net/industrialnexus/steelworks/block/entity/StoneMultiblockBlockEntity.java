package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Mestre de uma estrutura de pedra: o inventário, a lógica de cada tick e a tela. Canos chegam aqui por qualquer
 * casa da estrutura ({@code registerEverywhere} do IE).
 */
public abstract class StoneMultiblockBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    protected final SimpleContainer inventory;
    private @Nullable Storage<ItemVariant> itemStorage;
    private @Nullable List<Storage<ItemVariant>> slotStorages;

    protected StoneMultiblockBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.inventory = new SimpleContainer(slots) {
            @Override
            public void setChanged() {
                super.setChanged();
                StoneMultiblockBlockEntity.this.setChanged();
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return StoneMultiblockBlockEntity.this.canInsert(slot, stack);
            }
        };
    }

    public abstract void serverTick();

    /** Efeitos do lado do cliente (fumaça), só no mestre. */
    public void clientTick() {
    }

    private @Nullable BlockPos clickedPos;

    /** A casa em que o jogador clicou para abrir a tela ({@code clickedPos} do IE). */
    public void clicked(BlockPos pos) {
        this.clickedPos = pos.immutable();
    }

    /** Onde a tela foi aberta; o mestre, se ninguém clicou. */
    public BlockPos clickedPos() {
        return this.clickedPos != null ? this.clickedPos : this.worldPosition;
    }

    /** Abre tela ao clicar; o britador não tem. */
    public boolean hasMenu() {
        return true;
    }

    /** Alguém entrou na casa {@code local} da estrutura (só no servidor). */
    public void onEntityInside(BlockPos local, Entity entity) {
    }

    /** Clique com um item na casa {@code local} (o balde no tanque de chapa); por padrão, segue como mão vazia. */
    public net.minecraft.world.InteractionResult useItem(net.minecraft.world.entity.player.Player player,
                                                         net.minecraft.world.InteractionHand hand, BlockPos local) {
        return net.minecraft.world.InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** O sinal de comparador da casa {@code local}; nenhum por padrão. */
    public int comparator(BlockPos local) {
        return 0;
    }

    /** A casa {@code local} do molde no mundo. */
    public BlockPos world(BlockPos local) {
        return block().structure().toWorld(this.worldPosition, getBlockState().getValue(StoneMultiblockBlock.FACING), local);
    }

    /** O que canos e o shift-clique podem pôr no slot. */
    public abstract boolean canInsert(int slot, ItemStack stack);

    /** Se canos podem tirar do slot. */
    protected abstract boolean canExtract(int slot);

    public SimpleContainer inventory() {
        return this.inventory;
    }

    protected StoneMultiblockBlock block() {
        return (StoneMultiblockBlock) getBlockState().getBlock();
    }

    protected boolean isActive() {
        return getBlockState().getValue(StoneMultiblockBlock.ACTIVE);
    }

    protected void setActive(boolean active) {
        if (this.level != null) {
            block().structure().setActive(this.level, this.worldPosition, getBlockState().getValue(StoneMultiblockBlock.FACING), active);
        }
    }

    /** Os slots vistos de fora, cada um com o filtro de entrada e saída. */
    public Storage<ItemVariant> itemStorage() {
        if (this.itemStorage == null) this.itemStorage = new CombinedStorage<>(slotStorages());
        return this.itemStorage;
    }

    /** Só alguns slots vistos de fora, com os mesmos filtros. */
    protected Storage<ItemVariant> slots(int... indices) {
        List<Storage<ItemVariant>> chosen = new ArrayList<>();
        for (int index : indices) chosen.add(slotStorages().get(index));
        return new CombinedStorage<>(chosen);
    }

    private List<Storage<ItemVariant>> slotStorages() {
        if (this.slotStorages == null) {
            ContainerStorage all = ContainerStorage.of(this.inventory, null);
            List<Storage<ItemVariant>> slots = new ArrayList<>();
            for (int i = 0; i < this.inventory.getContainerSize(); i++) {
                int slot = i;
                slots.add(new FilteringStorage<>(all.getSlot(slot)) {
                    @Override
                    protected boolean canInsert(ItemVariant resource) {
                        return StoneMultiblockBlockEntity.this.canInsert(slot, resource.toStack());
                    }

                    @Override
                    protected boolean canExtract(ItemVariant resource) {
                        return StoneMultiblockBlockEntity.this.canExtract(slot);
                    }
                });
            }
            this.slotStorages = slots;
        }
        return this.slotStorages;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.inventory);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < this.inventory.getContainerSize(); slot++) {
            output.store("Slot" + slot, ItemStack.OPTIONAL_CODEC, this.inventory.getItem(slot));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < this.inventory.getContainerSize(); slot++) {
            this.inventory.setItem(slot, input.read("Slot" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }
}
