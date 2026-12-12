package net.industrialnexus.nexus.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Debaixo d'água, a furadeira sem o tanque de ar não dá drop ({@code handleUnderwaterDrill} do IE, no evento
 * {@code HarvestCheck}) nem cava ({@code digSpeedEvent}); com o tanque, cava sem a lentidão da água.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * O jogador tem o próprio {@code actuallyHurt}, que não passa pelo dos vivos: o inflamável e o condutivo aumentam o
     * dano dele no mesmo ponto (depois da armadura e da proteção, antes da absorção).
     */
    @ModifyVariable(method = "actuallyHurt", at = @At(value = "STORE", ordinal = 1), argsOnly = true)
    private float industrialnexus$chemicalWeakness(float damage, @Local(argsOnly = true) net.minecraft.world.damagesource.DamageSource source) {
        return damage * net.industrialnexus.steelworks.effect.SWEffects.damageMultiplier((Player) (Object) this, source);
    }
    /** {@code onLivingUpdate} do IE: antes do tique do jogador, a mochila acumuladora presa no peitoral trabalha. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void industrialnexus$attachedPowerpack(org.spongepowered.asm.mixin.injection.callback.CallbackInfo info) {
        net.industrialnexus.steelworks.item.PowerpackItem.tickAttached((Player) (Object) this);
    }

    @Inject(method = "hasCorrectToolForDrops", at = @At("HEAD"), cancellable = true)
    private void industrialnexus$drownedDrill(BlockState state, CallbackInfoReturnable<Boolean> info) {
        if (MiningDrillItem.drownedOut((Player) (Object) this)) info.setReturnValue(false);
    }

    /**
     * {@code digSpeedEvent}: com a cabeça na água a furadeira sem o tanque de ar não cava (o evento cancelado dá -1);
     * com ele, cava cinco vezes mais rápido, o que desfaz a lentidão de debaixo d'água.
     */
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void industrialnexus$drillUnderwaterSpeed(BlockState state, CallbackInfoReturnable<Float> info) {
        Player player = (Player) (Object) this;
        ItemStack current = player.getMainHandItem();
        if (current.getItem() instanceof MiningDrillItem && player.isEyeInFluid(FluidTags.WATER)) {
            info.setReturnValue(UpgradeableTool.upgrades(current).has(ToolUpgrades.WATERPROOF) ? info.getReturnValueF() * 5.0F : -1.0F);
        }
    }
}
