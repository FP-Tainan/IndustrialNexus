package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.RedstoneConnectorBlock;
import net.industrialnexus.steelworks.block.SirenBlock;
import net.industrialnexus.steelworks.block.entity.RedstoneConnectorBlockEntity;
import net.industrialnexus.steelworks.block.entity.SirenBlockEntity;
import net.industrialnexus.steelworks.network.RedstoneConfigPayload;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.RedstoneWires;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;

/** Fatia 7ar do Steelworks: a sirene de alerta. */
public class SirenGameTest {
    private static final BlockPos CONNECTOR = new BlockPos(1, 2, 1);
    private static final BlockPos SIREN = new BlockPos(4, 2, 1);
    private static final BlockPos SIGNAL = new BlockPos(0, 2, 1);

    private static SirenBlockEntity siren(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel.below(), Blocks.STONE);
        helper.setBlock(rel, SWBlocks.SIREN.get().defaultBlockState().setValue(SirenBlock.FACING, Direction.UP));
        return helper.getBlockEntity(rel, SirenBlockEntity.class);
    }

    /** Um conector de entrada no branco, de pé numa pedra, ligado à sirene pelo rolo de redstone. */
    private static SirenBlockEntity wired(GameTestHelper helper) {
        helper.setBlock(CONNECTOR.below(), Blocks.STONE);
        helper.setBlock(CONNECTOR, SWBlocks.CONNECTOR_REDSTONE.get().defaultBlockState().setValue(RedstoneConnectorBlock.FACING, Direction.DOWN)
                .setValue(RedstoneConnectorBlock.OUTPUT, false).setValue(RedstoneConnectorBlock.CHANNEL, DyeColor.WHITE));
        RedstoneConnectorBlockEntity connector = helper.getBlockEntity(CONNECTOR, RedstoneConnectorBlockEntity.class);
        SirenBlockEntity siren = siren(helper, SIREN);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.REDSTONE).get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, coil);
        for (BlockPos pos : new BlockPos[]{connector.getBlockPos(), siren.getBlockPos()}) {
            player.gameMode.useItemOn(player, helper.getLevel(), coil, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        }
        helper.assertTrue(WireNetwork.get(helper.getLevel()).connected(connector.point(), siren.point()), "o rolo de redstone liga a sirene ao conector");
        return siren;
    }

    /** Com sinal no canal dela, liga; sem sinal, desliga. */
    @GameTest(maxTicks = 60)
    public void wiredSignalTurnsItOn(GameTestHelper helper) {
        SirenBlockEntity siren = wired(helper);
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> helper.assertTrue(!siren.active(), "sem sinal, quieta"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(siren.active(), "com sinal no branco, toca"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.AIR))
                .thenWaitUntil(() -> helper.assertTrue(!siren.active(), "sem sinal, para"))
                .thenSucceed();
    }

    /** Só ouve o canal dela; trocar o canal não refaz a conta até a rede mudar, como no IE. */
    @GameTest(maxTicks = 80)
    public void listensOnlyToItsChannel(GameTestHelper helper) {
        SirenBlockEntity siren = wired(helper);
        siren.configure("redstoneChannel", DyeColor.RED.getId());
        helper.startSequence()
                .thenIdle(3)
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenIdle(10)
                .thenExecute(() -> helper.assertTrue(!siren.active(), "no vermelho não ouve o branco"))
                .thenExecute(() -> siren.configure("redstoneChannel", DyeColor.WHITE.getId()))
                .thenIdle(5)
                .thenExecute(() -> helper.assertTrue(!siren.active(), "trocado o canal, espera a rede mudar"))
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.AIR))
                .thenIdle(3)
                .thenExecute(() -> helper.setBlock(SIGNAL, Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> helper.assertTrue(siren.active(), "a rede mudou: no branco, toca"))
                .thenSucceed();
    }

    /** A tela manda o canal e o som; som fora da lista volta à sirene. */
    @GameTest
    public void screwdriverScreenConfigures(GameTestHelper helper) {
        SirenBlockEntity siren = siren(helper, SIREN);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // o pacote só vale de perto, como no conector
        player.setPos(Vec3.atCenterOf(siren.getBlockPos()).add(1.5, 0.0, 0.0));
        new RedstoneConfigPayload(siren.getBlockPos(), "sound", 2).apply(player);
        helper.assertTrue(siren.sound() == SirenBlockEntity.Sound.BUZZER, "o terceiro som é a cigarra");
        new RedstoneConfigPayload(siren.getBlockPos(), "sound", 9).apply(player);
        helper.assertTrue(siren.sound() == SirenBlockEntity.Sound.SIREN, "fora da lista, a sirene");
        new RedstoneConfigPayload(siren.getBlockPos(), "redstoneChannel", DyeColor.LIME.getId()).apply(player);
        helper.assertTrue(siren.channel() == DyeColor.LIME, "o canal muda");
        helper.succeed();
    }

    /** Tocando, faz como o sino: o aldeão ouve, e o saqueador brilha. */
    @GameTest(maxTicks = 40)
    public void villagersHearItAndRaidersGlow(GameTestHelper helper) {
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        SirenBlockEntity siren = siren(helper, new BlockPos(4, 1, 1));
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, new BlockPos(2, 1, 5));
        Pillager pillager = helper.spawnWithNoFreeWill(EntityTypes.PILLAGER, new BlockPos(6, 1, 5));
        byte[] total = new byte[RedstoneWires.CHANNELS];
        total[DyeColor.WHITE.getId()] = 15;
        siren.onChange(siren.point(), new RedstoneWires.Values(total, Map.of()));
        helper.assertTrue(siren.active(), "com 15 no branco, liga");
        helper.succeedWhen(() -> {
            helper.assertTrue(villager.getBrain().getMemory(MemoryModuleType.HEARD_BELL_TIME).isPresent(), "o aldeão ouviu");
            helper.assertTrue(pillager.hasEffect(MobEffects.GLOWING), "o saqueador brilha");
        });
    }

    /** Só aceita fio de redstone. */
    @GameTest
    public void acceptsOnlyRedstoneWire(GameTestHelper helper) {
        SirenBlockEntity siren = siren(helper, SIREN);
        helper.assertTrue(siren.canConnect(siren.point(), WireType.REDSTONE, 5), "fio de redstone liga");
        helper.assertTrue(!siren.canConnect(siren.point(), WireType.COPPER, 0), "fio de cobre não");
        helper.succeed();
    }
}
