package net.industrialnexus.machines.item;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Canudo ({@code ItemStraw}): bebe 1.000 CL direto de uma poça de fluido do mod ou de um tanque. Cada fluido faz o que
 * faria o efeito dele: essência vira experiência, leite tira os efeitos, carne mata a fome e o resto dá o efeito do
 * fluido.
 */
public class StrawItem extends Item {
    public static final int DRINK_TICKS = 30;
    public static final long SIP = 1_000 * MachineTank.MB;

    public StrawItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return DRINK_TICKS;
    }

    /** Fluido do mod na mira (poça ou tanque), ou null. */
    private static @Nullable IMFluids.Kind targetFluid(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        FluidState fluid = level.getFluidState(pos);
        if (fluid.isSource()) {
            IMFluids.Entry entry = IMFluids.of(fluid.getType());
            if (entry != null) return entry.kind();
        }
        Storage<FluidVariant> tank = FluidStorage.SIDED.find(level, pos, hit.getDirection());
        if (tank == null) return null;
        FluidVariant stored = StorageUtil.findExtractableResource(tank, null);
        if (stored == null) return null;
        IMFluids.Entry entry = IMFluids.of(stored.getFluid());
        return entry == null ? null : entry.kind();
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (targetFluid(level, player) == null) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player) || level.isClientSide()) return stack;
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return stack;
        BlockPos pos = hit.getBlockPos();
        FluidState fluid = level.getFluidState(pos);
        IMFluids.Entry entry = fluid.isSource() ? IMFluids.of(fluid.getType()) : null;
        if (entry != null) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            drink(entry.kind(), player, level);
            return stack;
        }
        Storage<FluidVariant> tank = FluidStorage.SIDED.find(level, pos, hit.getDirection());
        if (tank == null) return stack;
        try (Transaction transaction = Transaction.openOuter()) {
            FluidVariant stored = StorageUtil.findExtractableResource(tank, transaction);
            IMFluids.Entry tankEntry = stored == null ? null : IMFluids.of(stored.getFluid());
            if (tankEntry == null || tank.extract(stored, SIP, transaction) < SIP) return stack;
            transaction.commit();
            drink(tankEntry.kind(), player, level);
        }
        return stack;
    }

    /** O gole faz o que o fluido faz. */
    private static void drink(IMFluids.Kind kind, Player player, Level level) {
        switch (kind) {
            case ESSENCE -> {
                Vec3 at = player.position();
                ExperienceOrb.award((net.minecraft.server.level.ServerLevel) level, at, level.getRandom().nextInt(10) + 8);
            }
            case MILK -> player.removeAllEffects();
            case MEAT -> player.getFoodData().eat(4, 0.6F);
            default -> {
                if (kind.effect != null) player.addEffect(new MobEffectInstance(kind.effect, Math.max(kind.duration, 100), kind.amplifier));
            }
        }
        level.playSound(null, player.blockPosition(), net.minecraft.sounds.SoundEvents.GENERIC_DRINK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
    }

    /** O canudo também tira fluido de tanques pelo lado de cima. */
    public static Direction sideFor(BlockHitResult hit) {
        return hit.getDirection() == null ? Direction.UP : hit.getDirection();
    }
}
