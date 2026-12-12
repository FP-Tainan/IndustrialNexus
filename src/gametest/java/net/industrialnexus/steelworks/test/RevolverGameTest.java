package net.industrialnexus.steelworks.test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.RevolverPerk;
import net.industrialnexus.steelworks.item.RevolverPerks;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.menu.RevolverMenu;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.network.ScrollwheelPayload;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8f do Steelworks: o revólver ({@code RevolverItem}) e o cartucho Casull. O tiro tira 10 de vida, deixa a
 * cápsula e gira o tambor; sem cartucho só estala; a espera de 15 tiques; o barulho chama os monstros; agachado abre o
 * tambor (só cartuchos, um por câmara); a montagem junta as qualidades e elas valem; o nome das peças com qualidade; a
 * prancheta com duas melhorias; a rodinha gira o tambor; a prensa e a planta das balas.
 */
public class RevolverGameTest {
    private static ItemStack casull() {
        return new ItemStack(SWItems.BULLET_CASULL.get());
    }

    /** Um revólver com estes cartuchos no tambor, a partir da câmara. */
    private static ItemStack revolver(ItemStack... bullets) {
        ItemStack revolver = new ItemStack(SWItems.REVOLVER.get());
        List<ItemStack> list = new ArrayList<>(Collections.nCopies(RevolverItem.bulletCount(revolver), ItemStack.EMPTY));
        for (int i = 0; i < bullets.length; i++) list.set(i, bullets[i]);
        RevolverItem.setBullets(revolver, list, false);
        return revolver;
    }

