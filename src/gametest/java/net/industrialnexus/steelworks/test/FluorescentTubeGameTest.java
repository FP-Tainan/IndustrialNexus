package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.TeslaCoilBlock;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.entity.FluorescentTubeEntity;
import net.industrialnexus.steelworks.item.ElectricEquipment;
import net.industrialnexus.steelworks.item.FluorescentTubeItem;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8m do Steelworks, segunda parte: a lâmpada fluorescente. Posta, ela fica de pé onde se clicou; a bobina de
 * Tesla a acende (1 Flux por pulso) por 35 tiques; o martelo a gira, a mão vazia agachada a pega, e um golpe a derruba
 * como item. Segurada, o campo da bobina também a acende. A lâmpada posta existe só dentro de um tique da prova: viva,
 * uma bobina da arena do lado a acenderia e tiraria 1 Flux da conta dela.
 */
public class FluorescentTubeGameTest {
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        return player;
    }

    private static ItemStack tube(float r, float g, float b) {
        ItemStack tube = new ItemStack(SWItems.FLUORESCENT_TUBE.get());
        FluorescentTubeItem.setColour(tube, new FluorescentTubeItem.Colour(r, g, b));
        return tube;
    }

    private static FluorescentTubeEntity placed(GameTestHelper helper, ItemStack stack, BlockPos rel) {
        FluorescentTubeEntity tube = new FluorescentTubeEntity(helper.getLevel(), stack, 0.0F);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(rel));
        tube.setPos(at.x, at.y, at.z);
        helper.getLevel().addFreshEntity(tube);
        return tube;
    }

    private static List<ItemEntity> drops(GameTestHelper helper, Vec3 around) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(around, around).inflate(1.5),
                item -> item.getItem().is(SWItems.FLUORESCENT_TUBE.get()));
    }

    /** No topo de um bloco, a lâmpada sai da mão e fica de pé, com a cor dela e virada para onde o jogador olha. */
    @GameTest(maxTicks = 20)
    public void theTubeStandsWhereClicked(GameTestHelper helper) {
        BlockPos floor = helper.absolutePos(new BlockPos(2, 0, 2));
        ServerPlayer player = player(helper);
        player.setYRot(90.0F);
        player.setXRot(0.0F);
        ItemStack held = tube(1.0F, 0.5F, 0.0F);
        held.setCount(2);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Vec3 click = Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0);
        UseOnContext side = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(click, Direction.NORTH, floor, false));
        helper.assertFalse(held.useOn(side).consumesAction(), "na lateral do bloco, nada");
        UseOnContext top = new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(click, Direction.UP, floor, false));
        helper.assertTrue(held.useOn(top).consumesAction(), "no topo, a lâmpada é posta");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "uma lâmpada saiu da mão");
        List<FluorescentTubeEntity> tubes = helper.getLevel().getEntitiesOfClass(FluorescentTubeEntity.class, new AABB(click, click).inflate(2.0));
        helper.assertValueEqual(tubes.size(), 1, "uma lâmpada posta");
        FluorescentTubeEntity tube = tubes.get(0);
        helper.assertTrue(tube.position().distanceTo(click.add(0.0, 1.5, 0.0)) < 1.0E-4, "a lâmpada nasce 1,5 acima do clique: " + tube.position());
        helper.assertTrue(tube.colour().equals(new FluorescentTubeItem.Colour(1.0F, 0.5F, 0.0F)), "a cor da lâmpada: " + tube.colour());
        // olhando para o oeste (90°), o olhar é (-1, 0, 0): atan2(-1, 0) = -90°
        helper.assertTrue(Math.abs(tube.getYRot() + 90.0F) < 1.0E-3F, "virada para o olhar: " + tube.getYRot());
        helper.assertFalse(tube.active(), "posta, ela começa apagada");
        tube.discard();
        helper.succeed();
    }

    /** A bobina acende a lâmpada por 35 tiques e tira 1 Flux; sem energia, ela não reacende e apaga sozinha. */
    @GameTest(maxTicks = 20)
    public void theCoilLightsTheTube(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = SWBlocks.TESLA_COIL.get().defaultBlockState().setValue(TeslaCoilBlock.FACING, Direction.UP);
        level.setBlock(base, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(level, base, state, null, ItemStack.EMPTY);
        TeslaCoilBlockEntity coil = (TeslaCoilBlockEntity) level.getBlockEntity(base);
        coil.setStoredEnergy(Voltages.energy(1));

        FluorescentTubeEntity tube = placed(helper, tube(1.0F, 1.0F, 1.0F), new BlockPos(3, 1, 3));
        tube.onTeslaHit(coil, false);
        helper.assertTrue(tube.active(), "o pulso acende a lâmpada");
        helper.assertValueEqual(coil.storedEnergy(), 0L, "a lâmpada tirou 1 Flux da bobina");
        for (int i = 0; i < 20; i++) tube.tick();
        tube.onTeslaHit(coil, false);
        for (int i = 0; i < 14; i++) tube.tick();
        helper.assertTrue(tube.active(), "aos 34 tiques ainda acesa (sem energia, o segundo pulso não conta)");
        tube.tick();
        helper.assertFalse(tube.active(), "aos 35 tiques apaga");
        tube.discard();
        helper.succeed();
    }

    /**
     * O martelo gira a lâmpada 1° (agachado, 10°); agachado com outra coisa na mão, nada; agachado com a mão vazia, ela
     * cai parada aos pés do jogador, com a cor dela. Um golpe a derruba onde ela está.
     */
    @GameTest(maxTicks = 20)
    public void theHammerTurnsAndTheHandTakes(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        FluorescentTubeEntity tube = placed(helper, tube(0.0F, 0.0F, 1.0F), new BlockPos(3, 1, 3));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.HAMMER.get()));
        helper.assertTrue(tube.interact(player, InteractionHand.MAIN_HAND, tube.position()).consumesAction(), "o martelo gira");
        helper.assertValueEqual(tube.angleHorizontal(), 1.0F, "um grau");
        player.setShiftKeyDown(true);
        tube.interact(player, InteractionHand.MAIN_HAND, tube.position());
        helper.assertValueEqual(tube.angleHorizontal(), 11.0F, "agachado, mais dez");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertTrue(tube.interact(player, InteractionHand.MAIN_HAND, tube.position()).consumesAction(), "agachado com um graveto, nada acontece");
        helper.assertTrue(tube.isAlive(), "a lâmpada continua posta");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        tube.interact(player, InteractionHand.MAIN_HAND, tube.position());
        helper.assertFalse(tube.isAlive(), "a mão vazia pega a lâmpada");
        List<ItemEntity> taken = drops(helper, player.position());
        helper.assertValueEqual(taken.size(), 1, "a lâmpada cai aos pés do jogador");
        helper.assertTrue(taken.get(0).getDeltaMovement().equals(Vec3.ZERO), "parada");
        helper.assertTrue(FluorescentTubeItem.colour(taken.get(0).getItem()).equals(new FluorescentTubeItem.Colour(0.0F, 0.0F, 1.0F)), "com a cor dela");
        taken.get(0).discard();

        FluorescentTubeEntity other = placed(helper, tube(1.0F, 0.0F, 0.0F), new BlockPos(4, 1, 4));
        helper.assertTrue(other.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F), "o golpe acerta");
        helper.assertFalse(other.isAlive(), "o golpe derruba a lâmpada");
        List<ItemEntity> dropped = drops(helper, other.position());
        helper.assertValueEqual(dropped.size(), 1, "a lâmpada cai onde estava");
        helper.assertTrue(FluorescentTubeItem.colour(dropped.get(0).getItem()).equals(new FluorescentTubeItem.Colour(1.0F, 0.0F, 0.0F)), "vermelha");
        helper.succeed();
    }

    /** Segurada, o campo da bobina acende a lâmpada (força 0: o brilho mínimo); ela apaga sozinha em 35 tiques. */
    @GameTest(maxTicks = 20)
    public void theFieldLightsTheHeldTube(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, tube(1.0F, 1.0F, 1.0F));
        ItemStack held = player.getMainHandItem();
        helper.assertFalse(FluorescentTubeItem.isLit(held), "começa apagada");
        ElectricEquipment.field(player, ElectricEquipment.TESLA_FIELD);
        helper.assertTrue(FluorescentTubeItem.isLit(held), "o campo acende a lâmpada na mão");
        for (int i = 0; i < 34; i++) held.getItem().inventoryTick(held, helper.getLevel(), player, EquipmentSlot.MAINHAND);
        helper.assertTrue(FluorescentTubeItem.isLit(held), "aos 34 tiques ainda acesa");
        held.getItem().inventoryTick(held, helper.getLevel(), player, EquipmentSlot.MAINHAND);
        helper.assertFalse(FluorescentTubeItem.isLit(held), "aos 35 tiques apaga");
        helper.succeed();
    }
}
