package net.industrialnexus.nexus.mixin;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.industrialnexus.steelworks.item.RobotWolfItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Os modificadores de saque do IE, no lugar onde o NeoForge os aplica: na lista final do rolar de cima, não nas tabelas
 * chamadas por dentro. Hoje só a planta dos autômatos no cofre.
 */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @Inject(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
            at = @At("RETURN"))
    private void industrialnexus$ieLootModifiers(LootContext context, CallbackInfoReturnable<ObjectArrayList<ItemStack>> cir) {
        RobotWolfItem.addVaultBlueprint(cir.getReturnValue(), context);
    }
}
