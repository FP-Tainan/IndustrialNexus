package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.FloodlightBlock;
import net.industrialnexus.steelworks.block.entity.FakeLightBlockEntity;
import net.industrialnexus.steelworks.block.entity.FloodlightBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireType;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fatia 7at: o holofote do IE. Nas provas o facho aponta para cima (inclinação de 90°): a tampa de barreira da arena
 * segura os raios e as luzes falsas ficam dentro dela.
 */
public class FloodlightGameTest {
    private static FloodlightBlockEntity floodlight(GameTestHelper helper, BlockPos rel, boolean upward) {
        helper.setBlock(rel, SWBlocks.FLOODLIGHT.get().defaultBlockState().setValue(FloodlightBlock.FACING, Direction.UP));
        FloodlightBlockEntity floodlight = helper.getBlockEntity(rel, FloodlightBlockEntity.class);
        floodlight.placed(Direction.UP, 180.0F, 0.0F);
        if (upward) for (int i = 0; i < 8; i++) floodlight.turnX(false);
        return floodlight;
    }

    private static boolean lit(FloodlightBlockEntity floodlight) {
        return floodlight.getBlockState().getValue(FloodlightBlock.ACTIVE);
    }

    private static void use(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face) {
        player.setPos(Vec3.atCenterOf(abs).add(1.5, 0.0, 0.0));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), face, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Só acende com redstone e dez tiques de energia; aceso, gasta 5 Flux por tique; apagado, espera 20 tiques. */
    @GameTest(maxTicks = 80)
    public void needsRedstoneAndTenTicksOfPower(GameTestHelper helper) {
        FloodlightBlockEntity floodlight = floodlight(helper, new BlockPos(3, 1, 3), true);
        floodlight.setStoredEnergy(FloodlightBlockEntity.DRAW * 10);
        helper.runAfterDelay(2, () -> {
            helper.assertFalse(lit(floodlight), "sem redstone, não deveria acender");
            floodlight.setStoredEnergy(FloodlightBlockEntity.DRAW * 9);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(4, () -> {
            helper.assertFalse(lit(floodlight), "com nove tiques de energia, não deveria acender");
            floodlight.setStoredEnergy(FloodlightBlockEntity.DRAW * 10);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(lit(floodlight), "com redstone e dez tiques de energia, deveria acender");
            helper.assertTrue(floodlight.storedEnergy() < FloodlightBlockEntity.DRAW * 10, "aceso, deveria gastar");
            helper.assertTrue(floodlight.storedEnergy() % FloodlightBlockEntity.DRAW == 0, "deveria gastar 5 Flux por vez");
            helper.assertTrue(helper.getLevel().getLightEmission(floodlight.getBlockPos()) == 15, "aceso, deveria dar luz 15");
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.AIR);
        });
        helper.runAfterDelay(8, () -> {
            helper.assertFalse(lit(floodlight), "sem redstone, deveria apagar");
            floodlight.setStoredEnergy(FloodlightBlockEntity.CAPACITY);
            helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(14, () -> helper.assertFalse(lit(floodlight), "recém-apagado, deveria esperar 20 tiques"));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lit(floodlight), "passados os 20 tiques, deveria acender de novo");
            helper.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
            helper.succeed();
        });
    }

