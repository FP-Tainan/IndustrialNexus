package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.entity.DirectionalMiningExplosion;
import net.industrialnexus.steelworks.entity.GunpowderBarrelEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7be do Steelworks: o barril de pólvora acende como a TNT e vira o barril aceso, com o pavio do IE; pego por outra
 * explosão acende com pavio curto; e explode em mina direcional — na superfície só a terra e o que é fraco, enterrado num
 * furo abre o túnel seguindo o furo.
 */
public class GunpowderBarrelGameTest {
    private static final String MINE = "industrialnexus-test:mina";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static GunpowderBarrelEntity lit(GameTestHelper helper, BlockPos pos) {
        List<GunpowderBarrelEntity> found = helper.getEntities(SWEntities.EXPLOSIVE.get(), pos, 1.5);
        helper.assertTrue(found.size() == 1, "um barril aceso no lugar do barril: " + found.size());
        return found.get(0);
    }

    /** Redstone ao lado: o barril some e o aceso nasce no lugar, com o pavio de quatro segundos e o desenho do barril. */
    @GameTest(maxTicks = 20)
    public void redstoneLightsTheBarrel(GameTestHelper helper) {
        floor(helper);
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, SWBlocks.GUNPOWDER_BARREL.get());
        helper.setBlock(pos.east(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockNotPresent(SWBlocks.GUNPOWDER_BARREL.get(), pos);
        GunpowderBarrelEntity explosive = lit(helper, pos);
        helper.assertValueEqual(GunpowderBarrelEntity.FUSE, explosive.getCountdown(), "pavio");
        helper.assertTrue(explosive.getBlockState().is(SWBlocks.GUNPOWDER_BARREL.get()), "desenhado como o barril");
        explosive.discard();
        helper.succeed();
    }

    /** O isqueiro acende, e quem acendeu fica como dono (a morte na explosão conta para ele). */
    @GameTest(maxTicks = 20)
    public void flintAndSteelLightsIt(GameTestHelper helper) {
        floor(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, SWBlocks.GUNPOWDER_BARREL.get());
        ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, flint);
        BlockPos abs = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), flint, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
        helper.assertBlockNotPresent(SWBlocks.GUNPOWDER_BARREL.get(), pos);
        GunpowderBarrelEntity explosive = lit(helper, pos);
        helper.assertTrue(explosive.getOwner() == player, "o dono é quem acendeu");
        explosive.discard();
        helper.succeed();
    }

    /**
     * O fogo ao lado acende o barril em vez de só queimá-lo (o {@code onCaughtFire} do IE). O fogo fica num bloco de
     * netherrack, que não apaga, e a regra do mundo que só deixa o fogo agir perto de jogadores é aberta durante a prova.
     */
    @GameTest(maxTicks = 900)
    public void fireLightsIt(GameTestHelper helper) {
        floor(helper);
        var rules = helper.getLevel().getGameRules();
        int radius = rules.get(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER);
        rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, -1, helper.getLevel().getServer());
        BlockPos pos = new BlockPos(3, 2, 3), fire = new BlockPos(3, 2, 4);
        helper.setBlock(pos, SWBlocks.GUNPOWDER_BARREL.get());
        helper.setBlock(fire.below(), Blocks.NETHERRACK);
        helper.setBlock(fire, Blocks.FIRE);
        helper.succeedWhen(() -> {
            List<GunpowderBarrelEntity> found = helper.getEntities(SWEntities.EXPLOSIVE.get(), pos, 1.5);
            helper.assertTrue(found.size() == 1, "ainda não pegou fogo");
            found.forEach(GunpowderBarrelEntity::discard);
            helper.setBlock(fire, Blocks.AIR);
            rules.set(GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER, radius, helper.getLevel().getServer());
        });
    }

    /** Pego por outra explosão: acende com pavio curto, de 10 a 29 tiques. */
    @GameTest(maxTicks = 20)
    public void explosionChainsIt(GameTestHelper helper) {
        floor(helper);
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, SWBlocks.GUNPOWDER_BARREL.get());
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(pos));
        helper.getLevel().explode(null, center.x, center.y, center.z, 1.0F, Level.ExplosionInteraction.TNT);
        helper.assertBlockNotPresent(SWBlocks.GUNPOWDER_BARREL.get(), pos);
        GunpowderBarrelEntity explosive = lit(helper, pos);
        helper.assertTrue(explosive.getCountdown() >= 10 && explosive.getCountdown() < 30, "pavio curto: " + explosive.getCountdown());
        explosive.discard();
        helper.succeed();
    }

    /**
     * Na superfície: a cratera de raio 2 leva a terra mas não a pedra nem a madeira, e o abalo leva o vidro a três blocos.
     * Só o plano: o abalo de raio 16 passaria das arenas do lado.
     */
    @GameTest(maxTicks = 5)
    public void onTheSurfaceOnlySoftThingsGo(GameTestHelper helper) {
        floor(helper);
        BlockPos center = new BlockPos(3, 2, 3);
        helper.setBlock(center.north(), Blocks.DIRT);
        helper.setBlock(center.south(), Blocks.OAK_PLANKS);
        helper.setBlock(center.west(3), Blocks.GLASS);
        BlockPos abs = helper.absolutePos(center);
        var plan = DirectionalMiningExplosion.plan(helper.getLevel(), DirectionalMiningExplosion.context(helper.getLevel(), null,
                Vec3.atBottomCenterOf(abs)), abs, helper.getLevel().getRandom());
        helper.assertValueEqual(DirectionalMiningExplosion.Mode.SURFACE, plan.mode(), "modo");
        helper.assertTrue(plan.toBlow().contains(helper.absolutePos(center.north())), "a terra vai");
        helper.assertTrue(plan.toBlow().contains(helper.absolutePos(center.west(3))), "o vidro vai com o abalo");
        helper.assertTrue(!plan.toBlow().contains(helper.absolutePos(center.below())), "a pedra embaixo fica");
        helper.assertTrue(!plan.toBlow().contains(helper.absolutePos(center.south())), "a madeira fica");
        helper.assertBlockPresent(Blocks.DIRT, center.north());
        helper.succeed();
    }

    /**
     * Enterrado no fundo de um furo na pedra: desmonte. A cratera leva a pedra em volta do barril, e duas esferas de raio 4,
     * a quatro e a oito blocos furo acima, abrem o túnel; a pedra fora delas fica, e tudo o que quebra cai como pedregulho.
     */
    @GameTest(structure = MINE, maxTicks = 120)
    public void buriedInAHoleItBlastsAlongIt(GameTestHelper helper) {
        BlockPos center = new BlockPos(8, 7, 8);
        GunpowderBarrelEntity explosive = new GunpowderBarrelEntity(helper.getLevel(), helper.absolutePos(center), null,
                SWBlocks.GUNPOWDER_BARREL.get().defaultBlockState());
        explosive.setCountdown(20);
        helper.getLevel().addFreshEntity(explosive);
        var planned = DirectionalMiningExplosion.plan(helper.getLevel(), DirectionalMiningExplosion.context(helper.getLevel(), null,
                Vec3.atBottomCenterOf(helper.absolutePos(center))), helper.absolutePos(center), helper.getLevel().getRandom());
        helper.assertValueEqual(DirectionalMiningExplosion.Mode.BLASTING, planned.mode(), "modo");
        helper.succeedWhen(() -> {
            helper.assertTrue(explosive.isRemoved(), "ainda não explodiu");
            for (BlockPos gone : List.of(center.below(2), new BlockPos(8, 11, 8), new BlockPos(11, 11, 8), new BlockPos(5, 11, 8),
                    new BlockPos(8, 11, 11), new BlockPos(8, 15, 5), new BlockPos(10, 15, 10))) {
                helper.assertBlockPresent(Blocks.AIR, gone);
            }
            for (BlockPos kept : List.of(new BlockPos(8, 3, 8), new BlockPos(12, 11, 8), new BlockPos(13, 7, 8), new BlockPos(8, 7, 12),
                    new BlockPos(4, 15, 8))) {
                helper.assertBlockPresent(Blocks.STONE, kept);
            }
            List<ItemEntity> items = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM, new BlockPos(8, 11, 8), 9.0);
            int cobble = items.stream().filter(item -> item.getItem().is(Items.COBBLESTONE)).mapToInt(item -> item.getItem().getCount()).sum();
            helper.assertTrue(cobble > 200, "a pedra cai inteira: " + cobble + " pedregulhos");
            items.forEach(ItemEntity::discard);
        });
    }
}
