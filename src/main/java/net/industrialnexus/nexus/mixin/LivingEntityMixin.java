package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.logic.CrateDisguise;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Incógnito encurta a distância em que os bichos enxergam ({@code CrateItem.adjustVisibility} do IE); inflamável e
 * condutivo aumentam o dano de fogo e de choque; pegajoso encurta o salto ({@code EventHandler} do IE).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /** O dano que chegou, antes do escudo: o {@code getOriginalDamage} do {@code LivingDamageEvent.Pre}. */
    @Unique
    private float industrialnexus$incomingDamage;

    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void industrialnexus$incomingDamage(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> info) {
        this.industrialnexus$incomingDamage = Math.max(damage, 0.0F);
    }

    /**
     * Logo antes do {@code actuallyHurt}, onde o NeoForge solta {@code LivingDamageEvent.Pre}: o golpe aparado com o
     * escudo de placas aciona o clarão e o choque, e o projétil desmanchado não fere; depois, a bobina de Tesla da
     * mochila dá choque em quem bateu. Não chega aqui o golpe que a espera de dano barra, como no IE.
     */
    @ModifyArg(method = "hurtServer", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;actuallyHurt(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;F)V"),
            index = 2)
    private float industrialnexus$platedShield(ServerLevel level, DamageSource source, float damage) {
        if ((Object) this instanceof net.minecraft.world.entity.player.Player player) {
            boolean vaporized = net.industrialnexus.steelworks.item.PlatedShieldItem.onAttacked(player, source, this.industrialnexus$incomingDamage);
            net.industrialnexus.steelworks.item.PowerpackItem.onAttacked(player, source);
            if (vaporized) return 0.0F;
        }
        return damage;
    }
    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void industrialnexus$incognito(ServerLevel level, Entity looking, CallbackInfoReturnable<Double> info) {
        double factor = CrateDisguise.visibility((LivingEntity) (Object) this);
        if (factor != 1.0) info.setReturnValue(info.getReturnValueD() * factor);
    }

    /** Depois da armadura e da proteção, antes da absorção: onde o IE ouve {@code LivingDamageEvent.Pre}. */
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "STORE", ordinal = 1), argsOnly = true)
    private float industrialnexus$chemicalWeakness(float damage, @Local(argsOnly = true) DamageSource source) {
        return damage * SWEffects.damageMultiplier((LivingEntity) (Object) this, source);
    }

    /**
     * O planador gasta como o IE manda ({@code GliderItem.elytraFlightTick}, que no NeoForge toma o lugar do desgaste do
     * élitro): planando com ele no peito, a conta do IE e não a do jogo.
     */
    @Inject(method = "updateFallFlying", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;checkFallDistanceAccumulation()V", shift = At.Shift.AFTER), cancellable = true)
    private void industrialnexus$glider(CallbackInfo info) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide() || !this.canGlide()) return;
        net.minecraft.world.item.ItemStack chest = self.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof net.industrialnexus.steelworks.item.GliderItem)
                || !LivingEntity.canGlideUsing(chest, net.minecraft.world.entity.EquipmentSlot.CHEST)) return;
        net.industrialnexus.steelworks.item.GliderItem.flightTick(chest, self, self.getFallFlyingTicks());
        info.cancel();
    }

    @org.spongepowered.asm.mixin.Shadow
    protected abstract boolean canGlide();

    /** No fim do salto, onde o NeoForge dispara {@code LivingJumpEvent}. */
    @Inject(method = "jumpFromGround", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;needsSync:Z", opcode = Opcodes.PUTFIELD))
    private void industrialnexus$sticky(CallbackInfo info) {
        double penalty = SWEffects.jumpPenalty((LivingEntity) (Object) this);
        if (penalty > 0.0) {
            LivingEntity self = (LivingEntity) (Object) this;
            self.setDeltaMovement(self.getDeltaMovement().subtract(0.0, penalty, 0.0));
        }
    }
}