    /** Aceso, põe luzes falsas pelo facho, aos poucos; apagado, tira; quebrado, as que sobram somem juntas. */
    @GameTest(maxTicks = 400)
    public void beamPlacesFakeLightsAndTakesThemBack(GameTestHelper helper) {
        FloodlightBlockEntity floodlight = floodlight(helper, new BlockPos(3, 1, 3), true);
        BlockPos pos = floodlight.getBlockPos();
        helper.onEachTick(() -> {
            if (!floodlight.isRemoved()) floodlight.setStoredEnergy(FloodlightBlockEntity.CAPACITY);
        });
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
        int[] phase = {0};
        List<BlockPos>[] seen = new List[]{List.of()};
        helper.succeedWhen(() -> {
            if (phase[0] == 0) {
                helper.assertTrue(lit(floodlight), "deveria acender");
                List<BlockPos> lights = floodlight.fakeLights().stream()
                        .filter(light -> helper.getLevel().getBlockState(light).is(SWBlocks.FAKE_LIGHT.get())).toList();
                helper.assertTrue(lights.size() >= 10, "o facho ainda está pondo as luzes: " + lights.size());
                for (BlockPos light : lights) {
                    helper.assertTrue(light.getY() > pos.getY(), "o facho para cima não deveria pôr luz abaixo: " + light);
                    helper.assertTrue(helper.getLevel().getBlockEntity(light) instanceof FakeLightBlockEntity entity && pos.equals(entity.floodlight()),
                            "a luz falsa deveria lembrar o holofote");
                }
                seen[0] = lights;
                phase[0] = 1;
                helper.setBlock(new BlockPos(2, 1, 3), Blocks.AIR);
                helper.fail("apagando");
            }
            if (phase[0] == 1) {
                helper.assertFalse(lit(floodlight), "sem redstone, deveria apagar");
                long left = seen[0].stream().filter(light -> helper.getLevel().getBlockState(light).is(SWBlocks.FAKE_LIGHT.get())).count();
                helper.assertTrue(left == 0, "apagado, as luzes ainda estão saindo: " + left);
                // aceso de novo e quebrado: as luzes vão junto
                helper.setBlock(new BlockPos(2, 1, 3), Blocks.REDSTONE_BLOCK);
                phase[0] = 2;
                helper.fail("acendendo de novo");
            }
            if (phase[0] == 2) {
                List<BlockPos> lights = floodlight.fakeLights().stream()
                        .filter(light -> helper.getLevel().getBlockState(light).is(SWBlocks.FAKE_LIGHT.get())).toList();
                helper.assertTrue(lights.size() >= 10, "o facho ainda está voltando: " + lights.size());
                seen[0] = lights;
                helper.getLevel().destroyBlock(pos, false);
                long left = lights.stream().filter(light -> helper.getLevel().getBlockState(light).is(SWBlocks.FAKE_LIGHT.get())).count();
                helper.assertTrue(left == 0, "quebrado, as luzes deveriam sumir na hora: " + left);
                phase[0] = 3;
            }
        });
    }

