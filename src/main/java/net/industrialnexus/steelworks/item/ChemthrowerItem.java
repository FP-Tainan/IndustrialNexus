package net.industrialnexus.steelworks.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalFluidTags;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.machines.machine.storage.BlackHoleContents.StoredFluid;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects;
import net.industrialnexus.steelworks.item.tool.ScrollwheelTool;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * O lança-químicos ({@code ChemthrowerItem} do IE): segurando o uso, espirra o fluido do tanque, oito gotas por tique,
 * gastando 10 CL por tique. Agachado, o uso liga e desliga a chama piloto, que acende os fluidos inflamáveis. O tanque
 * leva 2.000 CL (mais 2.000 com o tanque grande); o bocal focado junta o jato e leva mais longe; o multitanque guarda
 * três fluidos e a rodinha (ou a tecla de troca) passa de um a outro. Gás sai mais aberto e mais curto.
 */
public class ChemthrowerItem extends Item implements UpgradeableTool, ScrollwheelTool {
    public static final String TYPE = "CHEMTHROWER";
    /** {@code CAPACITY}: 2.000 CL por tanque, sem melhorias. */
    public static final int CAPACITY = 2000;
    /** {@code chemthrower_consumption}: CL por tique de jato. */
    public static final int CONSUMPTION = 10;
    public static final int USE_DURATION = 72_000;
    /** Quantas gotas saem por tique. */
    public static final int SPLIT = 8;

    public static final SoundEvent SPRAY = SoundEvent.createVariableRangeEvent(Steelworks.id("spray"));
    public static final SoundEvent SPRAY_FIRE = SoundEvent.createVariableRangeEvent(Steelworks.id("spray_fire"));

