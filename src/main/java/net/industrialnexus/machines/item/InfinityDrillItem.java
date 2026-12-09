package net.industrialnexus.machines.item;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * Broca infinita ({@code ItemInfinityDrill}): quebra uma área quadrada de uma vez, gastando 3 CL de biocombustível
 * (ou 10.000 FE) por bloco. O nível vem da energia guardada e vai de 1×1 (sem energia) até 13×13; agachado, clique
 * para escolher um nível menor. Guarda até 1.000.000 CL de biocombustível.
 */
public class InfinityDrillItem extends Item {
    public static final long FUEL_CAPACITY = 1_000_000 * MachineTank.MB;
    public static final long FUEL_PER_BLOCK = 3 * MachineTank.MB;
    public static final long ENERGY_PER_BLOCK = Voltages.energy(10_000);
    public static final float SPEED = 10.0F;

    /** Nível, energia necessária (em FE) e raio da área. */
    public enum Tier {
        POOR(0, 0, ChatFormatting.GRAY),
        COMMON(4_000_000L, 1, ChatFormatting.WHITE),
        UNCOMMON(16_000_000L, 2, ChatFormatting.GREEN),
        RARE(80_000_000L, 3, ChatFormatting.BLUE),
        EPIC(480_000_000L, 4, ChatFormatting.DARK_PURPLE),
        LEGENDARY(3_360_000_000L, 5, ChatFormatting.GOLD),
        ARTIFACT(20_000_000_000L, 6, ChatFormatting.YELLOW);

        public final long energy;
        public final int radius;
        public final ChatFormatting color;

        Tier(long powerFe, int radius, ChatFormatting color) {
            this.energy = Voltages.energy(powerFe);
            this.radius = radius;
            this.color = color;
        }

        public int side() {
            return this.radius * 2 + 1;
        }
    }

    public InfinityDrillItem(Properties properties) {
        super(properties);
    }

    public static long energy(ItemStack stack) {
        return stack.getOrDefault(IMComponents.STORED_ENERGY.get(), 0L);
    }

    public static void setEnergy(ItemStack stack, long energy) {
        stack.set(IMComponents.STORED_ENERGY.get(), Math.max(0, energy));
    }

    public static boolean isBiofuel(FluidVariant variant) {
        return variant.isOf(IMFluids.fluid(IMFluids.Kind.BIOFUEL));
    }

    /** Maior nível que a energia guardada alcança. */
    public static Tier maxTier(ItemStack stack) {
        Tier best = Tier.POOR;
        for (Tier tier : Tier.values()) {
            if (energy(stack) >= tier.energy) best = tier;
        }
        return best;
    }

    /** Nível escolhido, sem passar do que a energia permite. */
    public static Tier tier(ItemStack stack) {
        int index = stack.getOrDefault(IMComponents.DRILL_TIER.get(), Tier.ARTIFACT.ordinal());
        Tier selected = Tier.values()[Math.clamp(index, 0, Tier.values().length - 1)];
        Tier max = maxTier(stack);
        return selected.ordinal() > max.ordinal() ? max : selected;
    }

    private static boolean hasFuel(ItemStack stack) {
        return ItemFluidStorage.amount(stack) >= FUEL_PER_BLOCK || energy(stack) >= ENERGY_PER_BLOCK;
    }

    /** Gasta o combustível de um bloco: primeiro o biocombustível, depois a energia. */
    private static boolean useFuel(ItemStack stack) {
        long fuel = ItemFluidStorage.amount(stack);
        if (fuel >= FUEL_PER_BLOCK) {
            ItemFluidStorage.set(stack, ItemFluidStorage.fluid(stack), fuel - FUEL_PER_BLOCK);
            return true;
        }
        if (energy(stack) >= ENERGY_PER_BLOCK) {
            setEnergy(stack, energy(stack) - ENERGY_PER_BLOCK);
            return true;
        }
        return false;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return hasFuel(stack) ? SPEED : 0.0F;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return hasFuel(stack);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return true;
        int radius = tier(stack).radius;
        if (radius <= 0) return true;
        Direction facing = player.getDirection();
        boolean vertical = player.getXRot() < -45 || player.getXRot() > 45;
        // a área acompanha a face olhada: em pé no chão quebra em cruz na horizontal
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                BlockPos target = vertical
                        ? pos.offset(a, 0, b)
                        : facing.getAxis() == Direction.Axis.X ? pos.offset(0, b, a) : pos.offset(a, b, 0);
                if (target.equals(pos)) continue;
                BlockState targetState = serverLevel.getBlockState(target);
                if (targetState.isAir() || targetState.getDestroySpeed(serverLevel, target) < 0 || serverLevel.getBlockEntity(target) != null) continue;
                if (!useFuel(stack)) return true;
                serverLevel.destroyBlock(target, true, player);
            }
        }
        return true;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Tier max = maxTier(stack);
            int next = (tier(stack).ordinal() + 1) % (max.ordinal() + 1);
            stack.set(IMComponents.DRILL_TIER.get(), next);
            player.sendSystemMessage(Component.translatable("tooltip.industrialnexus.infinity_drill.area", area(Tier.values()[next])));
            level.playSound(null, player.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    private static String area(Tier tier) {
        return tier.side() + "x" + tier.side();
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return energy(stack) > 0 || ItemFluidStorage.amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Tier max = maxTier(stack);
        Tier next = max.ordinal() + 1 < Tier.values().length ? Tier.values()[max.ordinal() + 1] : max;
        if (next.energy <= 0) return 13;
        return Math.round(13.0F * Math.min(1.0F, (float) energy(stack) / next.energy));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x00D1FF;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        Tier tier = tier(stack);
        tooltip.accept(Component.translatable("tooltip.industrialnexus.infinity_drill.area", area(tier)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.infinity_drill.tier", Component.literal(tier.name().toLowerCase(Locale.ROOT)).withStyle(tier.color)));
        tooltip.accept(Component.translatable("tooltip.industrialnexus.infinity_drill.fuel",
                String.format(Locale.ROOT, "%,d", ItemFluidStorage.amount(stack) / MachineTank.MB),
                String.format(Locale.ROOT, "%,d", FUEL_CAPACITY / MachineTank.MB)).withStyle(ChatFormatting.GRAY));
    }
}
