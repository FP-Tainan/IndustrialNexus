package net.industrialnexus.steelworks.entity;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.ic2.registry.IC2Components;
import net.industrialnexus.steelworks.block.BarrelBlock;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * Carrinho com barril ({@code BarrelMinecartEntity} e {@code MetalBarrelMinecartEntity} do IE): leva um barril inteiro,
 * com os 12 baldes, e o balde (ou outro recipiente) enche e esvazia como no bloco, com as mesmas recusas do barril de
 * madeira. Quebrado, vira um item só, com o fluido dentro. No trilho detector, o comparador lê o quanto está cheio.
 */
public class BarrelMinecart extends AbstractMinecart {
    /** {@code containedBlockEntity}: o barril de dentro, sem mundo; o carrinho só usa o tanque dele. */
    private final BarrelBlockEntity barrel;

    public BarrelMinecart(EntityType<? extends BarrelMinecart> type, Level level) {
        super(type, level);
        this.barrel = new BarrelBlockEntity(BlockPos.ZERO, getDefaultDisplayBlockState());
    }

    public boolean metal() {
        return getType() == SWEntities.MINECART_METAL_BARREL.get();
    }

    public BarrelBlockEntity barrel() {
        return this.barrel;
    }

    /** {@code getComparatorLevel}: o do barril. */
    public int comparator() {
        return this.barrel.comparator();
    }

    @Override
    protected Item getDropItem() {
        return (metal() ? SWItems.MINECART_METAL_BARREL : SWItems.MINECART_WOODEN_BARREL).get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(getDropItem());
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return (metal() ? SWBlocks.METAL_BARREL : SWBlocks.WOODEN_BARREL).get().defaultBlockState();
    }

    /** Com um recipiente de fluido na mão, o barril responde; sem, o clique passa. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        if (FluidStorage.ITEM.find(stack, ContainerItemContext.forPlayerInteraction(player, hand)) == null) return InteractionResult.PASS;
        if (!level().isClientSide()) BarrelBlock.interact(this.barrel, player, hand, stack);
        return InteractionResult.SUCCESS;
    }

    /** {@code IEMinecartEntity.destroy}: o item do carrinho leva o fluido ({@code writeTileToItem}) e o nome. */
    @Override
    protected void destroy(ServerLevel level, DamageSource source) {
        kill(level);
        if (!level.getGameRules().get(GameRules.ENTITY_DROPS)) return;
        ItemStack stack = getPickResult();
        if (this.barrel.amount() > 0) stack.set(IC2Components.STORED_FLUID.get(), new StoredFluid(this.barrel.fluid(), this.barrel.amount()));
        stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        spawnAtLocation(level, stack);
    }

    /** {@code readTileFromItem}. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        StoredFluid fluid = components.get(IC2Components.STORED_FLUID.get());
        if (fluid != null) this.barrel.setFluid(fluid.variant(), fluid.amount());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (this.barrel.amount() > 0) output.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.barrel.fluid(), this.barrel.amount()));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        StoredFluid fluid = input.read("Fluid", StoredFluid.CODEC).orElse(null);
        if (fluid == null) this.barrel.setFluid(FluidVariant.blank(), 0);
        else this.barrel.setFluid(fluid.variant(), fluid.amount());
    }
}