    /**
     * O martelo na face do eixo do pé gira a cabeça; nas outras, inclina, de -11,25° a 191,25°; agachado, para o outro
     * lado. Aceso, só um giro a cada 20 tiques. A chave de fenda inverte a redstone.
     */
    @GameTest(maxTicks = 40)
    public void hammerTurnsHeadAndScrewdriverInverts(GameTestHelper helper) {
        FloodlightBlockEntity floodlight = floodlight(helper, new BlockPos(3, 1, 3), false);
        BlockPos pos = floodlight.getBlockPos();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        use(helper, player, hammer, pos, Direction.UP);
        helper.assertTrue(floodlight.rotY() == 11.25F, "na face de cima, deveria girar: " + floodlight.rotY());
        player.setShiftKeyDown(true);
        use(helper, player, hammer, pos, Direction.UP);
        use(helper, player, hammer, pos, Direction.UP);
        helper.assertTrue(floodlight.rotY() == -11.25F, "agachado, deveria girar para o outro lado: " + floodlight.rotY());
        player.setShiftKeyDown(false);
        use(helper, player, hammer, pos, Direction.NORTH);
        helper.assertTrue(floodlight.rotX() == 11.25F, "no lado, deveria inclinar: " + floodlight.rotX());
        for (int i = 0; i < 20; i++) floodlight.turnX(false);
        helper.assertTrue(floodlight.rotX() == 191.25F, "a inclinação para em 191,25°: " + floodlight.rotX());
        for (int i = 0; i < 30; i++) floodlight.turnX(true);
        helper.assertTrue(floodlight.rotX() == -11.25F, "e volta até -11,25°: " + floodlight.rotX());
        for (int i = 0; i < 9; i++) floodlight.turnX(false);
        helper.assertTrue(floodlight.rotX() == 90.0F, "para cima: " + floodlight.rotX());
        use(helper, player, new ItemStack(SWItems.SCREWDRIVER.get()), pos, Direction.NORTH);
        helper.assertTrue(floodlight.redstoneInverted(), "a chave de fenda deveria inverter a redstone");
        floodlight.setStoredEnergy(FloodlightBlockEntity.CAPACITY);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(lit(floodlight), "invertido, deveria acender sem redstone");
            floodlight.turnY(false);
            float once = floodlight.rotY();
            floodlight.turnY(false);
            helper.assertTrue(floodlight.rotY() == once, "aceso, o segundo giro deveria esperar");
            helper.getLevel().destroyBlock(pos, false);
            helper.succeed();
        });
    }

    /** Preso na face clicada, o facho sai para onde o jogador olhava; os 13 raios partem dessa direção; só fio BT. */
    @GameTest
    public void aimsWherePlacedAndTakesLowVoltage(GameTestHelper helper) {
        FloodlightBlockEntity floodlight = floodlight(helper, new BlockPos(3, 1, 3), false);
        helper.assertTrue(floodlight.facing() == Direction.NORTH, "olhando ao norte, deveria apontar ao norte");
        Vec3 center = floodlight.rays()[0];
        helper.assertTrue(center.distanceTo(new Vec3(0.0, 0.0, -1.0)) < 1e-6, "o raio do meio deveria ir ao norte: " + center);
        for (Vec3 ray : floodlight.rays()) helper.assertTrue(ray.z < 0.0, "todos os raios deveriam ir para o norte: " + ray);
        floodlight.placed(Direction.UP, 0.0F, 0.0F);
        helper.assertTrue(floodlight.facing() == Direction.SOUTH, "olhando ao sul, deveria apontar ao sul");
        floodlight.placed(Direction.NORTH, 0.0F, 30.0F);
        helper.assertTrue(floodlight.facing() == Direction.DOWN, "olhando para a parede e para baixo, deveria apontar para baixo");
        floodlight.placed(Direction.NORTH, 0.0F, -30.0F);
        helper.assertTrue(floodlight.facing() == Direction.UP, "olhando para a parede e para cima, deveria apontar para cima");
        ConnectionPoint point = floodlight.point();
        Vec3 offset = floodlight.connectionOffset(point, new ConnectionPoint(floodlight.getBlockPos().east(5), 0), WireType.COPPER);
        helper.assertTrue(offset.equals(new Vec3(0.9375, 0.0625, 0.5)), "o fio do leste deveria prender na beirada leste do pé: " + offset);
        helper.assertTrue(floodlight.canConnect(point, WireType.COPPER, 2), "fio de cobre deveria prender");
        for (WireType other : List.of(WireType.ELECTRUM, WireType.STEEL, WireType.REDSTONE)) {
            helper.assertFalse(floodlight.canConnect(point, other, 0), "não deveria aceitar " + other);
        }
        helper.succeed();
    }

    /** A luz falsa é ar que brilha: some sob um bloco posto, não bloqueia e barra monstros a 32 blocos. */
    @GameTest
    public void fakeLightIsGlowingAir(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, SWBlocks.FAKE_LIGHT.get());
        BlockPos abs = helper.absolutePos(rel);
        BlockState state = helper.getLevel().getBlockState(abs);
        helper.assertTrue(state.isAir(), "a luz falsa deveria contar como ar");
        helper.assertTrue(state.canBeReplaced(), "deveria deixar pôr bloco por cima");
        helper.assertTrue(state.getCollisionShape(helper.getLevel(), abs).isEmpty(), "não deveria bloquear");
        helper.assertTrue(helper.getLevel().getLightEmission(abs) == 15, "deveria dar luz 15");
        Mob zombie = EntityTypes.ZOMBIE.create(helper.getLevel(), EntitySpawnReason.NATURAL);
        helper.assertTrue(zombie != null, "deveria criar o zumbi");
        zombie.setPos(Vec3.atCenterOf(abs).add(10.0, 0.0, 10.0));
        helper.assertTrue(SpawnInterdiction.blocked(helper.getLevel(), zombie), "a luz falsa deveria barrar o zumbi");
        helper.setBlock(rel, Blocks.STONE);
        helper.assertTrue(helper.getLevel().getBlockState(abs).is(Blocks.STONE), "o bloco posto deveria ficar");
        helper.succeed();
    }
}
