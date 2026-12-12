package net.industrialnexus.steelworks.test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.illager.RaidUpgrades;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8u: os ataques dos engenheiros. Sem a conquista «Armas superiores», o ataque traz só os invasores de sempre; com
 * ela, cada tipo dá lugar ao do IE na proporção do IE, o novo herda a liderança, e o velho não entra no mundo. A conquista
 * vem de matar um invasor com o revólver ou o canhão (de longe) ou com o lança-químicos na mão.
 */
public class RaidGameTest {
    private static AdvancementHolder killIllager(GameTestHelper helper) {
        AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(RaidUpgrades.KILL_ILLAGER);
        helper.assertTrue(holder != null, "a conquista " + RaidUpgrades.KILL_ILLAGER);
        return holder;
    }

    /** Um ataque de verdade, no lugar do jogador (sem aldeia, ele para no primeiro tique: tudo acontece antes). */
    private static Raid raid(GameTestHelper helper, ServerPlayer player) {
        Raid raid = helper.getLevel().getRaids().createOrExtendRaid(player, player.blockPosition());
        helper.assertTrue(raid != null && helper.getLevel().getRaidAt(player.blockPosition()) == raid, "deveria começar um ataque");
        return raid;
    }

    /** Põe {@code count} invasores do tipo na onda 1 e conta, por tipo, quem ficou no ataque. */
    private static Map<EntityType<?>, Integer> join(GameTestHelper helper, Raid raid, EntityType<? extends Raider> type, int count) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 1, 4));
        List<Raider> before = new ArrayList<>(raid.getAllRaiders());
        for (int i = 0; i < count; i++) {
            Raider raider = type.create(level, EntitySpawnReason.EVENT);
            raid.joinRaid(level, 1, raider, pos, false);
            helper.assertTrue(raider.isRemoved() == !raid.getAllRaiders().contains(raider), "o trocado sai do ataque e do mundo: " + raider);
        }
        Map<EntityType<?>, Integer> counts = new HashMap<>();
        for (Raider raider : raid.getAllRaiders()) {
            if (before.contains(raider)) continue;
            helper.assertTrue(level.getEntity(raider.getUUID()) == raider && raider.getCurrentRaid() == raid && raider.getWave() == 1, "no mundo, no ataque e na onda: " + raider);
            counts.merge(raider.getType(), 1, Integer::sum);
        }
        return counts;
    }

    private static void cleanUp(Raid raid) {
        for (Raider raider : new ArrayList<>(raid.getAllRaiders())) raider.discard();
        raid.stop();
    }

    /**
     * Numa prova só, para um ataque de cada vez (outro ataque a menos de 96 blocos seria estendido em vez de criado) e a
     * conquista tirada no fim (o jogador de mentira fica no mundo).
     */
    @GameTest(maxTicks = 1)
    public void raidUpgradesOnlyWithTheAdvancement(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
        AdvancementHolder holder = killIllager(helper);
        helper.assertTrue(!player.getAdvancements().getOrStartProgress(holder).isDone(), "sem a conquista");
        Raid raid = raid(helper, player);
        Map<EntityType<?>, Integer> vanilla = join(helper, raid, EntityTypes.PILLAGER, 30);
        cleanUp(raid);
        helper.assertValueEqual(vanilla, Map.of(EntityTypes.PILLAGER, 30), "sem a conquista, só saqueadores");

        player.getAdvancements().award(holder, "revolver_kill");
        raid = raid(helper, player);

        // o líder: o saqueador que seria capitão passa a liderança ao Fuzileiro que o troca
        ServerLevel level = helper.getLevel();
        Raider captain = null;
        for (int i = 0; i < 20 && captain == null; i++) {
            Raider pillager = EntityTypes.PILLAGER.create(level, EntitySpawnReason.EVENT);
            pillager.setPatrolLeader(true);
            raid.setLeader(1, pillager);
            raid.joinRaid(level, 1, pillager, helper.absolutePos(new BlockPos(4, 1, 4)), false);
            if (pillager.isRemoved()) captain = raid.getLeader(1);
        }
        helper.assertTrue(captain != null && captain.getType() == SWEntities.FUSILIER.get() && captain.isPatrolLeader(), "o Fuzileiro capitão: " + captain);
        cleanUp(raid);
        raid = raid(helper, player);

        Map<EntityType<?>, Integer> pillagers = join(helper, raid, EntityTypes.PILLAGER, 200);
        Map<EntityType<?>, Integer> vindicators = join(helper, raid, EntityTypes.VINDICATOR, 200);
        Map<EntityType<?>, Integer> ravagers = join(helper, raid, EntityTypes.RAVAGER, 200);
        Map<EntityType<?>, Integer> evokers = join(helper, raid, EntityTypes.EVOKER, 200);
        cleanUp(raid);
        int fusiliers = pillagers.getOrDefault(SWEntities.FUSILIER.get(), 0);
        helper.assertTrue(fusiliers > 70 && fusiliers < 130, "metade dos saqueadores vira Fuzileiro: " + pillagers);
        helper.assertValueEqual(fusiliers + pillagers.getOrDefault(EntityTypes.PILLAGER, 0), 200, "um por saqueador: " + pillagers);
        int bulwarks = vindicators.getOrDefault(SWEntities.BULWARK.get(), 0), commandos = vindicators.getOrDefault(SWEntities.COMMANDO.get(), 0);
        helper.assertTrue(bulwarks > 5 && bulwarks < 40, "um em dez vindicadores vira Baluarte: " + vindicators);
        helper.assertTrue(commandos > 40 && commandos < 95, "um em três vindicadores vira Comando: " + vindicators);
        int ravagerBulwarks = ravagers.getOrDefault(SWEntities.BULWARK.get(), 0);
        helper.assertTrue(ravagerBulwarks > 20 && ravagerBulwarks < 65, "um em cinco devastadores vira Baluarte: " + ravagers);
        int evokerCommandos = evokers.getOrDefault(SWEntities.COMMANDO.get(), 0);
        helper.assertTrue(evokerCommandos > 40 && evokerCommandos < 95, "um em três invocadores vira Comando: " + evokers);
        player.getAdvancements().revoke(holder, "revolver_kill");
        helper.succeed();
    }

    /** O pacote dos três jeitos da conquista, e nada para um zumbi ou para uma espada. */
    @GameTest(maxTicks = 1)
    public void killingARaiderWithIeWeaponsUnlocksIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AdvancementHolder holder = killIllager(helper);
        record Case(String what, EntityType<?> victim, ItemStack weapon, boolean projectile, boolean unlocks) {}
        List<Case> cases = List.of(
                new Case("saqueador à espada", EntityTypes.PILLAGER, new ItemStack(Items.IRON_SWORD), false, false),
                new Case("zumbi ao lança-químicos", EntityTypes.ZOMBIE, new ItemStack(SWItems.CHEMTHROWER.get()), false, false),
                new Case("revólver de perto", EntityTypes.PILLAGER, new ItemStack(SWItems.REVOLVER.get()), false, false),
                new Case("saqueador ao lança-químicos", EntityTypes.PILLAGER, new ItemStack(SWItems.CHEMTHROWER.get()), false, true),
                new Case("vindicador ao revólver", EntityTypes.VINDICATOR, new ItemStack(SWItems.REVOLVER.get()), true, true),
                new Case("Comando ao canhão", SWEntities.COMMANDO.get(), new ItemStack(SWItems.RAILGUN.get()), true, true));
        for (Case c : cases) {
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setItemInHand(InteractionHand.MAIN_HAND, c.weapon());
            var victim = (net.minecraft.world.entity.LivingEntity) c.victim().create(level, EntitySpawnReason.MOB_SUMMONED);
            victim.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
            level.addFreshEntity(victim);
            var source = c.projectile()
                    ? level.damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("revolver_casull")), player)
                    : level.damageSources().playerAttack(player);
            victim.hurtServer(level, source, 1000.0F);
            boolean done = player.getAdvancements().getOrStartProgress(holder).isDone();
            victim.discard();
            for (String criterion : List.of("revolver_kill", "railgun_kill", "chemthrower_kill")) player.getAdvancements().revoke(holder, criterion);
            helper.assertValueEqual(done, c.unlocks(), c.what());
        }
        helper.succeed();
    }
}
