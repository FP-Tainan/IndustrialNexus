package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.item.PlatedShieldItem;
import net.industrialnexus.steelworks.item.SWMaterials;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8k do Steelworks: o escudo de placas pesadas. Apara como o de madeira e dura 1.024; a lâmpada ofusca quem está
 * à frente e tira o alvo dos bichos; os emissores dão choque em quem bate de perto e desmancham as flechas; os dois
 * esfriam 40 tiques gastando 10 Flux por tique da carga de 3.200 que só têm com eles; e a luva traz o escudo para a mão
 * secundária e o devolve. De quebra, o inflamável também vale para o jogador.
 */
public class ShieldGameTest {
    /** Jogador de mentira que leva dano: a ligação dá-se por carregada e o criativo perde a invulnerabilidade. */
    private static ServerPlayer vulnerable(GameTestHelper helper, Vec3 feet) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.getInventory().clearContent();
        player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        return player;
    }

    /** Vira o jogador (corpo e cabeça) para o ponto do mundo. */
    private static void look(ServerPlayer player, Vec3 target) {
        Vec3 d = target.subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.snapTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        player.setYHeadRot(yaw);
    }

    /** O jogador ergue o escudo na mão secundária, olhando para {@code target}, e segura os cinco tiques do bloqueio. */
    private static ServerPlayer blocker(GameTestHelper helper, Vec3 feet, ItemStack shield, Vec3 target) {
        ServerPlayer player = vulnerable(helper, feet);
        player.setItemInHand(InteractionHand.OFF_HAND, shield);
        look(player, target);
        player.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 5; i++) player.doTick();
        look(player, target);
        helper.assertTrue(player.isBlocking(), "o jogador deveria estar aparando com o escudo");
        return player;
    }

    private static ItemStack upgraded(GameTestHelper helper, ToolUpgradeItem.Kind... kinds) {
        ItemStack stack = new ItemStack(SWItems.SHIELD.get());
        for (int i = 0; i < kinds.length; i++) ToolContents.set(stack, i, new ItemStack(SWItems.TOOL_UPGRADES.get(kinds[i]).get()));
        SWItems.SHIELD.get().recalculateUpgrades(stack, helper.getLevel());
        return stack;
    }

    private static Zombie zombie(GameTestHelper helper, Vec3 feet) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) zombie.setItemSlot(slot, ItemStack.EMPTY);
        zombie.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        zombie.setDeltaMovement(Vec3.ZERO);
        return zombie;
    }

    private static int cooldown(ServerPlayer player, String effect) {
        return PlatedShieldItem.cooldown(player.getOffhandItem(), effect);
    }

    /**
     * O escudo: 1.024 de durabilidade, conserto com aço, a pose de aparar, a etiqueta {@code c:tools/shield}. Aparado
     * pela frente, o golpe não fere e gasta o escudo; pelas costas, fere.
     */
    @GameTest
    public void theShieldBlocksLikeTheWoodenOne(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack shield = new ItemStack(SWItems.SHIELD.get());
        helper.assertValueEqual(shield.getMaxDamage(), 1024, "durabilidade");
        Item steel = BuiltInRegistries.ITEM.getTagOrEmpty(SWMaterials.STEEL_INGOTS).iterator().next().value();
        helper.assertTrue(shield.isValidRepairItem(new ItemStack(steel)), "conserta-se com aço");
        helper.assertFalse(shield.isValidRepairItem(new ItemStack(Items.OAK_PLANKS)), "não se conserta com tábua");
        helper.assertTrue(shield.has(DataComponents.BLOCKS_ATTACKS), "apara");
        helper.assertTrue(shield.getUseAnimation() == ItemUseAnimation.BLOCK, "a pose de aparar");
        helper.assertTrue(shield.is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "tools/shield"))), "c:tools/shield");
        helper.assertValueEqual(SWItems.SHIELD.get().energyCapacity(shield), 0L, "sem melhoria, sem carga");

        Vec3 feet = helper.absoluteVec(new Vec3(2.5, 1.0, 2.5));
        Vec3 front = helper.absoluteVec(new Vec3(2.5, 1.0, 4.0));
        Zombie attacker = zombie(helper, front);
        ServerPlayer player = blocker(helper, feet, shield, attacker.getEyePosition());
        player.hurtServer(level, level.damageSources().mobAttack(attacker), 6.0F);
        helper.assertValueEqual(player.getHealth(), 20.0F, "aparado pela frente, não fere");
        helper.assertTrue(player.getOffhandItem().getDamageValue() > 0, "aparar gasta o escudo");

        Vec3 feet2 = helper.absoluteVec(new Vec3(5.5, 1.0, 2.5));
        Zombie behind = zombie(helper, helper.absoluteVec(new Vec3(5.5, 1.0, 1.0)));
        ServerPlayer turned = blocker(helper, feet2, upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH),
                helper.absoluteVec(new Vec3(5.5, 2.6, 6.0)));
        turned.hurtServer(level, level.damageSources().mobAttack(behind), 6.0F);
        helper.assertTrue(turned.getHealth() < 20.0F, "pelas costas, fere: " + turned.getHealth());
        helper.assertValueEqual(cooldown(turned, ToolUpgrades.FLASH), 0, "pelas costas, a lâmpada não acende");
        helper.assertFalse(behind.hasEffect(SWEffects.flashed()), "quem bateu pelas costas não fica ofuscado");
        helper.succeed();
    }

    /**
     * A lâmpada: o golpe aparado ofusca quem está no cone à frente (100 tiques, nível II, 30% mais lento) e tira o alvo
     * dele; quem está atrás e o próprio jogador, não. Depois esfria 40 tiques. Golpe de menos de 3 não a acende.
     */
    @GameTest
    public void theFlashBlindsWhoIsInFront(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 feet = helper.absoluteVec(new Vec3(3.5, 1.0, 2.5));
        Zombie front = zombie(helper, helper.absoluteVec(new Vec3(3.5, 1.0, 4.0)));
        Zombie far = zombie(helper, helper.absoluteVec(new Vec3(3.5, 1.0, 6.5)));
        Zombie behind = zombie(helper, helper.absoluteVec(new Vec3(3.5, 1.0, 0.5)));
        front.setTarget(behind);
        helper.assertTrue(front.getTargetUnchecked() == behind, "o zumbi da frente mira no de trás");
        ServerPlayer player = blocker(helper, feet, upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH), front.getEyePosition());

        // golpe fraco: nada
        helper.assertFalse(PlatedShieldItem.onAttacked(player, level.damageSources().mobAttack(front), 2.9F), "fraco, não zera");
        helper.assertValueEqual(cooldown(player, ToolUpgrades.FLASH), 0, "golpe de menos de 3 não acende a lâmpada");

        player.hurtServer(level, level.damageSources().mobAttack(front), 6.0F);
        MobEffectInstance flashed = front.getEffect(SWEffects.flashed());
        helper.assertTrue(flashed != null, "o da frente fica ofuscado");
        helper.assertValueEqual(flashed.getDuration(), 100, "por 100 tiques");
        helper.assertValueEqual(flashed.getAmplifier(), 1, "nível II");
        helper.assertTrue(front.getTargetUnchecked() == null, "e perde o alvo");
        AttributeModifier slow = front.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(Steelworks.id("flashed_movement"));
        helper.assertTrue(slow != null && Math.abs(slow.amount() + 0.3) < 1.0E-6 && slow.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                "ofuscado II anda 30% mais devagar (15% por nível): " + (slow == null ? null : slow.amount()));
        helper.assertTrue(far.hasEffect(SWEffects.flashed()), "a quatro blocos, ainda no cone");
        helper.assertFalse(behind.hasEffect(SWEffects.flashed()), "quem está atrás, não");
        helper.assertFalse(player.hasEffect(SWEffects.flashed()), "nem quem segura o escudo");
        helper.assertValueEqual(cooldown(player, ToolUpgrades.FLASH), PlatedShieldItem.COOLDOWN, "a lâmpada esfria 40 tiques");

        // esfriando, não acende de novo
        front.removeEffect(SWEffects.flashed());
        PlatedShieldItem.onAttacked(player, level.damageSources().mobAttack(front), 6.0F);
        helper.assertFalse(front.hasEffect(SWEffects.flashed()), "esfriando, a lâmpada não acende");

        // o cone: 45° para cada lado, a partir de um bloco atrás do jogador, até nove blocos
        Vec3 dir = new Vec3(0, 0, 1);
        double radius = Math.tan(1.57079F / 2.0F) * 9.0;
        helper.assertTrue(PlatedShieldItem.isPointInCone(dir, radius, 9.0, 0.5F, new Vec3(0, 0, 5)), "no eixo");
        helper.assertTrue(PlatedShieldItem.isPointInCone(dir, radius, 9.0, 0.5F, new Vec3(3.9, 0, 4)), "dentro dos 45°");
        helper.assertFalse(PlatedShieldItem.isPointInCone(dir, radius, 9.0, 0.5F, new Vec3(4.1, 0, 4)), "fora dos 45°");
        helper.assertFalse(PlatedShieldItem.isPointInCone(dir, radius, 9.0, 0.5F, new Vec3(0, 0, 9.5)), "longe demais");
        helper.assertFalse(PlatedShieldItem.isPointInCone(dir, radius, 9.0, 0.5F, new Vec3(0, 0, 0.4)), "perto demais da ponta");
        helper.succeed();
    }

    /**
     * Os emissores: quem bate a menos de dois blocos leva 1 de choque da bobina; a flecha aparada some e não fere. Cada
     * vez, 40 tiques de espera. Quem bate de longe com a mão não leva nada e não gasta a recarga.
     */
    @GameTest
    public void theShockZapsAndVaporizes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie close = zombie(helper, helper.absoluteVec(new Vec3(1.5, 1.0, 4.0)));
        ServerPlayer player = blocker(helper, helper.absoluteVec(new Vec3(1.5, 1.0, 2.5)),
                upgraded(helper, ToolUpgradeItem.Kind.SHIELD_SHOCK), close.getEyePosition());
        float before = close.getHealth();
        player.hurtServer(level, level.damageSources().mobAttack(close), 6.0F);
        helper.assertValueEqual(close.getHealth(), before - 1.0F, "quem bate de perto leva 1 de choque");
        helper.assertValueEqual(cooldown(player, ToolUpgrades.SHOCK), PlatedShieldItem.COOLDOWN, "o choque esfria 40 tiques");
        helper.assertValueEqual(player.getHealth(), 20.0F, "e o golpe foi aparado");

        // de longe (a mão de um bicho a três blocos): nada
        Zombie distant = zombie(helper, helper.absoluteVec(new Vec3(4.5, 1.0, 5.5)));
        ServerPlayer other = blocker(helper, helper.absoluteVec(new Vec3(4.5, 1.0, 2.5)),
                upgraded(helper, ToolUpgradeItem.Kind.SHIELD_SHOCK), distant.getEyePosition());
        float distantBefore = distant.getHealth();
        other.hurtServer(level, level.damageSources().mobAttack(distant), 6.0F);
        helper.assertValueEqual(distant.getHealth(), distantBefore, "de longe, sem choque");
        helper.assertValueEqual(cooldown(other, ToolUpgrades.SHOCK), 0, "e sem recarga");

        // a flecha: some, e o golpe vai a zero
        Zombie archer = zombie(helper, helper.absoluteVec(new Vec3(6.5, 1.0, 6.5)));
        AbstractArrow arrow = helper.spawn(EntityTypes.ARROW, new Vec3(6.5, 2.0, 4.5));
        arrow.setNoGravity(true);
        arrow.setDeltaMovement(Vec3.ZERO);
        ServerPlayer target = blocker(helper, helper.absoluteVec(new Vec3(6.5, 1.0, 2.5)),
                upgraded(helper, ToolUpgradeItem.Kind.SHIELD_SHOCK), arrow.position());
        DamageSource shot = level.damageSources().arrow(arrow, archer);
        helper.assertTrue(PlatedShieldItem.canBlockDamageSource(target, shot), "a flecha vem da frente");
        target.hurtServer(level, shot, 6.0F);
        helper.assertTrue(arrow.isRemoved(), "a flecha some no choque");
        helper.assertValueEqual(target.getHealth(), 20.0F, "e não fere");
        helper.assertValueEqual(cooldown(target, ToolUpgrades.SHOCK), PlatedShieldItem.COOLDOWN, "o choque esfria");
        helper.succeed();
    }

    /**
     * A carga: 3.200 Flux com a lâmpada ou os emissores, nada só com a luva. Fora da mão, ou na mão sem aparar, cada
     * tique de recarga gasta 10 Flux; sem carga, ou aparando, a recarga fica parada.
     */
    @GameTest
    public void theUpgradesNeedPower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlatedShieldItem item = SWItems.SHIELD.get();
        helper.assertValueEqual(item.energyCapacity(upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH)), Voltages.energy(3_200), "com a lâmpada");
        helper.assertValueEqual(item.energyCapacity(upgraded(helper, ToolUpgradeItem.Kind.SHIELD_SHOCK)), Voltages.energy(3_200), "com os emissores");
        helper.assertValueEqual(item.energyCapacity(upgraded(helper, ToolUpgradeItem.Kind.SHIELD_MAGNET)), 0L, "só com a luva, nada");

        ServerPlayer idle = vulnerable(helper, helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        ItemStack shield = upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH, ToolUpgradeItem.Kind.SHIELD_SHOCK);
        shield.set(net.industrialnexus.steelworks.registry.SWComponents.TOOL_UPGRADES.get(), UpgradeableTool.upgrades(shield)
                .set(ToolUpgrades.FLASH, 40.0F).set(ToolUpgrades.SHOCK, 3.0F));
        EnergyItems.setStored(shield, Voltages.energy(1_000));
        item.inventoryTick(shield, level, idle, null);
        helper.assertValueEqual(PlatedShieldItem.cooldown(shield, ToolUpgrades.FLASH), 39, "a lâmpada esfria um tique");
        helper.assertValueEqual(PlatedShieldItem.cooldown(shield, ToolUpgrades.SHOCK), 2, "os emissores também");
        helper.assertValueEqual(EnergyItems.getStored(shield), Voltages.energy(980), "10 Flux cada");

        EnergyItems.setStored(shield, Voltages.energy(15));
        item.inventoryTick(shield, level, idle, null);
        helper.assertValueEqual(EnergyItems.getStored(shield), Voltages.energy(5), "a lâmpada gasta o que dá");
        helper.assertValueEqual(PlatedShieldItem.cooldown(shield, ToolUpgrades.FLASH), 38, "e esfria");
        helper.assertValueEqual(PlatedShieldItem.cooldown(shield, ToolUpgrades.SHOCK), 2, "sem 10 Flux, os emissores param");

        // aparando: a recarga e a carga postas depois de erguer o escudo, que os tiques de antes já esfriam
        ServerPlayer guard = blocker(helper, helper.absoluteVec(new Vec3(5.5, 1.0, 1.5)),
                upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH, ToolUpgradeItem.Kind.SHIELD_SHOCK), helper.absoluteVec(new Vec3(5.5, 2.6, 5.5)));
        ItemStack held = guard.getOffhandItem();
        held.set(net.industrialnexus.steelworks.registry.SWComponents.TOOL_UPGRADES.get(), UpgradeableTool.upgrades(held)
                .set(ToolUpgrades.FLASH, 38.0F).set(ToolUpgrades.SHOCK, 2.0F));
        EnergyItems.setStored(held, Voltages.energy(1_000));
        item.inventoryTick(held, level, guard, EquipmentSlot.OFFHAND);
        helper.assertValueEqual(PlatedShieldItem.cooldown(held, ToolUpgrades.FLASH), 38, "aparando, não esfria");
        helper.assertValueEqual(EnergyItems.getStored(held), Voltages.energy(1_000), "nem gasta");
        helper.succeed();
    }

    /**
     * A luva: com uma casa, o escudo dela vai para a mão secundária e o que estava lá vai para a casa; com -1, volta.
     * Escudo sem luva não vem.
     */
    @GameTest
    public void theMagneticGloveFetchesTheShield(GameTestHelper helper) {
        ServerPlayer player = vulnerable(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        var items = player.getInventory().getNonEquipmentItems();
        ItemStack gloved = upgraded(helper, ToolUpgradeItem.Kind.SHIELD_MAGNET);
        items.set(5, gloved);
        items.set(6, new ItemStack(SWItems.SHIELD.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH, 7));
        helper.assertValueEqual(PlatedShieldItem.prevSlot(gloved), -1, "sem casa guardada");

        PlatedShieldItem.magnetEquip(player, 6);
        helper.assertTrue(player.getOffhandItem().is(Items.TORCH), "o escudo sem luva não vem");

        PlatedShieldItem.magnetEquip(player, 5);
        helper.assertTrue(player.getOffhandItem().getItem() instanceof PlatedShieldItem, "o escudo vem para a mão secundária");
        helper.assertTrue(items.get(5).is(Items.TORCH) && items.get(5).getCount() == 7, "as tochas vão para a casa dele");
        helper.assertValueEqual(PlatedShieldItem.prevSlot(player.getOffhandItem()), 5, "e guarda a casa");

        PlatedShieldItem.magnetEquip(player, -1);
        helper.assertTrue(player.getOffhandItem().is(Items.TORCH), "as tochas voltam para a mão");
        helper.assertTrue(PlatedShieldItem.hasMagnet(items.get(5)), "o escudo volta para a casa");
        helper.assertValueEqual(PlatedShieldItem.prevSlot(items.get(5)), -1, "e esquece a casa");
        helper.succeed();
    }

    /** As três melhorias são só do escudo, que leva duas na prancheta. */
    @GameTest
    public void theUpgradesOfTheShield(GameTestHelper helper) {
        for (ToolUpgradeItem.Kind kind : List.of(ToolUpgradeItem.Kind.SHIELD_FLASH, ToolUpgradeItem.Kind.SHIELD_SHOCK,
                ToolUpgradeItem.Kind.SHIELD_MAGNET)) {
            ItemStack upgrade = new ItemStack(SWItems.TOOL_UPGRADES.get(kind).get());
            List<String> types = List.copyOf(((ToolUpgrade) upgrade.getItem()).upgradeTypes(upgrade));
            helper.assertTrue(types.equals(List.of(PlatedShieldItem.TYPE)), kind + " é só do escudo: " + types);
        }
        ItemStack both = upgraded(helper, ToolUpgradeItem.Kind.SHIELD_FLASH, ToolUpgradeItem.Kind.SHIELD_MAGNET);
        ToolUpgrades upgrades = UpgradeableTool.upgrades(both);
        helper.assertTrue(upgrades.has(ToolUpgrades.FLASH) && upgrades.has(ToolUpgrades.MAGNET) && !upgrades.has(ToolUpgrades.SHOCK),
                "lâmpada e luva juntas");
        helper.assertValueEqual(SWItems.SHIELD.get().toolSlots(), 2, "duas casas");
        helper.assertValueEqual(SWItems.SHIELD.get().workbenchSlots(both).size(), 2, "duas casas na prancheta");
        helper.succeed();
    }

    /** O jogador tem o próprio {@code actuallyHurt}: o inflamável também aumenta o fogo nele (4 viram 6). */
    @GameTest
    public void theWeaknessesAlsoHitPlayers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer plain = vulnerable(helper, helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        plain.hurtServer(level, level.damageSources().inFire(), 4.0F);
        helper.assertValueEqual(plain.getHealth(), 16.0F, "sem marca, 4 de fogo");
        ServerPlayer flammable = vulnerable(helper, helper.absoluteVec(new Vec3(4.5, 1.0, 1.5)));
        flammable.addEffect(new MobEffectInstance(SWEffects.flammable(), 140, 0));
        flammable.hurtServer(level, level.damageSources().inFire(), 4.0F);
        helper.assertValueEqual(flammable.getHealth(), 14.0F, "inflamável I: 6 de fogo");
        helper.succeed();
    }
}