    /** A força do golpe cheia: o jogador de mentira não passa tiques, e o revólver não atira com o braço cansado. */
    private static void rested(ServerPlayer player) {
        try {
            Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
            ticker.setAccessible(true);
            ticker.setInt(player, 1000);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** O jogador de mentira posto no nível: a espera do disparo vai por pacote, e o outro não tem conexão. */
    private static ServerPlayer shooter(GameTestHelper helper, ItemStack revolver, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, revolver);
        rested(player);
        return player;
    }

    /**
     * O Casull acerta o aldeão no peito (não na cabeça) e tira 10; a câmara fica com a cápsula vazia, que o giro leva
     * para a última casa, e o segundo cartucho vem para a mira. Fica a espera de 15 tiques e o segundo clique não atira.
     */
    @GameTest(maxTicks = 40)
    public void theCasullShotHitsForTen(GameTestHelper helper) {
        Villager target = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 5));
        target.setNoAi(true);
        ServerPlayer player = shooter(helper, revolver(casull(), casull()), new BlockPos(1, 1, 1));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target.position().add(0.0, 1.0, 0.0));
        InteractionResult result = SWItems.REVOLVER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.consumesAction(), "o tiro deveria sair: " + result);
        ItemStack held = player.getMainHandItem();
        NonNullList<ItemStack> bullets = RevolverItem.bullets(held);
        helper.assertTrue(bullets.get(0).is(SWItems.BULLET_CASULL.get()), "o segundo cartucho vem para a câmara");
        helper.assertTrue(bullets.get(7).is(SWItems.EMPTY_CASING.get()), "a cápsula vazia vai para a última casa: " + bullets);
        helper.assertTrue(player.getCooldowns().isOnCooldown(held), "a espera entre disparos");
        helper.assertValueEqual(RevolverItem.shootCooldown(held), 15, "espera de 15 tiques sem qualidade");
        helper.assertTrue(!SWItems.REVOLVER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction(),
                "durante a espera o revólver não atira");
        helper.assertTrue(RevolverItem.bullets(held).get(0).is(SWItems.BULLET_CASULL.get()), "nem gasta o cartucho");
        helper.succeedWhen(() -> {
            helper.assertValueEqual(target.getHealth(), 10.0F, "vida do aldeão depois do Casull");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(RevolverShot.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16), shot -> shot.getOwner() == player).isEmpty(),
                    "o tiro some no acerto");
        });
    }

    /** O tiro na altura dos olhos de quem é bem mais alto que largo é na cabeça; num porco nunca. */
    @GameTest
    public void theHeadshotNeedsATallTarget(GameTestHelper helper) {
        Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
        helper.assertTrue(RevolverShot.isHeadshot(villager, villager.getEyePosition()), "nos olhos do aldeão é na cabeça");
        helper.assertFalse(RevolverShot.isHeadshot(villager, villager.position().add(0.0, 1.0, 0.0)), "no peito não");
        var pig = helper.spawn(EntityTypes.PIG, new BlockPos(3, 1, 1));
        helper.assertFalse(RevolverShot.isHeadshot(pig, pig.getEyePosition()), "o porco é largo demais");
        helper.succeed();
    }

    /** Sem cartucho na câmara o cão só estala: nada sai, o tambor gira e a espera vale do mesmo jeito. */
    @GameTest
    public void anEmptyChamberOnlyClicks(GameTestHelper helper) {
        ServerPlayer player = shooter(helper, revolver(ItemStack.EMPTY, casull()), new BlockPos(1, 1, 1));
        SWItems.REVOLVER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(RevolverItem.bullets(held).get(0).is(SWItems.BULLET_CASULL.get()), "o giro traz o cartucho");
        helper.assertTrue(player.getCooldowns().isOnCooldown(held), "o estalo também espera");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(RevolverShot.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16), shot -> shot.getOwner() == player).isEmpty(),
                "sem cartucho não sai tiro");
        helper.succeed();
    }

    /**
     * O barulho do tiro é metade do padrão (0,5; com a qualidade de barulho 0,5, só 0,25) e chama os monstros num raio
     * de 64 × barulho. O jogador de mentira é criativo e nenhum bicho mira nele: quem atira aqui é um aldeão, para cima.
     */
    @GameTest
    public void theNoiseAttractsMonsters(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 1, 1));
        zombie.setNoAi(true);
        Villager shooter = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
        shooter.setNoAi(true);
        shooter.setXRot(-90.0F);
        net.industrialnexus.steelworks.item.BulletItem casull = (net.industrialnexus.steelworks.item.BulletItem) SWItems.BULLET_CASULL.get();
        float noise = RevolverItem.fireProjectile(helper.getLevel(), shooter, revolver(casull()), casull, casull());
        helper.assertValueEqual(noise, 0.5F, "barulho do revólver comum");
        ItemStack quiet = revolver(casull());
        quiet.set(SWComponents.REVOLVER_PERKS.get(), new RevolverPerks(Map.of(RevolverPerk.NOISE, 0.5)));
        RevolverItem.applyBase(quiet);
        helper.assertValueEqual(RevolverItem.fireProjectile(helper.getLevel(), shooter, quiet, casull, casull()), 0.25F, "com a qualidade de barulho");
        RevolverItem.attractEnemies(shooter, 64.0F * noise);
        helper.assertTrue(zombie.getTarget() == shooter, "o zumbi deveria mirar em quem atirou: " + zombie.getTarget());
        helper.succeed();
    }

    /**
     * Agachado abre o tambor: oito câmaras, a da mira em (29, 3) com a roda centrada; só cartucho, um por câmara, que
     * vai para dentro do revólver. A casa da barra com o revólver não se mexe.
     */
    @GameTest
    public void theCylinderTakesOnlyCartridges(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.REVOLVER.get()));
        RevolverMenu menu = new RevolverMenu(1, player.getInventory(), InteractionHand.MAIN_HAND);
        helper.assertValueEqual(menu.internalSlots(), 8, "câmaras do tambor");
        helper.assertValueEqual(menu.offset(), -51, "o tambor mais estreito que o inventário");
        helper.assertTrue(menu.getSlot(0).x == 51 + 29 && menu.getSlot(0).y == 3, "a câmara da mira: " + menu.getSlot(0).x + "," + menu.getSlot(0).y);
        helper.assertTrue(menu.getSlot(7).x == 51 + 10 && menu.getSlot(7).y == 11, "a última casa da roda");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.IRON_INGOT)), "só cartucho");
        helper.assertTrue(menu.getSlot(0).mayPlace(casull()), "o Casull entra");
        helper.assertValueEqual(menu.getSlot(0).getMaxStackSize(), 1, "um por câmara");
        menu.getSlot(3).set(casull());
        helper.assertTrue(RevolverItem.bullets(player.getMainHandItem()).get(3).is(SWItems.BULLET_CASULL.get()), "o cartucho vai para dentro");
        helper.assertTrue(ToolContents.get(player.getMainHandItem(), RevolverItem.UPGRADE_SLOTS + 3).is(SWItems.BULLET_CASULL.get()),
                "depois das duas casas de melhoria");
        int held = menu.internalSlots() + 27 + player.getInventory().getSelectedSlot();
        helper.assertTrue(menu.getSlot(held).getItem().is(SWItems.REVOLVER.get()), "a casa da barra é a do revólver");
        menu.clicked(held, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, player);
        helper.assertTrue(menu.getCarried().isEmpty() && player.getMainHandItem().is(SWItems.REVOLVER.get()), "o revólver não sai da mão");
        helper.assertTrue(menu.stillValid(player), "com o revólver na mão a tela fica");
        helper.succeed();
    }

    private static ItemStack part(Item item, RevolverPerk perk, double value) {
        ItemStack stack = new ItemStack(item);
        Map<RevolverPerk, Double> map = new EnumMap<>(RevolverPerk.class);
        map.put(perk, value);
        stack.set(SWComponents.REVOLVER_PERKS.get(), new RevolverPerks(map));
        return stack;
    }

    /**
     * A montagem: cão, tambor e cano em volta do componente de aço e do cabo. As qualidades das três peças se juntam —
     * a cadência multiplica (0,8 × 0,9 = 0,72), a sorte soma — e já valem: 11 tiques de espera e sorte no atributo.
     */
    @GameTest
    public void theAssemblyMergesThePerks(GameTestHelper helper) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(1, part(SWItems.GUNPART_HAMMER.get(), RevolverPerk.COOLDOWN, 0.8));
        grid.set(2, new ItemStack(SWItems.WOODEN_GRIP.get()));
        grid.set(4, part(SWItems.GUNPART_DRUM.get(), RevolverPerk.COOLDOWN, 0.9));
        grid.set(5, new ItemStack(SWItems.COMPONENT_STEEL.get()));
        grid.set(6, part(SWItems.GUNPART_BARREL.get(), RevolverPerk.LUCK, 1.0));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        ItemStack revolver = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        helper.assertTrue(revolver.is(SWItems.REVOLVER.get()), "a montagem deveria dar o revólver: " + revolver);
        Map<RevolverPerk, Double> perks = RevolverItem.perks(revolver).perks();
        helper.assertTrue(Math.abs(perks.get(RevolverPerk.COOLDOWN) - 0.72) < 1.0E-6, "cadência 0,8 × 0,9: " + perks);
        helper.assertTrue(Math.abs(perks.get(RevolverPerk.LUCK) - 1.0) < 1.0E-6, "sorte do cano: " + perks);
        helper.assertValueEqual(RevolverItem.shootCooldown(revolver), 11, "espera com a cadência das peças");
        helper.assertTrue(UpgradeableTool.upgrades(revolver).getFloat(ToolUpgrades.LUCK) == 1.0F, "a sorte vira melhoria");
        helper.assertTrue(revolver.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .anyMatch(m -> m.attribute().is(net.minecraft.world.entity.ai.attributes.Attributes.LUCK)), "e atributo de sorte");

        // sem qualidades, o revólver comum
        grid.set(1, new ItemStack(SWItems.GUNPART_HAMMER.get()));
        grid.set(4, new ItemStack(SWItems.GUNPART_DRUM.get()));
        grid.set(6, new ItemStack(SWItems.GUNPART_BARREL.get()));
        CraftingInput plain = CraftingInput.of(3, 3, grid);
        ItemStack common = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, plain, helper.getLevel())
                .map(r -> r.value().assemble(plain)).orElse(ItemStack.EMPTY);
        helper.assertTrue(common.is(SWItems.REVOLVER.get()) && !common.has(SWComponents.REVOLVER_PERKS.get()), "peças comuns, revólver comum");
        helper.assertValueEqual(RevolverItem.shootCooldown(common), 15, "espera comum");
        helper.succeed();
    }

    /** O nome das peças: um adjetivo por qualidade, pelo nível; a cor pela média (o extremo é obra-prima, dourado). */
    @GameTest
    public void thePerksNameTheParts(GameTestHelper helper) {
        ItemStack fast = part(SWItems.GUNPART_HAMMER.get(), RevolverPerk.COOLDOWN, 0.25);
        Component name = fast.getHoverName();
        helper.assertTrue(name.getContents() instanceof TranslatableContents t && t.getKey().equals("desc.industrialnexus.revolver.perk.cooldown.tier3"),
                "cadência 0,25 é o nível 3: " + name);
        helper.assertTrue(name.getStyle().getColor() != null && name.getStyle().getColor().equals(net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.GOLD)),
                "o nível 3 sozinho é obra-prima");
        ItemStack loud = part(SWItems.GUNPART_DRUM.get(), RevolverPerk.NOISE, 1.5);
        helper.assertTrue(loud.getHoverName().getContents() instanceof TranslatableContents t && t.getKey().endsWith("noise.tier-2"),
                "barulho 1,5 é o nível -2: " + loud.getHoverName());
        helper.assertTrue(RevolverPerk.COOLDOWN.display(0.8).getString().contains("20"), "cadência 0,8 aparece como +20%");
        helper.assertValueEqual(RevolverPerk.COOLDOWN.display(1.2).getStyle().getColor(), net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.RED),
                "cadência pior em vermelho");
        helper.assertTrue(new ItemStack(SWItems.GUNPART_BARREL.get()).getHoverName().getContents() instanceof TranslatableContents t
                && t.getKey().equals("item.industrialnexus.gunpart_barrel"), "peça comum, nome comum");
        helper.succeed();
    }

    private static WorkbenchBlockEntity workbench(GameTestHelper helper) {
        BlockPos master = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        helper.getLevel().setBlock(WorkbenchBlock.otherHalf(master, state), state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        return (WorkbenchBlockEntity) helper.getLevel().getBlockEntity(master);
    }

    /** Na prancheta, duas casas de melhoria em (80, 32) e (100, 32); o tambor não aparece. */
    @GameTest
    public void theWorkbenchHasTwoUpgradeSlots(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        WorkbenchMenu menu = new WorkbenchMenu(1, player.getInventory(), bench);
        menu.getSlot(0).set(revolver(casull()));
        var first = menu.getSlot(WorkbenchMenu.FIRST_TOOL);
        var second = menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1);
        helper.assertTrue(first.isActive() && first.x == 80 && first.y == 32, "primeira melhoria: " + first.x + "," + first.y);
        helper.assertTrue(second.isActive() && second.x == 100 && second.y == 32, "segunda melhoria: " + second.x + "," + second.y);
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 2).isActive(), "o tambor não aparece na prancheta");
        helper.assertFalse(first.mayPlace(casull()), "cartucho não é melhoria");
        helper.succeed();
    }

    /** Agachado, a rodinha gira o tambor para os dois lados ({@code MessageRevolverRotate}). */
    @GameTest
    public void theScrollwheelTurnsTheDrum(GameTestHelper helper) {
        ServerPlayer player = shooter(helper, revolver(casull(), ItemStack.EMPTY, new ItemStack(SWItems.EMPTY_CASING.get())), new BlockPos(1, 1, 1));
        new ScrollwheelPayload(true).apply(player);
        NonNullList<ItemStack> bullets = RevolverItem.bullets(player.getMainHandItem());
        helper.assertTrue(bullets.get(7).is(SWItems.BULLET_CASULL.get()) && bullets.get(1).is(SWItems.EMPTY_CASING.get()), "para a frente: " + bullets);
        new ScrollwheelPayload(false).apply(player);
        new ScrollwheelPayload(false).apply(player);
        bullets = RevolverItem.bullets(player.getMainHandItem());
        helper.assertTrue(bullets.get(1).is(SWItems.BULLET_CASULL.get()) && bullets.get(3).is(SWItems.EMPTY_CASING.get()), "para trás: " + bullets);
        helper.assertFalse(SWItems.REVOLVER.get().switchesByKey(), "a tecla de troca não gira o tambor");
        helper.succeed();
    }

    /** A cápsula pela prensa (molde de cápsula: um lingote de cobre, duas cápsulas) e o Casull pela planta de projéteis comuns. */
    @GameTest
    public void theAmmunitionChain(GameTestHelper helper) {
        SWRecipes.MetalPress press = SWRecipes.metalPress(new ItemStack(SWItems.MOLDS.get("bullet_casing").get()), new ItemStack(Items.COPPER_INGOT),
                helper.getLevel());
        helper.assertTrue(press != null && press.result() == SWItems.EMPTY_CASING.get() && press.resultCount() == 2, "a prensa faz duas cápsulas");
        helper.assertValueEqual(press.energy(), 2400, "energia da prensa");
        List<SWRecipes.Blueprint> bullets = SWRecipes.Blueprint.of(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "bullet"));
        SWRecipes.Blueprint casull = bullets.stream().filter(b -> b.result() == SWItems.BULLET_CASULL.get()).findFirst().orElse(null);
        helper.assertTrue(casull != null && casull.resultCount() == 4, "a planta de projéteis comuns faz quatro Casull: " + bullets);
        helper.assertTrue(SWRecipes.Blueprint.of(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "molds")).stream()
                .anyMatch(b -> b.result() == SWItems.MOLDS.get("bullet_casing").get()), "o molde de cápsula na planta de moldes");
        helper.succeed();
    }
}
