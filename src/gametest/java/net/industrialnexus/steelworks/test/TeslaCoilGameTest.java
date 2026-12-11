package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.TeslaCoilBlock;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.industrialnexus.machines.energy.Voltages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.lang.reflect.Method;

/**
 * Fatia 7av: a bobina de Tesla do IE. A bobina fica no meio da arena: o alcance forte (6 blocos) passa dois blocos da
 * borda, mas as arenas ficam a cinco uma da outra. Os bichos não têm IA, para não saírem do lugar, e o jogador de
 * mentira sobe para longe depois de usar a ferramenta, para não virar alvo.
 */
public class TeslaCoilGameTest {
    private static final BlockPos CENTER = new BlockPos(4, 1, 4);

    /** Uma bobina de pé no chão, com a ponta em cima, como se posta pela mão. */
    private static TeslaCoilBlockEntity coil(GameTestHelper helper, BlockPos abs, Direction facing) {
        ServerLevel level = helper.getLevel();
        BlockState state = SWBlocks.TESLA_COIL.get().defaultBlockState().setValue(TeslaCoilBlock.FACING, facing);
        level.setBlock(abs, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(level, abs, state, null, ItemStack.EMPTY);
        helper.assertTrue(level.getBlockEntity(abs) instanceof TeslaCoilBlockEntity, "a base deveria ter a entidade da bobina");
        return (TeslaCoilBlockEntity) level.getBlockEntity(abs);
    }

    private static Mob still(GameTestHelper helper, Mob mob, Vec3 at) {
        helper.assertTrue(mob != null, "deveria criar o bicho");
        mob.setNoAi(true);
        mob.setPos(at);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static Mob pig(GameTestHelper helper, Vec3 at) {
        return still(helper, EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED), at);
    }

    private static boolean shocked(LivingEntity entity) {
        return entity.getLastDamageSource() != null && entity.getLastDamageSource().is(TeslaCoilBlockEntity.TESLA);
    }

    private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face) {
        // de lado, para não ficar no lugar do bloco posto
        player.setPos(Vec3.atCenterOf(abs).add(2.5, 1.0, 2.5));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5), face, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Longe de tudo: o jogador de mentira também é alvo. */
    private static void away(ServerPlayer player) {
        player.setPos(player.position().add(0.0, 80.0, 0.0));
    }

