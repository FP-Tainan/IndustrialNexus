package net.industrialnexus.steelworks.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.menu.CrateMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecartContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * Carrinho com caixote ({@code CrateMinecartEntity} e {@code ReinforcedCrateMinecartEntity} do IE): as 27 pilhas e a tela
 * do caixote. Quebrado, vira um item só, com o conteúdo dentro, em vez de espalhar como o carrinho com baú. O do caixote
 * reforçado não sente explosão. Funis e trilhos detectores o veem como um baú.
 */
public class CrateMinecart extends AbstractMinecartContainer implements ExtendedMenuProvider<BlockPos> {
    public CrateMinecart(EntityType<? extends CrateMinecart> type, Level level) {
        super(type, level);
    }

    public boolean reinforced() {
        return getType() == SWEntities.MINECART_REINFORCED_CRATE.get();
    }

    @Override
    protected Item getDropItem() {
        return (reinforced() ? SWItems.MINECART_REINFORCED_CRATE : SWItems.MINECART_WOODEN_CRATE).get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getDropItem());
    }

    @Override
    public int getContainerSize() {
        return CrateBlockEntity.CONTAINER_SIZE;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return CrateBlockEntity.allowed(stack);
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return (reinforced() ? SWBlocks.REINFORCED_CRATE : SWBlocks.CRATE).get().defaultBlockState();
    }

    /** {@code ReinforcedCrateMinecartEntity.ignoreExplosion}. */
    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return reinforced() || super.ignoreExplosion(explosion);
    }

    /** A tela do caixote; o nome escrito nela não fica, como no IE (lá ele vai para o caixote de dentro, que ninguém vê). */
    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new CrateMenu(containerId, inventory, blockPosition(), this);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return blockPosition();
    }

    /** {@code IEMinecartEntity.destroy}: o item do carrinho leva o conteúdo ({@code writeTileToItem}) e o nome. */
    @Override
    public void destroy(ServerLevel level, DamageSource source) {
        ItemStack stack = getPickResult();
        if (getItemStacks().stream().anyMatch(item -> !item.isEmpty())) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItemStacks()));
        }
        stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        // esvaziado antes de sumir: senão a remoção espalharia o que agora está no item
        getItemStacks().replaceAll(item -> ItemStack.EMPTY);
        kill(level);
        if (level.getGameRules().get(GameRules.ENTITY_DROPS)) spawnAtLocation(level, stack);
    }

    /** {@code readTileFromItem}: posto do item, o carrinho recebe o conteúdo dele. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ItemContainerContents contents = components.get(DataComponents.CONTAINER);
        if (contents != null) contents.copyInto(getItemStacks());
    }
}
