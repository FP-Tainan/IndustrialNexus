package net.industrialnexus.steelworks.test;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.entity.RailgunShot;
import net.industrialnexus.steelworks.entity.illager.Fusilier;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatias 8s–8u: os illagers do IE. O Fuzileiro nasce com o canhão e a mochila, tem os atributos do IE, é invasor, só
 * deixa cair o que leva na cabeça, muda de pose ao mirar e comemorar, carrega e atira no alvo, e o saque sorteia
 * esmeralda ou varetas de aço, só para quem o matou.
 */
public class IllagerGameTest {
    private static final GameProfile HUNTER = new GameProfile(UUID.fromString("5d1c8e2a-3b7f-4a60-9e14-7c2b9f0a6d31"), "Cacador");

    /** Um Fuzileiro preparado como o do ovo, fora do mundo. */
    private static Fusilier fusilier(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Fusilier fusilier = SWEntities.FUSILIER.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        helper.assertTrue(fusilier != null, "deveria criar o Fuzileiro");
        fusilier.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)));
        fusilier.finalizeSpawn(level, level.getCurrentDifficultyAt(fusilier.blockPosition()), EntitySpawnReason.SPAWN_ITEM_USE, null);
        return fusilier;
    }

    @GameTest(maxTicks = 1)
    public void fusilierComesArmed(GameTestHelper helper) {
        Fusilier fusilier = fusilier(helper);
        helper.assertTrue(fusilier.getMainHandItem().is(SWItems.RAILGUN.get()), "canhão na mão: " + fusilier.getMainHandItem());
        helper.assertTrue(fusilier.getItemBySlot(EquipmentSlot.CHEST).is(SWItems.POWERPACK.get()), "mochila no peito");
        helper.assertTrue(fusilier.getOffhandItem().isEmpty(), "a outra mão vazia");
        helper.assertTrue(!fusilier.isLeftHanded(), "sempre destro");
        helper.assertTrue(fusilier.is(EntityTypeTags.RAIDERS), "é invasor (#minecraft:raiders)");

        helper.assertTrue(Math.abs(fusilier.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.35) < 1.0E-6, "velocidade 0,35");
        helper.assertValueEqual(fusilier.getAttributeBaseValue(Attributes.MAX_HEALTH), 24.0, "vida máxima");
        helper.assertValueEqual(fusilier.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 5.0, "ataque");
        helper.assertValueEqual(fusilier.getAttributeBaseValue(Attributes.FOLLOW_RANGE), 32.0, "alcance de perseguição");
        helper.assertValueEqual(fusilier.getBbWidth(), 0.6F, "largura do saqueador");
        helper.assertValueEqual(fusilier.getBbHeight(), 1.95F, "altura do saqueador");

        // {@code getEquipmentDropChance}: o estandarte do capitão cai sempre; canhão e mochila nunca
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            float chance = fusilier.getDropChances().byEquipment(slot);
            helper.assertValueEqual(chance, slot == EquipmentSlot.HEAD ? 2.0F : 0.0F, "chance de cair em " + slot.getName());
        }

        helper.assertValueEqual(fusilier.getArmPose(), AbstractIllager.IllagerArmPose.NEUTRAL, "parado");
        fusilier.setCelebrating(true);
        helper.assertValueEqual(fusilier.getArmPose(), AbstractIllager.IllagerArmPose.CELEBRATING, "comemorando");
        fusilier.setAimingRailgun(true);
        helper.assertValueEqual(fusilier.getArmPose(), AbstractIllager.IllagerArmPose.CROSSBOW_HOLD, "mirar vale mais que comemorar");
        helper.succeed();
    }

    @GameTest(maxTicks = 2)
    public void eggSpawnsAnArmedFusilier(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos floor = new BlockPos(3, 1, 3);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos abs = helper.absolutePos(floor);
        ItemStack egg = new ItemStack(SWItems.FUSILIER_SPAWN_EGG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, egg);
        egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false)));
        List<Fusilier> found = helper.getLevel().getEntitiesOfClass(Fusilier.class, new AABB(abs.above()).inflate(1.0));
        helper.assertValueEqual(found.size(), 1, "um Fuzileiro em cima do bloco");
        Fusilier fusilier = found.get(0);
        boolean armed = fusilier.getMainHandItem().is(SWItems.RAILGUN.get()) && fusilier.getItemBySlot(EquipmentSlot.CHEST).is(SWItems.POWERPACK.get());
        fusilier.discard();
        helper.assertTrue(armed, "o do ovo também vem armado");
        helper.succeed();
    }

    /** Carrega com o braço da besta, espera a carga e atira uma vareta de aço no aldeão a 5 blocos. */
    @GameTest(maxTicks = 400)
    public void fusilierShootsItsTarget(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos floor : List.of(new BlockPos(4, 1, 1), new BlockPos(4, 1, 6))) helper.setBlock(floor, Blocks.STONE);
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(villager != null, "deveria criar o aldeão");
        villager.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 6.5)));
        villager.setNoAi(true);
        level.addFreshEntity(villager);
        Fusilier fusilier = fusilier(helper);
        fusilier.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 1.5)));
        level.addFreshEntity(fusilier);
        float fullHealth = villager.getHealth();
        boolean[] seen = new boolean[2]; // mirou; atirou
        helper.onEachTick(() -> {
            // o alvo é o desta arena (o do lado poderia estar mais perto)
            if (villager.isAlive()) fusilier.setTarget(villager);
            if (fusilier.isAimingRailgun()) seen[0] = true;
            AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(8.0, 8.0, 8.0);
            if (!level.getEntitiesOfClass(RailgunShot.class, box, shot -> shot.getOwner() == fusilier).isEmpty()) seen[1] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0], "ainda não mirou");
            helper.assertTrue(seen[1] || !villager.isAlive() || villager.getHealth() < fullHealth, "ainda não atirou");
            helper.assertTrue(!fusilier.isAimingRailgun(), "depois do tiro baixa o canhão");
            fusilier.discard();
            villager.discard();
        });
    }

    /** Uma rolagem, e só conta se quem matou foi um jogador; aí é esmeralda (0 a 1) ou varetas de aço (1 a 4). */
    @GameTest(maxTicks = 1)
    public void lootIsEmeraldOrRods(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Fusilier fusilier = fusilier(helper);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("entities/fusilier")));
        helper.assertTrue(fusilier.getLootTable().isPresent() && fusilier.getLootTable().get().identifier().equals(Steelworks.id("entities/fusilier")),
                "a tabela do Fuzileiro: " + fusilier.getLootTable());
        FakePlayer hunter = FakePlayer.get(level, HUNTER);
        int emeralds = 0, rods = 0;
        for (int i = 0; i < 300; i++) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, fusilier)
                    .withParameter(LootContextParams.ORIGIN, fusilier.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(hunter))
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, hunter).create(LootContextParamSets.ENTITY);
            List<ItemStack> drops = table.getRandomItems(params);
            helper.assertTrue(drops.size() <= 1, "uma rolagem só: " + drops);
            for (ItemStack stack : drops) {
                // a esmeralda de quantidade 0 sai como pilha vazia
                if (stack.isEmpty()) continue;
                if (stack.is(Items.EMERALD)) {
                    helper.assertValueEqual(stack.getCount(), 1, "esmeralda sem pilhagem");
                    emeralds++;
                } else if (stack.is(SWItems.STICKS.get("steel").get())) {
                    helper.assertTrue(stack.getCount() >= 1 && stack.getCount() <= 4, "1 a 4 varetas: " + stack.getCount());
                    rods++;
                } else throw helper.assertionException("saque estranho: " + stack);
            }
        }
        // metade das rolagens dá varetas; da outra metade, metade dá uma esmeralda
        helper.assertTrue(rods > 110 && rods < 190, "rolagens com varetas em 300: " + rods);
        helper.assertTrue(emeralds > 40 && emeralds < 110, "rolagens com esmeralda em 300: " + emeralds);

        LootParams byNobody = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, fusilier)
                .withParameter(LootContextParams.ORIGIN, fusilier.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
        for (int i = 0; i < 50; i++) helper.assertTrue(table.getRandomItems(byNobody).isEmpty(), "sem jogador, nada");
        helper.succeed();
    }
}