    /**
     * Posta pela mão, a ponta vai um bloco adiante da face clicada (no chão, em cima; na parede, para o lado); sem lugar
     * para a ponta, nada é posto. Quebrar a ponta leva a base junto e dá um item só.
     */
    @GameTest(maxTicks = 20)
    public void standsTwoLongAndBreaksWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        // o chão da arena não é garantido: a pedra clicada vai à mão
        BlockPos floor = helper.absolutePos(new BlockPos(2, 0, 2));
        level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        useOn(helper, player, new ItemStack(SWBlocks.TESLA_COIL.get()), floor, Direction.UP);
        BlockState base = level.getBlockState(floor.above());
        BlockState tip = level.getBlockState(floor.above(2));
        helper.assertTrue(base.is(SWBlocks.TESLA_COIL.get()) && !base.getValue(TeslaCoilBlock.DUMMY) && base.getValue(TeslaCoilBlock.FACING) == Direction.UP,
                "a base deveria estar no chão, virada para cima: " + base);
        helper.assertTrue(tip.is(SWBlocks.TESLA_COIL.get()) && tip.getValue(TeslaCoilBlock.DUMMY), "a ponta deveria estar em cima da base: " + tip);
        helper.assertTrue(tip.getShape(level, floor.above(2), CollisionContext.empty()).bounds().equals(new AABB(0.125, 0.0, 0.125, 0.875, 0.875, 0.875)),
                "a ponta deveria ter o miolo de 12 pixels encostado na base");
        // sem lugar para a ponta: nada
        BlockPos blocked = helper.absolutePos(new BlockPos(5, 0, 2));
        level.setBlock(blocked, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(blocked.above(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        useOn(helper, player, new ItemStack(SWBlocks.TESLA_COIL.get()), blocked, Direction.UP);
        helper.assertTrue(level.getBlockState(blocked.above()).isAir(), "sem lugar para a ponta, a bobina não deveria ser posta");
        // na parede: a face clicada manda
        BlockPos wall = helper.absolutePos(new BlockPos(2, 1, 5));
        level.setBlock(wall, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        useOn(helper, player, new ItemStack(SWBlocks.TESLA_COIL.get()), wall, Direction.EAST);
        BlockState side = level.getBlockState(wall.east());
        helper.assertTrue(side.is(SWBlocks.TESLA_COIL.get()) && side.getValue(TeslaCoilBlock.FACING) == Direction.EAST, "na parede, a bobina deveria deitar: " + side);
        helper.assertTrue(level.getBlockState(wall.east(2)).is(SWBlocks.TESLA_COIL.get()), "a ponta deveria ficar mais para o leste");
        away(player);
        level.destroyBlock(floor.above(2), true);
        helper.assertTrue(level.getBlockState(floor.above()).isAir(), "a base deveria sair junto com a ponta");
        helper.runAfterDelay(2, () -> {
            int coils = level.getEntitiesOfClass(ItemEntity.class, new AABB(floor).inflate(2)).stream()
                    .filter(item -> item.getItem().is(SWBlocks.TESLA_COIL.get().asItem())).mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(coils == 1, "deveria cair uma bobina só: " + coils);
            helper.succeed();
        });
    }

    /** A energia entra pela base, por qualquer lado; a ponta não tem entrada. */
    @GameTest(maxTicks = 10)
    public void energyEntersTheBase(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        coil(helper, abs, Direction.UP);
        for (Direction side : Direction.values()) {
            helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), abs, side) != null, "a base deveria receber energia por " + side);
            helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), abs.above(), side) == null, "a ponta não deveria receber energia por " + side);
        }
        helper.succeed();
    }

    /**
     * Ligada pela redstone e no modo fraco (3 blocos): o porco a dois blocos leva o choque, fica atordoado, e a bobina
     * gasta 128 + 256 Flux por disparo; o porco a quatro blocos e meio fica fora do alcance.
     */
    @GameTest(maxTicks = 200)
    public void shocksAndStunsInLowPower(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        TeslaCoilBlockEntity coil = coil(helper, abs, Direction.UP);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        coil.screwdriver(player);
        away(player);
        helper.assertTrue(coil.lowPower(), "parada, a chave de fenda agachado deveria passar ao modo fraco");
        helper.getLevel().setBlock(abs.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        coil.setStoredEnergy(TeslaCoilBlockEntity.CAPACITY);
        Vec3 center = Vec3.atBottomCenterOf(abs);
        Mob near = pig(helper, center.add(2.0, 0.0, 0.0));
        Mob far = pig(helper, center.add(0.0, 0.0, 4.5));
        long cycle = Voltages.energy(128) + Voltages.energy(256);
        helper.succeedWhen(() -> {
            helper.assertTrue(shocked(near), "o porco perto deveria levar o choque");
            helper.assertTrue(near.hasEffect(SWEffects.stunned()), "o choque deveria atordoar");
            helper.assertTrue(near.getLastDamageSource().is(DamageTypeTags.BYPASSES_ARMOR), "o choque deveria atravessar a armadura");
            long spent = TeslaCoilBlockEntity.CAPACITY - coil.storedEnergy();
            helper.assertTrue(spent > 0 && spent % cycle == 0, "cada disparo deveria gastar 128 + 256 Flux: " + spent);
            helper.assertFalse(shocked(far), "a 4,5 blocos, no modo fraco, o porco não deveria levar choque");
        });
    }

    /** No modo forte o alcance é 6 blocos, e o disparo gasta 256 + 512 Flux. */
    @GameTest(maxTicks = 200)
    public void reachesSixBlocksInHighPower(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        TeslaCoilBlockEntity coil = coil(helper, abs, Direction.UP);
        helper.getLevel().setBlock(abs.west(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        coil.setStoredEnergy(TeslaCoilBlockEntity.CAPACITY);
        Mob pig = pig(helper, Vec3.atBottomCenterOf(abs).add(0.0, 0.0, 5.0));
        long cycle = Voltages.energy(256) + Voltages.energy(512);
        helper.succeedWhen(() -> {
            helper.assertTrue(shocked(pig), "a 5 blocos, no modo forte, o porco deveria levar o choque");
            long spent = TeslaCoilBlockEntity.CAPACITY - coil.storedEnergy();
            helper.assertTrue(spent > 0 && spent % cycle == 0, "cada disparo deveria gastar 256 + 512 Flux: " + spent);
        });
    }

    /**
     * Sem redstone, parada: não gasta nem dá choque. A chave de fenda na ponta inverte o controle, e ela dispara sem
     * sinal; ligada, a chave agachado não troca o modo (no jogo, quem tenta leva o circuito primário).
     */
    @GameTest(maxTicks = 220)
    public void redstoneTurnsItOnAndTheScrewdriverInverts(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        TeslaCoilBlockEntity coil = coil(helper, abs, Direction.UP);
        coil.setStoredEnergy(TeslaCoilBlockEntity.CAPACITY);
        Mob pig = pig(helper, Vec3.atBottomCenterOf(abs).add(2.0, 0.0, 0.0));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(coil.storedEnergy() == TeslaCoilBlockEntity.CAPACITY, "sem redstone a bobina não deveria gastar nada");
            helper.assertFalse(shocked(pig), "sem redstone a bobina não deveria dar choque");
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            useOn(helper, player, new ItemStack(SWItems.SCREWDRIVER.get()), abs.above(), Direction.NORTH);
            helper.assertTrue(coil.redstoneInverted(), "a chave de fenda na ponta deveria inverter a redstone da base");
            player.setShiftKeyDown(true);
            coil.screwdriver(player);
            away(player);
            helper.assertFalse(coil.lowPower(), "ligada, a chave agachado não deveria trocar o modo");
            helper.succeedWhen(() -> helper.assertTrue(shocked(pig), "invertida, sem sinal, a bobina deveria dar choque"));
        });
    }

    /**
     * {@code onEnderTeleport}: atordoado, o enderman não se teleporta (nem o shulker); sem o efeito e longe das luzes,
     * pode.
     */
    @GameTest(maxTicks = 10)
    public void stunnedEndersStayPut(GameTestHelper helper) {
        Vec3 spot = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        Enderman enderman = (Enderman) still(helper, EntityTypes.ENDERMAN.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED), spot);
        enderman.setPos(spot.add(0.0, 120.0, 0.0));
        helper.assertFalse(SpawnInterdiction.teleportBlocked(enderman), "longe das luzes e sem o efeito, o enderman deveria poder se teleportar");
        enderman.setPos(spot);
        enderman.addEffect(new MobEffectInstance(SWEffects.stunned(), 128));
        helper.assertTrue(SpawnInterdiction.teleportBlocked(enderman), "atordoado, o enderman não deveria poder se teleportar");
        Vec3 target = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(6, 1, 6)));
        helper.assertFalse(enderman.teleport(target.x, target.y, target.z), "atordoado, o teleporte deveria falhar");
        helper.assertTrue(enderman.position().distanceTo(spot) < 0.01, "o enderman deveria ficar onde estava");
        Shulker shulker = (Shulker) still(helper, EntityTypes.SHULKER.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED),
                Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(5, 1, 2))));
        shulker.addEffect(new MobEffectInstance(SWEffects.stunned(), 128));
        try {
            Method teleport = Shulker.class.getDeclaredMethod("teleportSomewhere");
            teleport.setAccessible(true);
            helper.assertFalse((Boolean) teleport.invoke(shulker), "atordoado, o shulker não deveria se teleportar");
        } catch (ReflectiveOperationException e) {
            helper.fail("não deu para chamar o teleporte do shulker: " + e);
        }
        helper.succeed();
    }
}
