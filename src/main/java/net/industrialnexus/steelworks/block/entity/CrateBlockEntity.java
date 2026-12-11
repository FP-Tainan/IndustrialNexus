package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.nexus.mixin.BaseContainerBlockEntityAccessor;
import net.industrialnexus.steelworks.menu.CrateMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Caixote de madeira e caixote reforçado ({@code WoodenCrateBlockEntity} do IE): 27 pilhas, como um baú, e o sinal do
 * comparador pelo quanto está cheio. Seis marteladas com o jogador agachado lacram o caixote; lacrado ele não abre, e
 * quebrado leva o conteúdo dentro do item. Aberto, quebrado espalha o conteúdo. Guarda o nome e os encantamentos do item.
 */
public class CrateBlockEntity extends RandomizableContainerBlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int CONTAINER_SIZE = 27;
    public static final int HITS_TO_SEAL = 6;

    private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    private ItemEnchantments enchantments = ItemEnchantments.EMPTY;
    private int sealingProgress;

    public CrateBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CRATE.get(), pos, state);
    }

    /** {@code IEApi.isAllowedInCrate}: nada que não caiba em recipiente (caixas de shulker, por exemplo). */
    public static boolean allowed(ItemStack stack) {
        return stack.getItem().canFitInsideContainerItems();
    }

    public boolean isSealed() {
        return this.sealingProgress >= HITS_TO_SEAL;
    }

    public int sealingProgress() {
        return this.sealingProgress;
    }

    /** Uma martelada: devolve se esta foi a que lacrou. */
    public boolean hammer() {
        if (isSealed()) return false;
        this.sealingProgress++;
        setChanged();
        return isSealed();
    }

    /** O nome escrito na tela; em branco volta ao nome do bloco. */
    public void rename(String name) {
        ((BaseContainerBlockEntityAccessor) this).industrialnexus$setName(name.isBlank() ? null : Component.literal(name));
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    public ItemEnchantments enchantments() {
        return this.enchantments;
    }

    // ── recipiente ─────────────────────────────────────────────────────────────────────

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return allowed(stack);
    }

    @Override
    public boolean canOpen(Player player) {
        return super.canOpen(player) && !isSealed();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(getBlockState().is(SWBlocks.REINFORCED_CRATE.get())
                ? "block.industrialnexus.reinforced_crate" : "block.industrialnexus.crate");
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new CrateMenu(containerId, inventory, this);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    /** Aberto, o conteúdo se espalha ao quebrar; lacrado, vai no item (ou, se a explosão desfez o caixote, pelo saque). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (!isSealed()) super.preRemoveSideEffects(pos, state);
    }

    // ── salvar e componentes ───────────────────────────────────────────────────────────

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        if (!tryLoadLootTable(input)) ContainerHelper.loadAllItems(input, this.items);
        this.enchantments = input.read("enchantments", ItemEnchantments.CODEC).orElse(ItemEnchantments.EMPTY);
        this.sealingProgress = input.getIntOr("sealingProgress", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!trySaveLootTable(output)) ContainerHelper.saveAllItems(output, this.items);
        if (!this.enchantments.isEmpty()) output.store("enchantments", ItemEnchantments.CODEC, this.enchantments);
        output.putInt("sealingProgress", this.sealingProgress);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.enchantments = components.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    /** O item só leva o conteúdo se o caixote estava lacrado ({@code getBlockEntityDrop}). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!isSealed()) components.set(DataComponents.CONTAINER, null);
        if (!this.enchantments.isEmpty()) components.set(DataComponents.ENCHANTMENTS, this.enchantments);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("enchantments");
    }

    /** Ao cliente vai só o nome, para aparecer na mira ({@code getUpdateTag} do IE). */
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.remove("Items");
        tag.remove("sealingProgress");
        return tag;
    }

    public @Nullable Component customName() {
        return getCustomName();
    }
}
