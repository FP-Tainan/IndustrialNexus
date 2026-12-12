package net.industrialnexus.nexus.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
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
