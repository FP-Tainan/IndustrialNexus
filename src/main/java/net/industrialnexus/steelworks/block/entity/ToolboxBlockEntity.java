package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.item.ToolboxItem;
import net.industrialnexus.steelworks.menu.ToolboxMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * A caixa de ferramentas posta ({@code ToolboxBlockEntity} do IE): as 23 casas do item, o nome e os encantamentos.
 * Como no IE, não se liga a funis nem a canos (não é um recipiente do mundo, só da tela); quebrada, tudo volta no item
 * pelo saque; a explosão que a desfaz leva o conteúdo junto.
 */
public class ToolboxBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    private final NonNullList<ItemStack> items = NonNullList.withSize(ToolboxItem.SLOT_COUNT, ItemStack.EMPTY);
    private @Nullable Component name;
    private ItemEnchantments enchantments = ItemEnchantments.EMPTY;
    /** As casas para a tela ({@code ItemStackHandler(be.getInventory())}). */
    private final Container view = new Container() {
        @Override
        public int getContainerSize() {
            return ToolboxItem.SLOT_COUNT;
        }

        @Override
        public boolean isEmpty() {
            return ToolboxBlockEntity.this.items.stream().allMatch(ItemStack::isEmpty);
        }

        @Override
        public ItemStack getItem(int slot) {
            return ToolboxBlockEntity.this.items.get(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int count) {
            ItemStack taken = ContainerHelper.removeItem(ToolboxBlockEntity.this.items, slot, count);
            if (!taken.isEmpty()) setChanged();
            return taken;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ContainerHelper.takeItem(ToolboxBlockEntity.this.items, slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ToolboxBlockEntity.this.items.set(slot, stack);
            setChanged();
        }

        @Override
        public void setChanged() {
            ToolboxBlockEntity.this.setChanged();
        }

        /** {@code blockCtx}: a caixa ainda está ali e o jogador a até oito blocos. */
        @Override
        public boolean stillValid(Player player) {
            BlockPos pos = ToolboxBlockEntity.this.worldPosition;
            return !isRemoved() && ToolboxBlockEntity.this.level != null && ToolboxBlockEntity.this.level.getBlockEntity(pos) == ToolboxBlockEntity.this
                    && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
        }

        @Override
        public void clearContent() {
            ToolboxBlockEntity.this.items.clear();
            setChanged();
        }
    };

    public ToolboxBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TOOLBOX.get(), pos, state);
    }

    public Container container() {
        return this.view;
    }

    /** {@code onBEPlaced}: o conteúdo, o nome (se o item tinha um) e os encantamentos do item posto. */
    public void placedFrom(ItemStack stack) {
        applyComponentsFromItemStack(stack);
        setChanged();
    }

    /** {@code getBlockEntityDrop}: a caixa de ferramentas com tudo o que o bloco guarda. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(SWItems.TOOLBOX.get());
        stack.applyComponents(collectComponents());
        return stack;
    }

    // ── tela ────────────────────────────────────────────────────────────────────────────

    @Override
    public Component getDisplayName() {
        return this.name != null ? this.name : Component.translatable("item.industrialnexus.toolbox");
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ToolboxMenu(containerId, inventory, this);
    }

    // ── salvar e componentes ───────────────────────────────────────────────────────────

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.items.clear();
        ContainerHelper.loadAllItems(input, this.items);
        this.name = parseCustomNameSafe(input, "name");
        this.enchantments = input.read("enchantments", ItemEnchantments.CODEC).orElse(ItemEnchantments.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, this.items);
        output.storeNullable("name", ComponentSerialization.CODEC, this.name);
        if (!this.enchantments.isEmpty()) output.store("enchantments", ItemEnchantments.CODEC, this.enchantments);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        this.items.clear();
        components.getOrDefault(SWComponents.TOOL_CONTENTS.get(), ItemContainerContents.EMPTY).copyInto(this.items);
        this.name = components.get(DataComponents.CUSTOM_NAME);
        this.enchantments = components.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!this.items.stream().allMatch(ItemStack::isEmpty)) components.set(SWComponents.TOOL_CONTENTS.get(), ItemContainerContents.fromItems(this.items));
        if (this.name != null) components.set(DataComponents.CUSTOM_NAME, this.name);
        if (!this.enchantments.isEmpty()) components.set(DataComponents.ENCHANTMENTS, this.enchantments);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("Items");
        output.discard("name");
        output.discard("enchantments");
    }
}
