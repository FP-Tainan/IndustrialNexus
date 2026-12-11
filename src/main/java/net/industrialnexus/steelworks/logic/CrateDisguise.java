package net.industrialnexus.steelworks.logic;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.item.CrateItem;
import net.industrialnexus.steelworks.network.IncognitoSyncPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * O disfarce de caixote do IE ({@code CrateItem}, {@code IEPotions.INCOGNITO} e o roubo do {@code EventHandler}).
 * Agachado e parado com um caixote vazio no peito, o jogador ganha incógnito por três segundos; se continuar assim até
 * faltar menos de um segundo, o efeito passa ao nível II sem fim, e os outros o veem como um caixote no chão. No nível I
 * os bichos o enxergam a um oitavo da distância; no II não o enxergam nem o miram. Quem o encontra e clica nele com a
 * mão vazia leva o caixote: os dois veem um «!» vermelho e ouvem o alerta.
 */
public final class CrateDisguise {
    /** {@code IESounds.alert}. */
    public static final SoundEvent ALERT = SoundEvent.createVariableRangeEvent(Steelworks.id("alert"));

    private CrateDisguise() {}

    public static void register() {
        UseEntityCallback.EVENT.register(CrateDisguise::steal);
    }

    /** {@code CrateItem.inventoryTick}: a cada batida com o caixote no peito, agachado. */
    public static void tickWorn(ServerPlayer player) {
        if (!player.isCrouching()) return;
        MobEffectInstance effect = player.getEffect(SWEffects.incognito());
        if (effect != null && effect.getAmplifier() < 1 && effect.getDuration() < 20) {
            player.addEffect(new MobEffectInstance(SWEffects.incognito(), MobEffectInstance.INFINITE_DURATION, 1, false, false, true));
            sync(player.level().getServer(), player, true);
        } else if (effect == null && player.getDeltaMovement().x == 0.0 && player.getDeltaMovement().z == 0.0) {
            player.addEffect(new MobEffectInstance(SWEffects.incognito(), 60, 0, false, false, true));
        }
    }

    /** O efeito segue só enquanto o jogador está agachado, parado e com o caixote no peito. */
    public static boolean keepsDisguise(LivingEntity entity) {
        return entity.isCrouching() && entity.getDeltaMovement().x == 0.0 && entity.getDeltaMovement().z == 0.0
                && entity.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof CrateItem;
    }

    public static void sync(@Nullable MinecraftServer server, Entity entity, boolean incognito) {
        if (server == null) return;
        IncognitoSyncPayload payload = new IncognitoSyncPayload(entity.getId(), incognito);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (ServerPlayNetworking.canSend(player, IncognitoSyncPayload.TYPE)) ServerPlayNetworking.send(player, payload);
        }
    }

    /** {@code LivingVisibilityEvent}: a fração da distância em que os bichos o enxergam. */
    public static double visibility(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(SWEffects.incognito());
        if (effect == null) return 1.0;
        return effect.getAmplifier() > 0 ? 0.0 : 0.125;
    }

    /** {@code LivingChangeTargetEvent}: ninguém mira um jogador com o disfarce completo. */
    public static boolean hidden(@Nullable LivingEntity target) {
        if (!(target instanceof Player player)) return false;
        MobEffectInstance effect = player.getEffect(SWEffects.incognito());
        return effect != null && effect.getAmplifier() > 0;
    }

    /** Clique com a mão principal vazia num jogador de disfarce completo: o caixote passa para a mão de quem clicou. */
    private static InteractionResult steal(Player user, net.minecraft.world.level.Level level, InteractionHand hand, Entity target,
            @Nullable net.minecraft.world.phys.EntityHitResult hit) {
        if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !user.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        if (!(target instanceof ServerPlayer victim) || !hidden(victim)) return InteractionResult.PASS;
        ItemStack crate = victim.getItemBySlot(EquipmentSlot.CHEST);
        user.setItemSlot(EquipmentSlot.MAINHAND, crate);
        victim.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        Component alert = Component.literal("!").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        victim.sendOverlayMessage(alert);
        user.sendOverlayMessage(alert);
        level.playSound(null, user.getX(), user.getY(), user.getZ(), ALERT, SoundSource.RECORDS, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
    }
}
