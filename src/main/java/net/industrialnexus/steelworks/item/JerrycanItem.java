package net.industrialnexus.steelworks.item;

import java.util.function.Consumer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

/**
 * Galão ({@code JerrycanItem}): leva 10.000 mB de qualquer fluido. Canos, tanques e máquinas o enchem e esvaziam como a
 * qualquer recipiente; usado num bloco que não guarda fluido, despeja um balde no chão. Na bancada vale como balde nas
 * receitas que pedem fluido, e volta com 1.000 mB a menos.
 */
public class JerrycanItem extends Item {
    public static final int CAPACITY = 10_000;

    public JerrycanItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static void registerStorage(Item item) {
        FluidStorage.ITEM.registerForItems((stack, context) -> new ItemFluidStorage(context, CAPACITY * MiningDrillItem.MB, variant -> true), item);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        FluidVariant fluid = ItemFluidStorage.fluid(stack);
        long amount = ItemFluidStorage.amount(stack);
        if (!fluid.isBlank() && amount > 0) tooltip.accept(MiningDrillItem.fluidInfo(fluid, amount, CAPACITY));
    }

    /** {@code useOn}: num bloco sem fluido próprio, o fluido corrente vai para o bloco da face clicada. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        ItemStack stack = context.getItemInHand();
        if (FluidStorage.SIDED.find(level, pos, null) != null) return InteractionResult.PASS;
        FluidVariant fluid = ItemFluidStorage.fluid(stack);
        long amount = ItemFluidStorage.amount(stack);
        if (!fluid.isBlank() && placeFluidBlock(level, pos.relative(context.getClickedFace()), fluid.getFluid(), amount)) {
            ItemFluidStorage.set(stack, fluid, amount - 1000 * MiningDrillItem.MB);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /**
     * {@code Utils.placeFluidBlock}: só fluido corrente e com ao menos um balde. Onde a água evapora, ela some com fumaça
     * (e o galão perde o balde, como no IE); num bloco que aceita água, ela entra nele; o resto quebra o que for frágil.
     */
    public static boolean placeFluidBlock(Level level, BlockPos pos, Fluid fluid, long amount) {
        if (!(fluid instanceof FlowingFluid flowing) || amount < 1000 * MiningDrillItem.MB) return false;
        BlockState state = level.getBlockState(pos);
        boolean notSolid = !state.isSolid();
        boolean replaceable = state.canBeReplaced();
        boolean container = state.getBlock() instanceof LiquidBlockContainer liquid && liquid.canPlaceLiquid(null, level, pos, state, fluid.defaultFluidState());
        if (!level.isEmptyBlock(pos) && !notSolid && !replaceable && !container) return false;
        if (level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos) && fluid.defaultFluidState().is(FluidTags.WATER)) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                    2.6F + (level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.8F);
            for (int i = 0; i < 8; i++) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + Math.random(), pos.getY() + Math.random(), pos.getZ() + Math.random(),
                        0.0, 0.0, 0.0);
            }
        } else if (state.getBlock() instanceof LiquidBlockContainer liquid && fluid == Fluids.WATER) {
            liquid.placeLiquid(level, pos, state, flowing.getSource());
        } else {
            if (!level.isClientSide() && (notSolid || replaceable) && !state.liquid()) level.destroyBlock(pos, true);
            level.setBlock(pos, fluid.defaultFluidState().createLegacyBlock(), Block.UPDATE_ALL_IMMEDIATE);
        }
        return true;
    }

    /**
     * {@code getCraftingRemainingItem}: na bancada o galão volta com um balde a menos (as receitas de fluido do IE pedem
     * sempre 1.000 mB); vazio, some como qualquer ingrediente.
     */
    @Override
    public ItemStackTemplate getCraftingRemainder(ItemStack stack) {
        FluidVariant fluid = ItemFluidStorage.fluid(stack);
        long amount = ItemFluidStorage.amount(stack);
        if (fluid.isBlank() || amount <= 0) return null;
        ItemStack remainder = stack.copyWithCount(1);
        ItemFluidStorage.set(remainder, fluid, Math.max(0, amount - 1000 * MiningDrillItem.MB));
        return ItemStackTemplate.fromNonEmptyStack(remainder);
    }
}
