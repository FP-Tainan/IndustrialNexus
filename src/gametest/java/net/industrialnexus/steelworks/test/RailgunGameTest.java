package net.industrialnexus.steelworks.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.steelworks.block.entity.ChargingStationBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.entity.RailgunShot;
import net.industrialnexus.steelworks.entity.SawbladeShot;
import net.industrialnexus.steelworks.item.RailgunItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectile;
import net.industrialnexus.steelworks.item.railgun.RailgunProjectiles;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.breeze.Breeze;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8h do Steelworks: o canhão elétrico. A carga de 40 tiques (20 com os dissipadores), os 800 Flux por disparo, a
 * busca da munição na ordem do IE, o dano de cada vareta, a vareta de blaze que põe fogo e sempre se parte, o disco de
 * serra que atravessa quatro e some no quinto, a vareta do End que atordoa o enderman (e, como no IE, não o fere), o
 * tridente e a pérola que saem como eles mesmos.
 */
public class RailgunGameTest {
    private static ItemStack charged() {
        ItemStack railgun = new ItemStack(SWItems.RAILGUN.get());
        EnergyItems.setStored(railgun, RailgunItem.CAPACITY);
        return railgun;
    }

    private static ItemStack rod(String material, int count) {
        return new ItemStack(SWItems.STICKS.get(material).get(), count);
    }

    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    /** Vira o jogador para o ponto (em coordenadas da arena), pelo rumo absoluto: a arena pode estar girada. */
    private static void aim(GameTestHelper helper, ServerPlayer player, Vec3 target) {
        Vec3 d = helper.absoluteVec(target).subtract(player.getX(), player.getEyeY() - 0.1, player.getZ());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.snapTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    /**
     * O zumbi de 100 de vida e sem armadura, parado. O capacete de couro é só para o sol não o queimar: o canhão e o
     * disco atravessam a armadura.
     */
    private static Zombie target(GameTestHelper helper, BlockPos at) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, at);
        zombie.setNoAi(true);
        zombie.setBaby(false);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        zombie.setHealth(100.0F);
        return zombie;
    }

    /** A parede de pedra no fundo da arena, para nenhum tiro escapar para a do lado. */
    private static void wall(GameTestHelper helper, int z) {
        for (int x = 0; x < 8; x++) {
            for (int y = 1; y < 5; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        }
    }

    private static ItemStack upgraded(GameTestHelper helper, ToolUpgradeItem.Kind... kinds) {
        ItemStack railgun = charged();
        for (int i = 0; i < kinds.length; i++) ToolContents.set(railgun, i, new ItemStack(SWItems.TOOL_UPGRADES.get(kinds[i]).get()));
        SWItems.RAILGUN.get().recalculateUpgrades(railgun, helper.getLevel());
        return railgun;
    }

    private static boolean tagged(ServerLevel level, ResourceKey<DamageType> type, TagKey<DamageType> tag) {
        return level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type).is(tag);
    }

    /**
     * Carregado e com munição, o uso começa; sem energia ou sem munição, não. Soltar antes dos 40 tiques não dispara;
     * depois, sai uma vareta (a da outra mão), e o canhão gasta 800 Flux. Dez disparos esvaziam os 8.000.
     */
    @GameTest
    public void theRailgunChargesAndFires(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        RailgunItem item = SWItems.RAILGUN.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        player.setItemInHand(InteractionHand.OFF_HAND, rod("iron", 16));
        helper.assertValueEqual(item.use(level, player, InteractionHand.MAIN_HAND), InteractionResult.PASS, "sem energia não carrega");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.MAIN_HAND, charged());
        helper.assertValueEqual(item.use(level, player, InteractionHand.MAIN_HAND), InteractionResult.PASS, "sem munição não carrega");
        player.setItemInHand(InteractionHand.OFF_HAND, rod("iron", 16));
        helper.assertTrue(item.use(level, player, InteractionHand.MAIN_HAND) instanceof InteractionResult.Success && player.isUsingItem(),
                "carregado e com munição, começa a carregar");
        ItemStack railgun = player.getMainHandItem();
        helper.assertValueEqual(RailgunItem.chargeTime(railgun), 40, "a carga leva 2 segundos");
        helper.assertTrue(!item.releaseUsing(railgun, level, player, RailgunItem.USE_DURATION - 39), "com 39 tiques não dispara");
        helper.assertValueEqual(player.getOffhandItem().getCount(), 16, "nenhuma vareta gasta");
        helper.assertTrue(item.releaseUsing(railgun, level, player, RailgunItem.USE_DURATION - 40), "com 40 tiques dispara");
        helper.assertValueEqual(player.getOffhandItem().getCount(), 15, "uma vareta gasta");
        helper.assertValueEqual(EnergyItems.getStored(railgun), RailgunItem.CAPACITY - RailgunItem.CONSUMPTION, "800 Flux por disparo");
        List<RailgunShot> shots = level.getEntitiesOfClass(RailgunShot.class, new AABB(player.blockPosition()).inflate(3), shot -> shot.getOwner() == player);
        helper.assertTrue(shots.size() == 1 && shots.getFirst().ammo().is(SWItems.STICKS.get("iron").get())
                && shots.getFirst().pickup == AbstractArrow.Pickup.ALLOWED, "sai uma vareta de ferro, que se apanha de volta");
        shots.forEach(shot -> shot.discard());
        for (int i = 0; i < 9; i++) item.releaseUsing(railgun, level, player, 0);
        helper.assertValueEqual(EnergyItems.getStored(railgun), 0L, "dez disparos gastam tudo");
        helper.assertTrue(!item.releaseUsing(railgun, level, player, 0), "vazio, não dispara mais");
        // só as deste jogador: as das arenas do lado, disparadas no mesmo tique, ainda nem andaram
        level.getEntitiesOfClass(RailgunShot.class, new AABB(player.blockPosition()).inflate(40), shot -> shot.getOwner() == player)
                .forEach(shot -> shot.discard());
        helper.assertTrue(ChargingStationBlockEntity.chargeable(railgun), "a estação de carga aceita o canhão");
        helper.succeed();
    }

    /**
     * Os dissipadores cortam a carga para 20 tiques (e o zumbido passa a ser o rápido); a luneta deixa mirar de perto. As
     * melhorias do revólver não entram no canhão.
     */
    @GameTest
    public void theUpgradesFitTheRailgun(GameTestHelper helper) {
        ItemStack plain = charged();
        ItemStack fast = upgraded(helper, ToolUpgradeItem.Kind.RAILGUN_CAPACITORS, ToolUpgradeItem.Kind.RAILGUN_SCOPE);
        helper.assertValueEqual(RailgunItem.chargeTime(fast), 20, "com os dissipadores, 1 segundo");
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        helper.assertTrue(!SWItems.RAILGUN.get().canZoom(plain, player) && SWItems.RAILGUN.get().canZoom(fast, player), "a luneta mira");
        ItemStack bayonet = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.REVOLVER_BAYONET).get());
        ItemStack capacitors = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.RAILGUN_CAPACITORS).get());
        helper.assertTrue(!((ToolUpgrade) bayonet.getItem()).upgradeTypes(bayonet).contains(RailgunItem.TYPE), "a baioneta não serve");
        helper.assertTrue(((ToolUpgrade) capacitors.getItem()).upgradeTypes(capacitors).contains(RailgunItem.TYPE), "os dissipadores servem");
        helper.assertValueEqual(capacitors.getMaxStackSize(), 1, "um de cada vez");
        helper.succeed();
    }

    /**
     * A munição, na ordem do IE: a outra mão primeiro (casa 0); sem ela, o inventário (casa 2 em diante). A casa achada
     * fica guardada; a rodinha passa à próxima com munição e dá a volta. Só o que o canhão dispara conta.
     */
    @GameTest
    public void theAmmoSearchFollowsTheIE(GameTestHelper helper) {
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        ItemStack railgun = charged();
        player.setItemInHand(InteractionHand.MAIN_HAND, railgun);
        player.getInventory().setItem(3, rod("steel", 4));
        player.getInventory().setItem(10, rod("iron", 4));
        ItemStack found = RailgunItem.findAmmo(railgun, player);
        helper.assertTrue(found.is(SWItems.STICKS.get("steel").get()), "a primeira do inventário");
        helper.assertValueEqual(railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get()), 5, "casa 2 + 3");
        SWItems.RAILGUN.get().onScrollwheel(railgun, player, true);
        helper.assertValueEqual(railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get()), 12, "a rodinha passa à vareta de ferro");
        helper.assertTrue(RailgunItem.findAmmo(railgun, player).is(SWItems.STICKS.get("iron").get()), "e ela é a da vez");
        SWItems.RAILGUN.get().onScrollwheel(railgun, player, true);
        helper.assertValueEqual(railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get()), 5, "e dá a volta");
        SWItems.RAILGUN.get().onScrollwheel(railgun, player, false);
        helper.assertValueEqual(railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get()), 12, "para trás também");
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SWItems.GRAPHITE_ELECTRODE.get()));
        player.getInventory().setItem(3, ItemStack.EMPTY);
        player.getInventory().setItem(10, ItemStack.EMPTY);
        helper.assertTrue(RailgunItem.findAmmo(railgun, player).is(SWItems.GRAPHITE_ELECTRODE.get()), "a outra mão");
        helper.assertValueEqual(railgun.get(SWComponents.RAILGUN_AMMO_SLOT.get()), 0, "casa 0");
        List<ItemStack> ammo = List.of(rod("iron", 1), rod("aluminum", 1), rod("steel", 1), rod("netherite", 1),
                new ItemStack(SWItems.GRAPHITE_ELECTRODE.get()), new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.BREEZE_ROD),
                new ItemStack(Items.END_ROD), new ItemStack(SWItems.SAWBLADE.get()), new ItemStack(Items.TRIDENT), new ItemStack(Items.ENDER_PEARL));
        List<String> missing = new ArrayList<>();
        for (ItemStack stack : ammo) if (!RailgunItem.isAmmo(stack)) missing.add(stack.getItem().toString());
        helper.assertTrue(missing.isEmpty(), "munição que o canhão não reconhece: " + missing);
        helper.assertTrue(!RailgunItem.isAmmo(new ItemStack(Items.STICK)) && !RailgunItem.isAmmo(rod("treated", 1)), "graveto não é munição");
        helper.succeed();
    }

    /**
     * Cada vareta fere o que o IE diz: ferro 16, aço 24, eletrodo de grafite 30. O tipo de dano é o do canhão, que
     * atravessa a armadura e é de projétil; o da torreta só é de projétil.
     */
    @GameTest
    public void eachRodHitsAsTheIE(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        wall(helper, 6);
        List<ItemStack> ammo = List.of(rod("iron", 1), rod("steel", 1), new ItemStack(SWItems.GRAPHITE_ELECTRODE.get()));
        float[] expected = {84.0F, 76.0F, 70.0F};
        List<Zombie> zombies = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            int x = 1 + 3 * i;
            if (x > 7) x = 7;
            ServerPlayer player = player(helper, new BlockPos(x, 1, 0));
            Zombie zombie = target(helper, new BlockPos(x, 1, 3));
            zombies.add(zombie);
            aim(helper, player, new Vec3(x + 0.5, 2.0, 3.5));
            RailgunItem.fireProjectile(charged(), level, player, ammo.get(i).copy());
        }
        helper.assertTrue(tagged(level, RailgunItem.DAMAGE, DamageTypeTags.BYPASSES_ARMOR) && tagged(level, RailgunItem.DAMAGE, DamageTypeTags.IS_PROJECTILE),
                "o do canhão atravessa a armadura e é de projétil");
        helper.assertTrue(!tagged(level, RailgunItem.DAMAGE_TURRET, DamageTypeTags.BYPASSES_ARMOR)
                && tagged(level, RailgunItem.DAMAGE_TURRET, DamageTypeTags.IS_PROJECTILE), "o da torreta só é de projétil");
        helper.succeedWhen(() -> {
            for (int i = 0; i < 3; i++) helper.assertValueEqual(zombies.get(i).getHealth(), expected[i], "vida depois da vareta " + i);
        });
    }

    /** A vareta de blaze põe 5 segundos de fogo e fere 10; no bloco, sempre se parte. */
    @GameTest
    public void theBlazeRodBurnsAndBreaks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        wall(helper, 6);
        ServerPlayer shooter = player(helper, new BlockPos(1, 1, 0));
        Zombie zombie = target(helper, new BlockPos(1, 1, 3));
        aim(helper, shooter, new Vec3(1.5, 2.0, 3.5));
        RailgunItem.fireProjectile(charged(), level, shooter, new ItemStack(Items.BLAZE_ROD));
        ServerPlayer walled = player(helper, new BlockPos(5, 1, 0));
        aim(helper, walled, new Vec3(5.5, 2.0, 6.0));
        RailgunItem.fireProjectile(charged(), level, walled, new ItemStack(Items.BLAZE_ROD));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(zombie.getHealth(), 90.0F, "a vareta de blaze fere 10");
            helper.assertTrue(zombie.getRemainingFireTicks() > 0, "e põe fogo");
            helper.assertTrue(level.getEntitiesOfClass(RailgunShot.class, new AABB(helper.absolutePos(new BlockPos(0, 0, 0))).inflate(10)).isEmpty(),
                    "a que bateu na parede se partiu");
        });
    }

    /**
     * O disco de serra fere 12 e atravessa: numa fila de quatro, fere os quatro e crava na parede, com a lâmina gasta de
     * cinco acertos (5% cada); numa fila de cinco, fere os cinco e some.
     */
    @GameTest
    public void theSawbladePiercesAndWears(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        wall(helper, 7);
        List<Zombie> four = new ArrayList<>();
        List<Zombie> five = new ArrayList<>();
        for (int z = 2; z <= 5; z++) four.add(target(helper, new BlockPos(1, 1, z)));
        for (int z = 2; z <= 6; z++) five.add(target(helper, new BlockPos(5, 1, z)));
        ServerPlayer first = player(helper, new BlockPos(1, 1, 0));
        first.getAbilities().instabuild = false;
        aim(helper, first, new Vec3(1.5, 1.6, 7.0));
        RailgunItem.fireProjectile(charged(), level, first, new ItemStack(SWItems.SAWBLADE.get()));
        ServerPlayer second = player(helper, new BlockPos(5, 1, 0));
        second.getAbilities().instabuild = false;
        aim(helper, second, new Vec3(5.5, 1.6, 7.0));
        RailgunItem.fireProjectile(charged(), level, second, new ItemStack(SWItems.SAWBLADE.get()));
        helper.succeedWhen(() -> {
            for (Zombie zombie : four) helper.assertValueEqual(zombie.getHealth(), 88.0F, "o disco fere 12 em cada um da fila de quatro");
            for (Zombie zombie : five) helper.assertValueEqual(zombie.getHealth(), 88.0F, "e em cada um da fila de cinco");
            AABB lane1 = helper.absoluteAABB(new AABB(0, 0, 0, 3, 6, 8));
            AABB lane2 = helper.absoluteAABB(new AABB(4, 0, 0, 8, 6, 8));
            List<SawbladeShot> stuck = level.getEntitiesOfClass(SawbladeShot.class, lane1);
            helper.assertTrue(stuck.size() == 1 && helper.relativeVec(stuck.getFirst().position()).z() > 6.5, "o da fila de quatro crava na parede");
            ItemStack blade = stuck.getFirst().ammo();
            helper.assertValueEqual(blade.getDamageValue(), 5 * Math.round(blade.getMaxDamage() * 0.05F), "a lâmina gasta de cinco acertos");
            helper.assertTrue(level.getEntitiesOfClass(SawbladeShot.class, lane2).isEmpty(), "o da fila de cinco some no quinto");
            helper.assertTrue(tagged(level, SawbladeShot.DAMAGE, DamageTypeTags.BYPASSES_ARMOR), "o disco atravessa a armadura");
        });
    }

    /**
     * A vareta do End atordoa o enderman por 10 segundos, e ele não se teleporta para fugir. Como no IE, o tipo de dano é
     * de projétil, e o enderman não leva dano de projétil: a vareta não o fere. A conta dela (o dobro no enderman) e a da
     * vareta de breeze (o dobro no breeze, e sempre se parte) ficam na munição.
     */
    @GameTest
    public void theEndRodStunsTheEnderman(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        wall(helper, 6);
        ServerPlayer player = player(helper, new BlockPos(3, 1, 0));
        Enderman enderman = helper.spawn(EntityTypes.ENDERMAN, new BlockPos(3, 1, 3));
        enderman.setNoAi(true);
        Vec3 home = enderman.position();
        aim(helper, player, new Vec3(3.5, 2.5, 3.5));
        RailgunItem.fireProjectile(charged(), level, player, new ItemStack(Items.END_ROD));
        RailgunProjectile endRod = RailgunProjectiles.get(new ItemStack(Items.END_ROD));
        RailgunProjectile breezeRod = RailgunProjectiles.get(new ItemStack(Items.BREEZE_ROD));
        Breeze breeze = helper.spawn(EntityTypes.BREEZE, new BlockPos(6, 1, 1));
        breeze.setNoAi(true);
        helper.assertValueEqual(endRod.damage(level, enderman, null, player), 20.0, "o dobro no enderman");
        helper.assertValueEqual(breezeRod.damage(level, breeze, null, player), 32.0, "o dobro no breeze");
        helper.assertValueEqual(breezeRod.breakChance(null, new ItemStack(Items.BREEZE_ROD)), 1.0, "a de breeze sempre se parte");
        helper.succeedWhen(() -> {
            helper.assertTrue(enderman.hasEffect(SWEffects.stunned()), "o enderman fica atordoado");
            helper.assertTrue(enderman.position().distanceTo(home) < 1.0, "e não se teleporta");
            helper.assertValueEqual(enderman.getHealth(), enderman.getMaxHealth(), "e não leva dano");
        });
    }

    /**
     * O tridente sai como tridente, gastando 1 de durabilidade, e se apanha de volta; no criativo não se gasta nem se
     * apanha. A pérola sai como pérola.
     */
    @GameTest
    public void theOddAmmoFliesAsItself(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        wall(helper, 7);
        ServerPlayer player = player(helper, new BlockPos(3, 1, 1));
        aim(helper, player, new Vec3(3.5, 2.0, 7.0));
        ItemStack creative = new ItemStack(Items.TRIDENT);
        var first = RailgunItem.fireProjectile(charged(), level, player, creative);
        helper.assertTrue(first instanceof ThrownTrident thrown && thrown.pickup == AbstractArrow.Pickup.CREATIVE_ONLY,
                "no criativo, sai um tridente que não se apanha");
        helper.assertValueEqual(creative.getDamageValue(), 0, "e não se gasta");
        player.getAbilities().instabuild = false;
        ItemStack survival = new ItemStack(Items.TRIDENT);
        var second = RailgunItem.fireProjectile(charged(), level, player, survival);
        helper.assertTrue(second instanceof ThrownTrident thrown && thrown.pickup == AbstractArrow.Pickup.ALLOWED, "fora dele, se apanha");
        helper.assertValueEqual(survival.getDamageValue(), 1, "e perde 1 de durabilidade");
        var pearl = RailgunItem.fireProjectile(charged(), level, player, new ItemStack(Items.ENDER_PEARL));
        helper.assertTrue(pearl instanceof ThrownEnderpearl, "a pérola sai como pérola");
        pearl.discard();
        first.discard();
        second.discard();
        helper.succeed();
    }
}
