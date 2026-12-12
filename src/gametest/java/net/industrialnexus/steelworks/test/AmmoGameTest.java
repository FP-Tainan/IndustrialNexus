package net.industrialnexus.steelworks.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.entity.RevolverShotFlare;
import net.industrialnexus.steelworks.entity.RevolverShotHoming;
import net.industrialnexus.steelworks.entity.WolfpackShot;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.item.BulletItem;
import net.industrialnexus.steelworks.item.RevolverItem;
import net.industrialnexus.steelworks.item.SpeedloaderItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.bullet.Bullets;
import net.industrialnexus.steelworks.item.bullet.PotionBullet;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8g do Steelworks: o resto da munição, o carregador rápido, as melhorias do revólver e a planta de projéteis
 * especiais. Cada cartucho na conta do IE: o perfurante atravessa a armadura, a prata pesa nos mortos-vivos, o
 * chumbinho e o sopro de dragão saem em cone, o explosivo explode, o frasco leva qualquer poção, o sinalizador queima e
 * se tinge, o teleguiado persegue quem não é aliado, a matilha se divide em seis e açula os lobos, os fogos lançam o
 * foguete.
 */
public class AmmoGameTest {
    private static ItemStack bullet(Item item) {
        return new ItemStack(item);
    }

    /** O jogador de mentira posto no nível, com o braço descansado (ele não passa tiques, e o revólver não atira cansado). */
    private static ServerPlayer player(GameTestHelper helper, BlockPos at) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        player.snapTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        try {
            java.lang.reflect.Field ticker = LivingEntity.class.getDeclaredField("attackStrengthTicker");
            ticker.setAccessible(true);
            ticker.setInt(player, 1000);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return player;
    }