    /** {@code ChemthrowerData}: a chama piloto e os tanques 2 e 3 (o 1 é o tanque do item, que os canos enchem). */
    public record Data(boolean ignite, StoredFluid fluid1, StoredFluid fluid2) {
        public static final StoredFluid EMPTY = new StoredFluid(FluidVariant.blank(), 0);
        public static final Data DEFAULT = new Data(false, EMPTY, EMPTY);
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("ignite", false).forGetter(Data::ignite),
                StoredFluid.CODEC.optionalFieldOf("fluid1", EMPTY).forGetter(Data::fluid1),
                StoredFluid.CODEC.optionalFieldOf("fluid2", EMPTY).forGetter(Data::fluid2)
        ).apply(instance, Data::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Data> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Data::ignite, StoredFluid.STREAM_CODEC, Data::fluid1, StoredFluid.STREAM_CODEC, Data::fluid2, Data::new);
    }

    public ChemthrowerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    // ── prancheta ────────────────────────────────────────────────────────────────────────────

    @Override
    public String upgradeType() {
        return TYPE;
    }

    @Override
    public int toolSlots() {
        return 4;
    }

    @Override
    public List<Spec> workbenchSlots(ItemStack tool) {
        return List.of(new Spec(80, 32, stack -> true, TYPE), new Spec(100, 32, stack -> true, TYPE));
    }

    /** Sem o tanque grande, o que sobra em cada tanque se perde. */
    @Override
    public void finishUpgradeRecalculation(ItemStack tool, RegistryAccess registries) {
        long capacity = (long) capacity(tool) * MiningDrillItem.MB;
        for (int i = 0; i < 3; i++) {
            StoredFluid fluid = tank(tool, i);
            if (fluid.amount() > capacity) setTank(tool, i, new StoredFluid(fluid.variant(), capacity));
        }
    }

    // ── tanques ──────────────────────────────────────────────────────────────────────────────

    /** {@code getCapacity}: 2.000 CL mais o tanque grande. */
    public static int capacity(ItemStack chemthrower) {
        return CAPACITY + UpgradeableTool.upgrades(chemthrower).getInt(ToolUpgrades.CAPACITY);
    }

    private static Data data(ItemStack chemthrower) {
        return chemthrower.getOrDefault(SWComponents.CHEMTHROWER_DATA.get(), Data.DEFAULT);
    }

    /** O tanque {@code index} (0 é o que sai), em gotas do Fabric. */
    public static StoredFluid tank(ItemStack chemthrower, int index) {
        return switch (index) {
            case 0 -> new StoredFluid(ItemFluidStorage.fluid(chemthrower), ItemFluidStorage.amount(chemthrower));
            case 1 -> data(chemthrower).fluid1();
            case 2 -> data(chemthrower).fluid2();
            default -> throw new IllegalStateException("tanque " + index);
        };
    }

    public static void setTank(ItemStack chemthrower, int index, StoredFluid fluid) {
        if (fluid.variant().isBlank() || fluid.amount() <= 0) fluid = Data.EMPTY;
        if (index == 0) {
            ItemFluidStorage.set(chemthrower, fluid.variant(), fluid.amount());
            return;
        }
        Data old = data(chemthrower);
        chemthrower.set(SWComponents.CHEMTHROWER_DATA.get(),
                new Data(old.ignite(), index == 1 ? fluid : old.fluid1(), index == 2 ? fluid : old.fluid2()));
    }

    public static boolean isIgniteEnabled(ItemStack chemthrower) {
        return data(chemthrower).ignite();
    }

    public static void setIgniteEnabled(ItemStack chemthrower, boolean enabled) {
        Data old = data(chemthrower);
        chemthrower.set(SWComponents.CHEMTHROWER_DATA.get(), new Data(enabled, old.fluid1(), old.fluid2()));
    }

    /** {@code fluidItemInfoFlavor} de cada tanque, todos em cinza (a raridade comum dos fluidos). */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        int capacity = capacity(stack);
        int tanks = UpgradeableTool.upgrades(stack).has(ToolUpgrades.MULTITANK) ? 3 : 1;
        for (int i = 0; i < tanks; i++) {
            StoredFluid fluid = tank(stack, i);
            tooltip.accept(MiningDrillItem.fluidInfo(fluid.variant(), fluid.amount(), capacity));
        }
    }

    /** A rodinha gira os três tanques, se houver o multitanque. */
    @Override
    public void onScrollwheel(ItemStack stack, Player player, boolean forward) {
        if (!UpgradeableTool.upgrades(stack).has(ToolUpgrades.MULTITANK)) return;
        List<StoredFluid> fluids = new ArrayList<>(3);
        for (int i = 0; i < 3; i++) fluids.add(tank(stack, i));
        Collections.rotate(fluids, forward ? 1 : -1);
        for (int i = 0; i < 3; i++) setTank(stack, i, fluids.get(i));
    }

    // ── jato ─────────────────────────────────────────────────────────────────────────────────

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return USE_DURATION;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide()) setIgniteEnabled(stack, !isIgniteEnabled(stack));
        } else {
            player.startUsingItem(hand);
        }
        return InteractionResult.SUCCESS;
    }

    /** Enquanto houver fluido para o tempo de uso, oito gotas por tique, com o barulho a cada quatro. */
    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int ticksRemaining) {
        StoredFluid fluid = tank(stack, 0);
        if (fluid.variant().isBlank() || fluid.amount() <= 0) {
            user.releaseUsingItem();
            return;
        }
        int duration = getUseDuration(stack, user) - ticksRemaining;
        if ((long) CONSUMPTION * duration * MiningDrillItem.MB > fluid.amount()) {
            user.releaseUsingItem();
            return;
        }
        Vec3 look = user.getLookAngle();
        boolean gas = ChemthrowerEffects.is(fluid.variant().getFluid(), ConventionalFluidTags.GASEOUS);
        float scatter = gas ? 0.25F : 0.15F;
        float range = gas ? 0.5F : 1.0F;
        if (UpgradeableTool.upgrades(stack).has(ToolUpgrades.FOCUS)) {
            range += 0.25F;
            scatter = 0.025F;
        }
        boolean ignite = ChemthrowerEffects.isFlammable(fluid.variant().getFluid()) && isIgniteEnabled(stack);
        for (int i = 0; i < SPLIT; i++) {
            Vec3 dir = look.add(user.getRandom().nextGaussian() * scatter, user.getRandom().nextGaussian() * scatter,
                    user.getRandom().nextGaussian() * scatter);
            if (!level.isClientSide()) {
                ChemthrowerShot shot = new ChemthrowerShot(level, user, dir.x * 0.25, dir.y * 0.25, dir.z * 0.25, fluid.variant());
                shot.setDeltaMovement(user.getDeltaMovement().add(dir.scale(range)));
                if (ignite) shot.igniteForSeconds(10.0F);
                level.addFreshEntity(shot);
            }
            // o coice no ar: no IE também mexe no cliente, que é quem manda no movimento do jogador
            if (!user.onGround()) user.setDeltaMovement(user.getDeltaMovement().subtract(dir.scale(0.0025 * range)));
        }
        if (ticksRemaining % 4 == 0 && !level.isClientSide()) {
            level.playSound(null, user.getX(), user.getY(), user.getZ(), ignite ? SPRAY_FIRE : SPRAY, SoundSource.PLAYERS,
                    0.5F, ignite ? 1.5F : 0.75F);
        }
    }

    /** Ao soltar, o tanque perde o que saiu: 10 CL por tique de uso. */
    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int ticksRemaining) {
        StoredFluid fluid = tank(stack, 0);
        if (fluid.variant().isBlank()) return false;
        int duration = getUseDuration(stack, user) - ticksRemaining;
        long used = (long) CONSUMPTION * duration * MiningDrillItem.MB;
        setTank(stack, 0, new StoredFluid(fluid.variant(), Math.max(0, fluid.amount() - used)));
        return false;
    }
}
