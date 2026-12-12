package net.industrialnexus.steelworks.test;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.item.RobotWolfItem;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8r: o lobo autômato. O item põe um lobo da variante «robot», domado, sentado, com 50 de vida e 6 de ataque;
 * comida e ovo não fazem nada nele; martelo e chapa o consertam; a variante nunca nasce sozinha; e o cofre das câmaras
 * do desafio às vezes dá a planta dos autômatos, que faz o lobo.
 */
public class RobotWolfGameTest {
    private static final GameProfile MECHANIC = new GameProfile(UUID.fromString("0b6f1d2e-7c3a-4e58-9f61-2a4d8c5e7b90"), "Mecanico");

    private static Holder<WolfVariant> robotVariant(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.WOLF_VARIANT).getOrThrow(RobotWolfItem.VARIANT);
    }

    /** Um lobo parado na arena, domado por {@code owner}; o autômato com a vida e o ataque que o item dá. */
    private static Wolf wolf(GameTestHelper helper, Player owner, boolean robot, BlockPos rel) {
        Wolf wolf = EntityTypes.WOLF.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(wolf != null, "deveria criar o lobo");
        wolf.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(rel)));
        wolf.setNoAi(true);
        if (robot) wolf.setComponent(DataComponents.WOLF_VARIANT, robotVariant(helper));
        wolf.tame(owner);
        if (robot) {
            wolf.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50.0);
            wolf.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(6.0);
            wolf.setHealth(50.0F);
        }
        helper.getLevel().addFreshEntity(wolf);
        return wolf;
    }

    private static List<Wolf> wolvesNear(GameTestHelper helper, BlockPos rel) {
        return helper.getLevel().getEntitiesOfClass(Wolf.class, new AABB(helper.absolutePos(rel)).inflate(2.0));
    }

    @GameTest(maxTicks = 1)
    public void itemDeploysASittingRobot(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos floor = new BlockPos(3, 1, 3);
        helper.setBlock(floor, Blocks.STONE);
        BlockPos abs = helper.absolutePos(floor);
        ItemStack stack = new ItemStack(SWItems.ROBOT_WOLF.get());
        helper.assertValueEqual(stack.getMaxStackSize(), 1, "o lobo não empilha");
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false);
        InteractionResult result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result instanceof InteractionResult.Success success && success.swingSource() == InteractionResult.SwingSource.NONE,
                "no servidor, sem balançar o braço (o CONSUME do IE): " + result);
        helper.assertTrue(stack.isEmpty(), "o item se gasta (mesmo no criativo, como no IE)");

        List<Wolf> wolves = wolvesNear(helper, floor.above()).stream().filter(w -> player.equals(w.getOwner())).toList();
        helper.assertValueEqual(wolves.size(), 1, "um lobo de dono certo");
        Wolf wolf = wolves.get(0);
        helper.assertTrue(wolf.blockPosition().equals(abs.above()), "nasce em cima do bloco clicado: " + wolf.blockPosition());
        helper.assertTrue(RobotWolfItem.isRobot(wolf), "é da variante robot");
        helper.assertTrue(wolf.isTame() && wolf.isOrderedToSit(), "domado e sentado");
        helper.assertValueEqual(wolf.getAttributeBaseValue(Attributes.MAX_HEALTH), 50.0, "vida máxima");
        helper.assertValueEqual(wolf.getHealth(), 50.0F, "vida cheia");
        helper.assertValueEqual(wolf.getAttributeBaseValue(Attributes.ATTACK_DAMAGE), 6.0, "ataque");
        helper.succeed();
    }

    @GameTest(maxTicks = 1)
    public void foodAndEggDoNothing(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Wolf robot = wolf(helper, player, true, new BlockPos(2, 1, 2));
        Wolf organic = wolf(helper, player, false, new BlockPos(5, 1, 5));
        robot.setHealth(20.0F);
        organic.setHealth(20.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BEEF));
        helper.assertTrue(robot.interact(player, InteractionHand.MAIN_HAND, robot.position()).consumesAction(), "a carne para no autômato");
        helper.assertValueEqual(robot.getHealth(), 20.0F, "o autômato não come");
        organic.interact(player, InteractionHand.MAIN_HAND, organic.position());
        helper.assertTrue(organic.getHealth() > 20.0F, "o lobo comum come (é a mesma carne): " + organic.getHealth());

        int before = wolvesNear(helper, new BlockPos(2, 1, 2)).size();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOLF_SPAWN_EGG));
        helper.assertTrue(robot.interact(player, InteractionHand.MAIN_HAND, robot.position()).consumesAction(), "o ovo para no autômato");
        helper.assertValueEqual(wolvesNear(helper, new BlockPos(2, 1, 2)).size(), before, "o ovo não faz filhote");

        // o corante segue o caminho de sempre: a coleira muda de cor
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.red()));
        robot.interact(player, InteractionHand.MAIN_HAND, robot.position());
        helper.assertTrue(robot.getCollarColor() == net.minecraft.world.item.DyeColor.RED, "a coleira tingida: " + robot.getCollarColor());
        helper.succeed();
    }

    @GameTest(maxTicks = 1)
    public void hammerAndPlateRepair(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FakePlayer mechanic = FakePlayer.get(level, MECHANIC);
        mechanic.setPos(helper.absoluteVec(new Vec3(4.5, 1, 4.5)));
        Wolf robot = wolf(helper, mechanic, true, new BlockPos(2, 1, 2));
        robot.setHealth(20.0F);
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        ItemStack plates = new ItemStack(BuiltInRegistries.ITEM.getValue(Steelworks.id("plate_steel")), 3);
        helper.assertTrue(plates.is(RobotWolfItem.REPAIRS_AUTOMATON), "a chapa de aço conserta autômato");

        mechanic.setItemSlot(EquipmentSlot.MAINHAND, hammer);
        mechanic.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        robot.interact(mechanic, InteractionHand.MAIN_HAND, robot.position());
        helper.assertValueEqual(robot.getHealth(), 20.0F, "só o martelo não conserta");

        mechanic.setItemSlot(EquipmentSlot.OFFHAND, plates);
        helper.assertTrue(robot.interact(mechanic, InteractionHand.MAIN_HAND, robot.position()).consumesAction(), "martelo e chapa");
        helper.assertValueEqual(robot.getHealth(), 36.0F, "16 de vida por chapa");
        helper.assertValueEqual(mechanic.getOffhandItem().getCount(), 2, "gasta uma chapa");
        helper.assertValueEqual(mechanic.getMainHandItem().getDamageValue(), 1, "e um ponto do martelo");

        // trocadas as mãos, também serve; e não passa da vida máxima
        mechanic.setItemSlot(EquipmentSlot.MAINHAND, mechanic.getOffhandItem());
        mechanic.setItemSlot(EquipmentSlot.OFFHAND, hammer);
        helper.assertTrue(robot.interact(mechanic, InteractionHand.MAIN_HAND, robot.position()).consumesAction(), "chapa e martelo");
        helper.assertValueEqual(robot.getHealth(), 50.0F, "até a vida máxima");
        helper.assertValueEqual(mechanic.getMainHandItem().getCount(), 1, "outra chapa");
        helper.assertValueEqual(hammer.getDamageValue(), 2, "outro ponto do martelo");

        // inteiro, não gasta nada
        robot.interact(mechanic, InteractionHand.MAIN_HAND, robot.position());
        helper.assertValueEqual(mechanic.getMainHandItem().getCount(), 1, "inteiro, a chapa fica");
        helper.assertValueEqual(hammer.getDamageValue(), 2, "inteiro, o martelo fica");
        mechanic.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        mechanic.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        helper.succeed();
    }

    @GameTest(maxTicks = 1)
    public void variantNeverSpawnsAlone(GameTestHelper helper) {
        WolfVariant variant = robotVariant(helper).value();
        helper.assertTrue(variant.spawnConditions().selectors().isEmpty(), "sem condições de nascimento");
        helper.assertValueEqual(variant.adultInfo().wild().id(), Steelworks.id("entity/wolf/robot"), "pele selvagem");
        helper.assertValueEqual(variant.adultInfo().tame().id(), Steelworks.id("entity/wolf/robot_tame"), "pele domada");
        helper.assertValueEqual(variant.adultInfo().angry().id(), Steelworks.id("entity/wolf/robot_angry"), "pele brava");
        helper.assertValueEqual(variant.babyInfo().wild().id(), Identifier.withDefaultNamespace("entity/wolf/wolf_baby"), "filhote comum");
        helper.succeed();
    }

    @GameTest(maxTicks = 1)
    public void vaultGivesTheBlueprint(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos vault = new BlockPos(1, 1, 1);
        helper.setBlock(vault, Blocks.VAULT);
        LootTable table = level.getServer().reloadableRegistries().getLootTable(
                ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("chests/trial_chambers/reward")));
        int atVault = rolls(level, table, Vec3.atCenterOf(helper.absolutePos(vault)), 400);
        // 6,2% de 400 é 24,8; se as tabelas chamadas por dentro ganhassem chance própria, seriam umas três vezes isso
        helper.assertTrue(atVault >= 8 && atVault <= 45, "plantas no cofre em 400 recompensas: " + atVault);
        int elsewhere = rolls(level, table, Vec3.atCenterOf(helper.absolutePos(new BlockPos(4, 1, 4))), 400);
        helper.assertValueEqual(elsewhere, 0, "longe do cofre, nenhuma planta");

        List<SWRecipes.Blueprint> recipes = SWRecipes.blueprints(RobotWolfItem.BLUEPRINT_CATEGORY);
        helper.assertValueEqual(recipes.size(), 1, "a planta dos autômatos só faz o lobo");
        helper.assertTrue(recipes.get(0).result() == SWItems.ROBOT_WOLF.get(), "o lobo: " + recipes.get(0).result());
        helper.assertTrue(BlueprintItem.CATEGORIES.contains(RobotWolfItem.BLUEPRINT_CATEGORY), "a planta está na aba");
        helper.succeed();
    }

    /** Quantas plantas dos autômatos saem em {@code times} rolagens da recompensa, com origem em {@code origin}. */
    private static int rolls(ServerLevel level, LootTable table, Vec3 origin, int times) {
        int found = 0;
        for (int i = 0; i < times; i++) {
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, origin).create(LootContextParamSets.VAULT);
            for (ItemStack stack : table.getRandomItems(params)) {
                if (stack.is(SWItems.BLUEPRINT.get()) && RobotWolfItem.BLUEPRINT_CATEGORY.equals(BlueprintItem.category(stack))) found++;
            }
        }
        return found;
    }
}