    /** O zumbi sem a armadura natural (2), para o dano sair redondo. */
    private static Zombie bareZombie(GameTestHelper helper, BlockPos at) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, at);
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return zombie;
    }

    /** O tiro posto onde acertou (o frasco espalha a partir do tiro). */
    private static RevolverShot shotAt(GameTestHelper helper, Entity owner, ItemStack bullet, Entity hit) {
        RevolverShot shot = shot(helper, owner, bullet, Vec3.ZERO);
        shot.setPos(hit.getX(), hit.getY() + 0.5, hit.getZ());
        return shot;
    }

    /** Um tiro parado, só para servir de projétil no acerto. */
    private static RevolverShot shot(GameTestHelper helper, Entity owner, ItemStack bullet, Vec3 motion) {
        Vec3 at = owner.position();
        RevolverShot shot = new RevolverShot(helper.getLevel(), at.x, at.y, at.z, 0.0, 0.0, 0.0, bullet);
        shot.setOwner(owner);
        shot.setDeltaMovement(motion);
        return shot;
    }

    private static ItemStack craft(GameTestHelper helper, int width, int height, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(width, height, grid);
        return helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static boolean tagged(ServerLevel level, ResourceKey<DamageType> type, net.minecraft.tags.TagKey<DamageType> tag) {
        return level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(type).is(tag);
    }

    /**
     * O perfurante tira os 10 inteiros de um zumbi de armadura de diamante; o Casull, no outro, tira menos. Os tipos de
     * dano vão nas etiquetas do IE: perfurante atravessa a armadura, o sopro de dragão é fogo, todos são projétil.
     */
    @GameTest
    public void theArmorPiercingIgnoresArmor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Zombie armored = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
        Zombie other = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 1, 3));
        for (Zombie zombie : List.of(armored, other)) {
            zombie.setNoAi(true);
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
            zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        }
        ItemStack ap = bullet(SWItems.BULLET_ARMOR_PIERCING.get());
        Bullets.ARMOR_PIERCING.onHitTarget(level, new EntityHitResult(armored), player.getUUID(), shot(helper, player, ap, Vec3.ZERO), false, ap);
        helper.assertValueEqual(armored.getHealth(), 10.0F, "o perfurante atravessa o diamante");
        ItemStack casull = bullet(SWItems.BULLET_CASULL.get());
        Bullets.CASULL.onHitTarget(level, new EntityHitResult(other), player.getUUID(), shot(helper, player, casull, Vec3.ZERO), false, casull);
        helper.assertTrue(other.getHealth() > 10.0F, "o Casull perde força na armadura: " + other.getHealth());
        helper.assertTrue(tagged(level, Bullets.REVOLVER_ARMORPIERCING, DamageTypeTags.BYPASSES_ARMOR)
                && tagged(level, Bullets.REVOLVER_ARMORPIERCING_TURRET, DamageTypeTags.BYPASSES_ARMOR), "perfurante em bypasses_armor");
        helper.assertTrue(tagged(level, Bullets.REVOLVER_DRAGONSBREATH, DamageTypeTags.IS_FIRE), "sopro de dragão é fogo");
        for (ResourceKey<DamageType> type : List.of(Bullets.REVOLVER_BUCKSHOT, Bullets.REVOLVER_SILVER, Bullets.REVOLVER_POTION,
                Bullets.REVOLVER_HOMING_TURRET, Bullets.REVOLVER_WOLFPACK)) {
            helper.assertTrue(tagged(level, type, DamageTypeTags.IS_PROJECTILE), "projétil: " + type);
        }
        helper.succeed();
    }

    /** A prata tira uma vez e meia (15) do zumbi e os 10 de sempre do aldeão. */
    @GameTest
    public void theSilverPurifiesTheUndead(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Zombie zombie = bareZombie(helper, new BlockPos(3, 1, 3));
        Villager villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(5, 1, 3));
        villager.setNoAi(true);
        ItemStack silver = bullet(SWItems.BULLET_SILVER.get());
        Bullets.SILVER.onHitTarget(level, new EntityHitResult(zombie), player.getUUID(), shot(helper, player, silver, Vec3.ZERO), false, silver);
        Bullets.SILVER.onHitTarget(level, new EntityHitResult(villager), player.getUUID(), shot(helper, player, silver, Vec3.ZERO), false, silver);
        helper.assertValueEqual(zombie.getHealth(), 5.0F, "15 no morto-vivo");
        helper.assertValueEqual(villager.getHealth(), 10.0F, "10 no aldeão");
        helper.succeed();
    }

    /**
     * O chumbinho sai em dez bagos e o sopro de dragão em trinta fagulhas acesas, que só vão 10 tiques. Um bago atrás do
     * outro fere de novo (sem esperar a invulnerabilidade); a fagulha põe fogo.
     */
    @GameTest
    public void buckshotAndDragonsBreathFireACone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Villager shooter = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 1));
        shooter.setNoAi(true);
        shooter.setXRot(-90.0F);
        AABB around = new AABB(shooter.getEyePosition(), shooter.getEyePosition()).inflate(3.0);
        BulletItem buckshot = (BulletItem) SWItems.BULLET_BUCKSHOT.get();
        RevolverItem.fireProjectile(level, shooter, new ItemStack(SWItems.REVOLVER.get()), buckshot, bullet(buckshot));
        helper.assertValueEqual(level.getEntitiesOfClass(RevolverShot.class, around, s -> s.bullet().is(buckshot)).size(), 10, "bagos de chumbinho");
        BulletItem dragon = (BulletItem) SWItems.BULLET_DRAGONS_BREATH.get();
        RevolverItem.fireProjectile(level, shooter, new ItemStack(SWItems.REVOLVER.get()), dragon, bullet(dragon));
        List<RevolverShot> sparks = level.getEntitiesOfClass(RevolverShot.class, around, s -> s.bullet().is(dragon));
        helper.assertValueEqual(sparks.size(), 30, "fagulhas do sopro de dragão");
        helper.assertTrue(sparks.stream().allMatch(Entity::isOnFire), "as fagulhas saem acesas");

        ServerPlayer player = player(helper, new BlockPos(5, 1, 1));
        Villager target = helper.spawn(EntityTypes.VILLAGER, new BlockPos(5, 1, 4));
        target.setNoAi(true);
        ItemStack pellet = bullet(buckshot);
        for (int i = 0; i < 2; i++) {
            Bullets.BUCKSHOT.onHitTarget(level, new EntityHitResult(target), player.getUUID(), shot(helper, player, pellet, Vec3.ZERO), false, pellet);
        }
        helper.assertValueEqual(target.getHealth(), 16.0F, "dois bagos seguidos, 2 + 2");
        Villager burnt = helper.spawn(EntityTypes.VILLAGER, new BlockPos(7, 1, 4));
        burnt.setNoAi(true);
        ItemStack spark = bullet(dragon);
        Bullets.DRAGONS_BREATH.onHitTarget(level, new EntityHitResult(burnt), player.getUUID(), shot(helper, player, spark, Vec3.ZERO), false, spark);
        helper.assertTrue(burnt.isOnFire() && burnt.getHealth() == 19.0F, "a fagulha fere 1 e põe fogo: " + burnt.getHealth());
        helper.succeed();
    }

    /** O explosivo não fere no acerto: explode com força 2, e quem está do lado sente. O tiro dele cai. */
    @GameTest
    public void theHighExplosiveExplodes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Villager target = helper.spawn(EntityTypes.VILLAGER, new BlockPos(4, 1, 4));
        target.setNoAi(true);
        ItemStack he = bullet(SWItems.BULLET_HE.get());
        RevolverShot shot = shot(helper, player, he, Vec3.ZERO);
        shot.setPos(target.getX(), target.getY() + 0.5, target.getZ());
        Bullets.HIGH_EXPLOSIVE.onHitTarget(level, new EntityHitResult(target), player.getUUID(), shot, false, he);
        helper.assertTrue(target.getHealth() < 20.0F, "a explosão fere quem está do lado: " + target.getHealth());
        RevolverShot flying = (RevolverShot) ((BulletItem) SWItems.BULLET_HE.get()).createBullet(level, player, player.getEyePosition(),
                new Vec3(0.0, 0.0, 1.0), he, false);
        double before = flying.getDeltaMovement().y;
        flying.tick();
        helper.assertTrue(flying.getDeltaMovement().y < before, "o tiro explosivo cai: " + flying.getDeltaMovement());
        flying.discard();
        helper.succeed();
    }

    /**
     * O frasco na bancada leva qualquer poção: a de arremesso dá o cartucho de arremesso, com nome próprio. No acerto, a
     * de arremesso atinge em volta, a persistente deixa a nuvem e a comum só pega no acertado.
     */
    @GameTest
    public void thePhialTakesAnyPotion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(4, ItemStack.EMPTY));
        grid.set(0, bullet(SWItems.BULLET_POTION.get()));
        grid.set(3, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SLOWNESS));
        ItemStack splash = craft(helper, 2, 2, grid);
        helper.assertTrue(splash.is(SWItems.BULLET_POTION.get()), "o frasco cheio: " + splash);
        helper.assertTrue(PotionBullet.kind(splash) == PotionBullet.Kind.SPLASH, "de arremesso");
        helper.assertTrue(PotionBullet.contents(splash).is(Potions.SLOWNESS), "com a lentidão");
        helper.assertTrue(splash.getHoverName().getContents() instanceof TranslatableContents t
                && t.getKey().equals("item.industrialnexus.bullet_potion.splash"), "nome do frasco de arremesso: " + splash.getHoverName());
        grid.set(3, new ItemStack(Items.IRON_INGOT));
        helper.assertTrue(craft(helper, 2, 2, grid).isEmpty(), "só poção enche o frasco");

        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Villager hit = helper.spawn(EntityTypes.VILLAGER, new BlockPos(3, 1, 4));
        hit.setNoAi(true);
        Villager near = helper.spawn(EntityTypes.VILLAGER, new BlockPos(4, 1, 4));
        near.setNoAi(true);
        Bullets.POTION.onHitTarget(level, new EntityHitResult(hit), player.getUUID(), shotAt(helper, player, splash, hit), false, splash);
        helper.assertTrue(hit.hasEffect(MobEffects.SLOWNESS) && near.hasEffect(MobEffects.SLOWNESS), "a de arremesso pega os dois");

        ItemStack plain = bullet(SWItems.BULLET_POTION.get());
        plain.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WEAKNESS));
        Villager alone = helper.spawn(EntityTypes.VILLAGER, new BlockPos(6, 1, 1));
        alone.setNoAi(true);
        Villager beside = helper.spawn(EntityTypes.VILLAGER, new BlockPos(7, 1, 1));
        beside.setNoAi(true);
        Bullets.POTION.onHitTarget(level, new EntityHitResult(alone), player.getUUID(), shotAt(helper, player, plain, alone), false, plain);
        helper.assertTrue(alone.hasEffect(MobEffects.WEAKNESS) && !beside.hasEffect(MobEffects.WEAKNESS), "a comum só no acertado");

        ItemStack lingering = bullet(SWItems.BULLET_POTION.get());
        lingering.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.POISON));
        lingering.set(SWComponents.POTION_BULLET_KIND.get(), PotionBullet.Kind.LINGERING);
        Villager cloudy = helper.spawn(EntityTypes.VILLAGER, new BlockPos(6, 1, 6));
        cloudy.setNoAi(true);
        Bullets.POTION.onHitTarget(level, new EntityHitResult(cloudy), player.getUUID(), shotAt(helper, player, lingering, cloudy), false, lingering);
        helper.assertFalse(level.getEntitiesOfClass(AreaEffectCloud.class, cloudy.getBoundingBox().inflate(2.0)).isEmpty(), "a persistente deixa a nuvem");
        helper.succeed();
    }

    /**
     * O sinalizador nasce na cor do IE, se tinge na bancada e põe fogo em quem acerta nos primeiros 40 tiques. As plantas
     * verde e amarela trazem a cor no resultado.
     */
    @GameTest(maxTicks = 60)
    public void theFlareBurnsAndTakesDye(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack flare = bullet(SWItems.BULLET_FLARE.get());
        helper.assertValueEqual(DyedItemColor.getOrDefault(flare, 0) & 0xFFFFFF, RevolverShotFlare.DEFAULT_COLOUR, "a cor de fábrica");
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(4, ItemStack.EMPTY));
        grid.set(0, flare.copy());
        grid.set(1, new ItemStack(Items.DYE.blue()));
        ItemStack blue = craft(helper, 2, 2, grid);
        helper.assertTrue(blue.is(SWItems.BULLET_FLARE.get()) && (DyedItemColor.getOrDefault(blue, 0) & 0xFFFFFF) != RevolverShotFlare.DEFAULT_COLOUR,
                "o corante troca a cor: " + blue);
        Set<Integer> colours = SWRecipes.Blueprint.of(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "specialBullet")).stream()
                .filter(recipe -> recipe.result() == SWItems.BULLET_FLARE.get())
                .map(recipe -> DyedItemColor.getOrDefault(recipe.output(), 0) & 0xFFFFFF).collect(Collectors.toSet());
        helper.assertTrue(colours.equals(Set.of(RevolverShotFlare.DEFAULT_COLOUR, 0x2CA30B, 0xFFFF82)), "vermelho, verde e amarelo: " + colours);

        Villager target = helper.spawn(EntityTypes.VILLAGER, new BlockPos(1, 1, 5));
        target.setNoAi(true);
        Vec3 start = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        Entity shot = ((BulletItem) SWItems.BULLET_FLARE.get()).createBullet(level, null, start, new Vec3(0.0, 0.0, 1.0), flare, false);
        helper.assertTrue(shot instanceof RevolverShotFlare, "o sinalizador sai como sinalizador: " + shot);
        level.addFreshEntity(shot);
        helper.succeedWhen(() -> helper.assertTrue(target.isOnFire(), "o sinalizador põe fogo"));
    }

    /**
     * O teleguiado persegue o mais perto que não seja aliado: o lobo de quem atirou fica de fora, o zumbi não. Com alvo
     * dado (o da matilha), vai nele.
     */
    @GameTest
    public void theHomingShotSkipsAllies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Wolf wolf = helper.spawn(EntityTypes.WOLF, new BlockPos(2, 1, 3));
        wolf.setNoAi(true);
        wolf.tame(player);
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 6));
        zombie.setNoAi(true);
        Villager other = helper.spawn(EntityTypes.VILLAGER, new BlockPos(6, 1, 6));
        other.setNoAi(true);
        helper.assertTrue(RevolverShotHoming.isAllied(player, wolf), "o lobo é aliado");
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 1, 2)));
        RevolverShotHoming shot = new RevolverShotHoming(level, at.x, at.y, at.z, 0.0, 0.0, 0.0, bullet(SWItems.BULLET_HOMING.get()));
        shot.setOwner(player);
        LivingEntity target = shot.homingTarget();
        helper.assertTrue(target == zombie, "o mais perto que não é aliado: " + target);
        shot.targetOverride = other;
        helper.assertTrue(shot.homingTarget() == other, "o alvo dado vem antes");
        helper.succeed();
    }

    /**
     * A matilha fere com 4 e solta seis tiros que perseguem o acertado; o lobo de quem atirou ganha velocidade e força
     * II e vai atrás dele.
     */
    @GameTest
    public void theWolfpackSplitsAndEmpowersWolves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        Wolf wolf = helper.spawn(EntityTypes.WOLF, new BlockPos(1, 1, 3));
        wolf.setNoAi(true);
        wolf.tame(player);
        Zombie zombie = bareZombie(helper, new BlockPos(4, 1, 5));
        ItemStack wolfpack = bullet(SWItems.BULLET_WOLFPACK.get());
        RevolverShot shot = shot(helper, player, wolfpack, new Vec3(0.0, 0.0, 1.0));
        Bullets.WOLFPACK.onHitTarget(level, new EntityHitResult(zombie), player.getUUID(), shot, false, wolfpack);
        helper.assertValueEqual(zombie.getHealth(), 16.0F, "a matilha fere com 4");
        List<WolfpackShot> parts = level.getEntitiesOfClass(WolfpackShot.class, zombie.getBoundingBox().inflate(4.0), part -> part.getOwner() == player);
        helper.assertValueEqual(parts.size(), 6, "seis tiros da matilha");
        helper.assertTrue(parts.stream().allMatch(part -> part.targetOverride == zombie), "todos atrás do acertado");
        helper.assertTrue(wolf.hasEffect(MobEffects.SPEED) && wolf.getEffect(MobEffects.STRENGTH) != null
                && wolf.getEffect(MobEffects.STRENGTH).getAmplifier() == 1, "o lobo com velocidade e força II");
        helper.assertTrue(wolf.getTarget() == zombie, "o lobo vai atrás do zumbi: " + wolf.getTarget());
        parts.forEach(Entity::discard);
        helper.succeed();
    }

    /** Os fogos: o foguete sobre o estojo leva o voo dele, e o disparo é o foguete. */
    @GameTest
    public void theFireworkLaunchesTheRocket(GameTestHelper helper) {
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(3, List.of()));
        ItemStack firework = craft(helper, 1, 2, List.of(rocket, new ItemStack(SWItems.EMPTY_SHELL.get())));
        helper.assertTrue(firework.is(SWItems.BULLET_FIREWORK.get()), "o cartucho de fogos: " + firework);
        helper.assertValueEqual(firework.get(DataComponents.FIREWORKS).flightDuration(), 3, "o voo do foguete");
        Entity shot = ((BulletItem) SWItems.BULLET_FIREWORK.get()).createBullet(helper.getLevel(), null,
                Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1))), new Vec3(0.0, 1.0, 0.0), firework, false);
        helper.assertTrue(shot instanceof FireworkRocketEntity, "o disparo é o foguete: " + shot);
        helper.succeed();
    }

    /**
     * Na bancada, os cartuchos em volta do carregador rápido entram nas câmaras: o de cima na primeira, no sentido do
     * relógio. Câmara já ocupada não aceita outro.
     */
    @GameTest
    public void theSpeedloaderLoadsInTheGrid(GameTestHelper helper) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        grid.set(4, new ItemStack(SWItems.SPEEDLOADER.get()));
        grid.set(1, bullet(SWItems.BULLET_CASULL.get()));
        grid.set(5, bullet(SWItems.BULLET_SILVER.get()));
        ItemStack loaded = craft(helper, 3, 3, grid);
        helper.assertTrue(loaded.is(SWItems.SPEEDLOADER.get()), "o carregador volta: " + loaded);
        var chambers = ((SpeedloaderItem) SWItems.SPEEDLOADER.get()).loadedBullets(loaded);
        helper.assertTrue(chambers.get(0).is(SWItems.BULLET_CASULL.get()) && chambers.get(2).is(SWItems.BULLET_SILVER.get())
                && chambers.get(1).isEmpty(), "o de cima na primeira, o da direita na terceira: " + chambers);
        grid.set(4, loaded);
        grid.set(5, ItemStack.EMPTY);
        helper.assertTrue(craft(helper, 3, 3, grid).isEmpty(), "a primeira já está cheia");
        grid.set(1, ItemStack.EMPTY);
        grid.set(3, bullet(SWItems.BULLET_HE.get()));
        ItemStack more = craft(helper, 3, 3, grid);
        helper.assertTrue(((SpeedloaderItem) SWItems.SPEEDLOADER.get()).loadedBullets(more).get(6).is(SWItems.BULLET_HE.get()),
                "o da esquerda na sétima");
        helper.succeed();
    }

    /**
     * Com o tambor sem cartucho, o disparo usa o carregador rápido do inventário: as cápsulas caem, os oito cartuchos
     * entram, o carregador esvazia e o revólver fica 3 segundos recarregando.
     */
    @GameTest
    public void theSpeedloaderRefillsTheRevolver(GameTestHelper helper) {
        ServerPlayer player = player(helper, new BlockPos(2, 1, 2));
        ItemStack revolver = new ItemStack(SWItems.REVOLVER.get());
        RevolverItem.setBullets(revolver, Collections.nCopies(8, new ItemStack(SWItems.EMPTY_CASING.get())), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, revolver);
        ItemStack speedloader = new ItemStack(SWItems.SPEEDLOADER.get());
        SpeedloaderItem.setBullets(speedloader, net.minecraft.core.NonNullList.of(ItemStack.EMPTY,
                Collections.nCopies(8, bullet(SWItems.BULLET_CASULL.get())).toArray(ItemStack[]::new)));
        player.getInventory().setItem(9, speedloader);
        SWItems.REVOLVER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(RevolverItem.bullets(held).stream().allMatch(stack -> stack.is(SWItems.BULLET_CASULL.get())), "oito cartuchos no tambor");
        helper.assertTrue(SpeedloaderItem.isEmpty(player.getInventory().getItem(9)), "o carregador esvazia");
        helper.assertValueEqual(RevolverItem.cooldowns(held).reload(), 60, "3 segundos de recarga");
        helper.assertTrue(player.getCooldowns().isOnCooldown(held), "e sem disparar");
        helper.assertFalse(helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2.0),
                item -> item.getItem().is(SWItems.EMPTY_CASING.get())).isEmpty(), "as cápsulas caem no chão");
        helper.succeed();
    }

    private static ToolUpgradeItem upgrade(ToolUpgradeItem.Kind kind) {
        return SWItems.TOOL_UPGRADES.get(kind).get();
    }

    private static ItemStack upgraded(GameTestHelper helper, ToolUpgradeItem.Kind kind) {
        ItemStack revolver = new ItemStack(SWItems.REVOLVER.get());
        ToolContents.set(revolver, 0, new ItemStack(upgrade(kind)));
        SWItems.REVOLVER.get().recalculateUpgrades(revolver, helper.getLevel());
        return revolver;
    }

    /**
     * As melhorias: o carregador estendido dá mais 6 câmaras (e não entra duas vezes), a baioneta dá 6 de dano corpo a
     * corpo, as válvulas eletrificam, e a luneta deixa mirar de perto.
     */
    @GameTest
    public void theRevolverUpgrades(GameTestHelper helper) {
        ItemStack magazine = upgraded(helper, ToolUpgradeItem.Kind.REVOLVER_MAGAZINE);
        helper.assertValueEqual(RevolverItem.bulletCount(magazine), 14, "oito e mais seis");
        ToolUpgradeItem magazineItem = upgrade(ToolUpgradeItem.Kind.REVOLVER_MAGAZINE);
        helper.assertFalse(magazineItem.canApplyUpgrades(UpgradeableTool.upgrades(magazine), new ItemStack(magazineItem)), "o segundo carregador não entra");
        ItemStack bayonet = upgraded(helper, ToolUpgradeItem.Kind.REVOLVER_BAYONET);
        helper.assertTrue(UpgradeableTool.upgrades(bayonet).getFloat(ToolUpgrades.MELEE) == 6.0F, "baioneta: 6 de corpo a corpo");
        helper.assertTrue(bayonet.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .anyMatch(m -> m.attribute().is(Attributes.ATTACK_DAMAGE) && m.modifier().amount() == 6.0), "no atributo de dano");
        helper.assertTrue(UpgradeableTool.upgrades(upgraded(helper, ToolUpgradeItem.Kind.REVOLVER_ELECTRO)).has(ToolUpgrades.ELECTRO), "as válvulas");
        ServerPlayer player = player(helper, new BlockPos(1, 1, 1));
        ItemStack scoped = upgraded(helper, ToolUpgradeItem.Kind.RAILGUN_SCOPE);
        helper.assertTrue(SWItems.REVOLVER.get().canZoom(scoped, player), "com a luneta mira de perto");
        helper.assertFalse(SWItems.REVOLVER.get().canZoom(new ItemStack(SWItems.REVOLVER.get()), player), "sem ela não");
        helper.succeed();
    }

    /** A planta de projéteis comuns faz também o perfurante, o chumbinho e a prata; a especial, o resto. */
    @GameTest
    public void theBlueprintsMakeTheAmmo(GameTestHelper helper) {
        Set<Item> common = SWRecipes.Blueprint.of(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "bullet")).stream()
                .map(SWRecipes.Blueprint::result).collect(Collectors.toSet());
        helper.assertTrue(common.containsAll(Set.of(SWItems.BULLET_CASULL.get(), SWItems.BULLET_ARMOR_PIERCING.get(), SWItems.BULLET_BUCKSHOT.get(),
                SWItems.BULLET_SILVER.get())), "comuns: " + common);
        Set<Item> special = SWRecipes.Blueprint.of(BlueprintItem.typed(SWItems.BLUEPRINT.get(), "specialBullet")).stream()
                .map(SWRecipes.Blueprint::result).collect(Collectors.toSet());
        helper.assertTrue(special.equals(Set.of(SWItems.BULLET_DRAGONS_BREATH.get(), SWItems.BULLET_HE.get(), SWItems.BULLET_FLARE.get(),
                SWItems.BULLET_HOMING.get(), SWItems.BULLET_POTION.get(), SWItems.BULLET_WOLFPACK.get())), "especiais: " + special);
        helper.succeed();
    }
}
