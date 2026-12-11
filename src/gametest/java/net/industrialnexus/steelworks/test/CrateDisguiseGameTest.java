package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ac do Steelworks: o disfarce de caixote. Só o caixote vazio se veste no peito; agachado e parado com ele, o
 * jogador fica incógnito (três segundos, depois sem fim no nível II); no nível II nenhum bicho o mira nem o enxerga;
 * de pé, o efeito some; e quem clica nele com a mão vazia leva o caixote.
 */
public class CrateDisguiseGameTest {
    /** Um jogador agachado e parado com um caixote vazio no peito. */
    private static ServerPlayer disguised(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(SWItems.CRATE.get()));
        player.setPose(Pose.CROUCHING);
        player.setDeltaMovement(Vec3.ZERO);
        return player;
    }

    /** A batida do que está no peito, como a do jogo ({@code EntityEquipment.tick}); o jogador de mentira não bate sozinho. */
    private static void tickChest(ServerPlayer player) {
        player.getItemBySlot(EquipmentSlot.CHEST).inventoryTick(player.level(), player, EquipmentSlot.CHEST);
    }

    /** O vazio vai ao peito; o cheio não, nem o que sai lacrado do bloco. */
    @GameTest
    public void onlyEmptyCrateIsWorn(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack empty = new ItemStack(SWItems.CRATE.get());
        helper.assertTrue(player.getEquipmentSlotForItem(empty) == EquipmentSlot.CHEST, "o caixote vazio deveria ir ao peito");
        helper.assertTrue(player.getEquipmentSlotForItem(new ItemStack(SWItems.REINFORCED_CRATE.get())) == EquipmentSlot.CHEST,
                "o reforçado vazio também");
        ItemStack full = new ItemStack(SWItems.CRATE.get());
        full.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(java.util.List.of(new ItemStack(Items.DIAMOND, 3))));
        net.industrialnexus.steelworks.item.CrateItem.updateEquippable(full);
        helper.assertTrue(player.getEquipmentSlotForItem(full) != EquipmentSlot.CHEST, "o caixote cheio não deveria ir ao peito");
        full.set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        net.industrialnexus.steelworks.item.CrateItem.updateEquippable(full);
        helper.assertTrue(player.getEquipmentSlotForItem(full) == EquipmentSlot.CHEST, "esvaziado, volta a ir ao peito");

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, SWBlocks.CRATE.get());
        CrateBlockEntity crate = helper.getBlockEntity(pos, CrateBlockEntity.class);
        crate.setItem(4, new ItemStack(Items.EMERALD, 2));
        for (int i = 0; i < CrateBlockEntity.HITS_TO_SEAL; i++) crate.hammer();
        helper.assertTrue(crate.isSealed(), "seis marteladas deveriam lacrar");
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        ItemStack dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1.5)).stream()
                .map(ItemEntity::getItem).filter(s -> s.is(SWItems.CRATE.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertFalse(dropped.isEmpty(), "o caixote lacrado deveria cair como item");
        helper.assertTrue(player.getEquipmentSlotForItem(dropped) != EquipmentSlot.CHEST, "o lacrado com conteúdo não deveria ir ao peito");
        helper.succeed();
    }

    /**
     * Agachado e parado: três segundos de incógnito I (os bichos enxergam a um oitavo); perto do fim, II sem fim, e aí
     * nenhum bicho o mira nem o enxerga. Não é empurrado. De pé, o efeito acaba.
     */
    @GameTest
    public void crouchingStillHides(GameTestHelper helper) {
        ServerPlayer player = disguised(helper);
        Zombie zombie = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
        tickChest(player);
        MobEffectInstance first = player.getEffect(SWEffects.incognito());
        helper.assertTrue(first != null && first.getAmplifier() == 0 && first.getDuration() == 60, "deveria ganhar três segundos de incógnito: " + first);
        double seen = player.getVisibilityPercent(helper.getLevel(), zombie);
        helper.assertTrue(seen > 0.0 && seen <= 0.125, "no nível I os bichos enxergam a um oitavo: " + seen);
        // o jogador de mentira é sempre criativo e o jogo já não deixa mirá-lo (asValidTarget); a regra vai direto
        helper.assertFalse(net.industrialnexus.steelworks.logic.CrateDisguise.hidden(player), "no nível I ainda pode ser mirado");
        helper.assertTrue(player.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0, "incógnito não é empurrado");

        // perto do fim dos três segundos, ainda agachado: nível II sem fim
        player.removeEffect(SWEffects.incognito());
        player.addEffect(new MobEffectInstance(SWEffects.incognito(), 10, 0, false, false, true));
        tickChest(player);
        MobEffectInstance full = player.getEffect(SWEffects.incognito());
        helper.assertTrue(full != null && full.getAmplifier() == 1 && full.isInfiniteDuration(), "deveria passar ao nível II sem fim: " + full);
        helper.assertTrue(player.getVisibilityPercent(helper.getLevel(), zombie) == 0.0, "no nível II nenhum bicho o enxerga");
        helper.assertTrue(net.industrialnexus.steelworks.logic.CrateDisguise.hidden(player), "no nível II nenhum bicho o mira");
        zombie.setTarget(player);
        helper.assertTrue(zombie.getTarget() == null, "no nível II nenhum bicho o mira");
        helper.assertTrue(SWEffects.incognito().value().applyEffectTick(helper.getLevel(), player, 1), "agachado e parado, o efeito segue");

        player.setDeltaMovement(0.1, 0.0, 0.0);
        helper.assertFalse(SWEffects.incognito().value().applyEffectTick(helper.getLevel(), player, 1), "andando, o efeito acaba");
        player.setDeltaMovement(Vec3.ZERO);
        player.setPose(Pose.STANDING);
        helper.assertFalse(SWEffects.incognito().value().applyEffectTick(helper.getLevel(), player, 1), "de pé, o efeito acaba");
        player.setPose(Pose.CROUCHING);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.assertFalse(SWEffects.incognito().value().applyEffectTick(helper.getLevel(), player, 1), "sem o caixote, o efeito acaba");

        // em movimento não começa
        ServerPlayer walking = disguised(helper);
        walking.setDeltaMovement(0.0, 0.0, 0.2);
        tickChest(walking);
        helper.assertTrue(walking.getEffect(SWEffects.incognito()) == null, "andando, o disfarce não começa");
        helper.succeed();
    }

    /** Mão vazia num disfarçado de nível II: o caixote passa para a mão de quem clicou; com algo na mão, nada. */
    @GameTest
    public void emptyHandStealsCrate(GameTestHelper helper) {
        ServerPlayer victim = disguised(helper);
        ServerPlayer thief = helper.makeMockServerPlayerInLevel();
        thief.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        UseEntityCallback use = UseEntityCallback.EVENT.invoker();

        InteractionResult early = use.interact(thief, helper.getLevel(), InteractionHand.MAIN_HAND, victim, null);
        helper.assertTrue(early == InteractionResult.PASS, "sem o disfarce completo, nada acontece: " + early);

        victim.addEffect(new MobEffectInstance(SWEffects.incognito(), MobEffectInstance.INFINITE_DURATION, 1, false, false, true));
        ServerPlayer holding = helper.makeMockServerPlayerInLevel();
        holding.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
        helper.assertTrue(use.interact(holding, helper.getLevel(), InteractionHand.MAIN_HAND, victim, null) == InteractionResult.PASS,
                "com algo na mão, não pega o caixote");

        InteractionResult taken = use.interact(thief, helper.getLevel(), InteractionHand.MAIN_HAND, victim, null);
        helper.assertTrue(taken == InteractionResult.CONSUME, "a mão vazia deveria pegar o caixote: " + taken);
        helper.assertTrue(thief.getMainHandItem().is(SWItems.CRATE.get()), "o caixote deveria ir à mão de quem clicou");
        helper.assertTrue(victim.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "o disfarçado fica sem o caixote");
        helper.assertTrue(use.interact(thief, helper.getLevel(), InteractionHand.MAIN_HAND, victim, null) == InteractionResult.PASS,
                "o segundo clique não faz nada");
        helper.succeed();
    }
}
