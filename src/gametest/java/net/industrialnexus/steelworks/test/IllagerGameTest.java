package net.industrialnexus.steelworks.test;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.Steelworks;
import java.util.HashSet;
import java.util.Set;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.entity.RailgunShot;
import net.industrialnexus.steelworks.entity.RevolverShot;
import net.industrialnexus.steelworks.entity.illager.Bulwark;
import net.industrialnexus.steelworks.entity.illager.Commando;
import net.industrialnexus.steelworks.entity.illager.EngineerIllager;
import net.industrialnexus.steelworks.entity.illager.Fusilier;
import net.industrialnexus.steelworks.entity.illager.ShieldCombatGoal;
import net.industrialnexus.steelworks.item.RevolverPerk;
import net.industrialnexus.steelworks.item.RevolverPerks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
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
 * esmeralda ou varetas de aço, só para quem o matou. O Comando e o Baluarte (8t) nascem com arma e escudo, erguem o
 * escudo perto do alvo, perdem-no para o machado, esvaziam o tambor ou soltam o etanol em chamas e voltam ao escudo; o
 * Comando guarda a munição e deixa peças de revólver com qualidades, o Baluarte esmeraldas.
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

    /** Um illager do IE preparado como o do ovo, fora do mundo. */
    private static <T extends EngineerIllager> T engineer(GameTestHelper helper, net.minecraft.world.entity.EntityType<T> type, Vec3 pos) {
        ServerLevel level = helper.getLevel();
        T mob = type.create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        helper.assertTrue(mob != null, "deveria criar " + type);
        mob.setPos(helper.absoluteVec(pos));
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.SPAWN_ITEM_USE, null);
        return mob;
    }

    private static ShieldCombatGoal<?> shieldGoal(GameTestHelper helper, EngineerIllager mob) {
        ShieldCombatGoal<?> goal = mob.shieldGoal();
        if (goal == null) throw helper.assertionException("sem o combate de escudo: " + mob);
        return goal;
    }

    /**
     * Chão de pedra, um aldeão parado a 5 blocos, que não morre (resistência total e ao fogo: o invulnerável não serve de
     * alvo), e o illager parado no lugar (para não sair da arena).
     */
    private static Villager arena(GameTestHelper helper, EngineerIllager mob) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
        Villager villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(villager != null, "deveria criar o aldeão");
        villager.setPos(helper.absoluteVec(new Vec3(4.5, 2.0, 6.5)));
        villager.setNoAi(true);
        villager.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 100000, 4));
        villager.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 100000, 0));
        level.addFreshEntity(villager);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        level.addFreshEntity(mob);
        return villager;
    }

    @GameTest(maxTicks = 1)
    public void commandoAndBulwarkComeArmed(GameTestHelper helper) {
        Commando commando = engineer(helper, SWEntities.COMMANDO.get(), new Vec3(4.5, 2.0, 4.5));
        helper.assertTrue(commando.getMainHandItem().is(SWItems.REVOLVER.get()), "revólver na mão: " + commando.getMainHandItem());
        helper.assertTrue(commando.getOffhandItem().is(Items.SHIELD), "o escudo comum na outra mão: " + commando.getOffhandItem());
        ItemStack ammo = commando.getRevolverAmmo();
        helper.assertTrue(ammo.is(SWItems.BULLET_CASULL.get()) || ammo.is(SWItems.BULLET_DRAGONS_BREATH.get()) || ammo.is(SWItems.BULLET_FIREWORK.get()),
                "munição sorteada: " + ammo);
        helper.assertValueEqual(commando.revolverGoal().maxBullets(), 4, "tambor de 4 balas fora dos ataques");
        helper.assertTrue(commando.is(EntityTypeTags.RAIDERS), "o Comando é invasor");
        helper.assertTrue(Math.abs(commando.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.35) < 1.0E-6, "Comando: velocidade 0,35");
        helper.assertValueEqual(commando.getAttributeBaseValue(Attributes.MAX_HEALTH), 24.0, "Comando: vida");
        helper.assertValueEqual(commando.getBbWidth(), 0.6F, "Comando: largura");
        helper.assertValueEqual(commando.getBbHeight(), 1.95F, "Comando: altura");

        Bulwark bulwark = engineer(helper, SWEntities.BULWARK.get(), new Vec3(4.5, 2.0, 4.5));
        helper.assertTrue(bulwark.getMainHandItem().is(SWItems.CHEMTHROWER.get()), "lança-químicos na mão: " + bulwark.getMainHandItem());
        helper.assertTrue(bulwark.getOffhandItem().is(SWItems.SHIELD.get()), "o escudo chapeado na outra mão: " + bulwark.getOffhandItem());
        helper.assertTrue(bulwark.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS), "o escudo chapeado bloqueia");
        helper.assertTrue(bulwark.is(EntityTypeTags.RAIDERS), "o Baluarte é invasor");
        helper.assertTrue(Math.abs(bulwark.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - 0.25) < 1.0E-6, "Baluarte: velocidade 0,25");
        helper.assertValueEqual(bulwark.getAttributeBaseValue(Attributes.MAX_HEALTH), 24.0, "Baluarte: vida");
        helper.assertValueEqual(bulwark.getAttributeBaseValue(Attributes.ARMOR), 17.0, "Baluarte: armadura");
        helper.assertValueEqual(bulwark.getAttributeBaseValue(Attributes.ARMOR_TOUGHNESS), 4.0, "Baluarte: resistência da armadura");
        helper.assertValueEqual(bulwark.getBbWidth(), 0.7F, "Baluarte: largura");
        helper.assertValueEqual(bulwark.getBbHeight(), 2.25F, "Baluarte: altura");

        for (EngineerIllager mob : List.of(commando, bulwark)) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                helper.assertValueEqual(mob.getDropChances().byEquipment(slot), slot == EquipmentSlot.HEAD ? 2.0F : 0.0F, mob + ": chance em " + slot.getName());
            }
            helper.assertValueEqual(mob.getArmPose(), AbstractIllager.IllagerArmPose.NEUTRAL, mob + " parado");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 2)
    public void eggsSpawnCommandoAndBulwark(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        for (int x : new int[] { 2, 5 }) helper.setBlock(new BlockPos(x, 1, 3), Blocks.STONE);
        List<EngineerIllager> spawned = new java.util.ArrayList<>();
        for (int x : new int[] { 2, 5 }) {
            BlockPos abs = helper.absolutePos(new BlockPos(x, 1, 3));
            ItemStack egg = new ItemStack(x == 2 ? SWItems.COMMANDO_SPAWN_EGG.get() : SWItems.BULWARK_SPAWN_EGG.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, egg);
            egg.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false)));
            spawned.addAll(helper.getLevel().getEntitiesOfClass(EngineerIllager.class, new AABB(abs.above()).inflate(0.5)));
        }
        boolean ok = spawned.size() == 2 && spawned.get(0) instanceof Commando c && c.getMainHandItem().is(SWItems.REVOLVER.get())
                && spawned.get(1) instanceof Bulwark b && b.getMainHandItem().is(SWItems.CHEMTHROWER.get());
        String seen = spawned.toString();
        spawned.forEach(EngineerIllager::discard);
        helper.assertTrue(ok, "um Comando e um Baluarte armados: " + seen);
        helper.succeed();
    }

    /** {@code readAdditionalSaveData}: a munição sorteada fica guardada no bicho. */
    @GameTest(maxTicks = 1)
    public void commandoKeepsItsAmmo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Commando commando = engineer(helper, SWEntities.COMMANDO.get(), new Vec3(4.5, 2.0, 4.5));
        commando.setRevolverAmmo(new ItemStack(SWItems.BULLET_DRAGONS_BREATH.get()));
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        commando.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        Commando copy = SWEntities.COMMANDO.get().create(level, EntitySpawnReason.LOAD);
        helper.assertTrue(copy != null && copy.getRevolverAmmo().isEmpty(), "um Comando novo, sem munição");
        copy.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        helper.assertTrue(copy.getRevolverAmmo().is(SWItems.BULLET_DRAGONS_BREATH.get()), "a munição volta: " + copy.getRevolverAmmo());
        helper.succeed();
    }

    /** De escudo erguido, uma machadada derruba o escudo por 5 segundos, e o golpe não passa. */
    @GameTest(maxTicks = 200)
    public void axeKnocksTheShieldDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Commando commando = engineer(helper, SWEntities.COMMANDO.get(), new Vec3(4.5, 2.0, 1.5));
        Villager villager = arena(helper, commando);
        villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        ShieldCombatGoal<?> goal = shieldGoal(helper, commando);
        String[] result = new String[1];
        helper.onEachTick(() -> {
            commando.setTarget(villager);
            if (result[0] == null && commando.isBlocking()) {
                ShieldCombatGoal.State before = goal.combatState();
                float health = commando.getHealth();
                commando.hurtServer(level, level.damageSources().mobAttack(villager), 4.0F);
                result[0] = before + " -> " + goal.combatState() + ", usando " + commando.isUsingItem() + ", vida " + health + " -> " + commando.getHealth();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(result[0] != null, "ainda não ergueu o escudo");
            helper.assertValueEqual(result[0], "STRAFE -> SHIELD_COOLDOWN, usando false, vida 24.0 -> 24.0", "a machadada");
            commando.discard();
            villager.discard();
        });
    }

    /**
     * Rodeia de escudo, baixa-o, esvazia o tambor de 4 balas e volta ao escudo. As balas se contam no tambor: a que acerta
     * no primeiro tique some antes de a prova vê-la. Que o tiro é de verdade se vê por uma bala no ar ou pelo aldeão
     * ferido (aqui sem a resistência, curado a cada tique).
     */
    @GameTest(maxTicks = 700)
    public void commandoEmptiesItsDrum(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Commando commando = engineer(helper, SWEntities.COMMANDO.get(), new Vec3(4.5, 2.0, 1.5));
        commando.setRevolverAmmo(new ItemStack(SWItems.BULLET_CASULL.get()));
        Villager villager = arena(helper, commando);
        villager.removeEffect(net.minecraft.world.effect.MobEffects.RESISTANCE);
        ShieldCombatGoal<?> goal = shieldGoal(helper, commando);
        Set<UUID> shots = new HashSet<>();
        int[] drum = new int[2]; // balas gastas, no máximo; aldeão ferido
        boolean[] seen = new boolean[2]; // escudo erguido; mirou
        helper.onEachTick(() -> {
            commando.setTarget(villager);
            if (commando.isBlocking()) seen[0] = true;
            if (commando.isAiming()) {
                seen[1] = true;
                helper.assertTrue(!commando.isUsingItem(), "atira de escudo baixo");
            }
            drum[0] = Math.max(drum[0], commando.revolverGoal().bulletCount());
            if (villager.getHealth() < villager.getMaxHealth()) {
                drum[1]++;
                villager.setHealth(villager.getMaxHealth());
            }
            AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(8.0, 8.0, 8.0);
            level.getEntitiesOfClass(RevolverShot.class, box).forEach(shot -> shots.add(shot.getUUID()));
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0] && seen[1], "escudo " + seen[0] + ", mira " + seen[1]);
            helper.assertValueEqual(drum[0], 4, "balas gastas do tambor");
            helper.assertTrue(!shots.isEmpty() || drum[1] > 0, "nenhuma bala no ar e o aldeão inteiro");
            helper.assertValueEqual(goal.combatState(), ShieldCombatGoal.State.STRAFE, "de volta a rodear");
            helper.assertTrue(!commando.isAiming() && commando.isUsingItem(), "de escudo erguido outra vez");
            commando.discard();
            villager.discard();
        });
    }

    /** O Baluarte baixa o escudo e solta 41 jatos de oito gotas de etanol em chamas, e volta ao escudo. */
    @GameTest(maxTicks = 700)
    public void bulwarkSpraysBurningEthanol(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Bulwark bulwark = engineer(helper, SWEntities.BULWARK.get(), new Vec3(4.5, 2.0, 1.5));
        Villager villager = arena(helper, bulwark);
        ShieldCombatGoal<?> goal = shieldGoal(helper, bulwark);
        Set<UUID> drops = new HashSet<>();
        boolean[] seen = new boolean[3]; // escudo; mira; gota apagada
        helper.onEachTick(() -> {
            bulwark.setTarget(villager);
            if (bulwark.isBlocking()) seen[0] = true;
            if (bulwark.isAiming()) seen[1] = true;
            AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(4.0).expandTowards(8.0, 8.0, 8.0);
            for (ChemthrowerShot shot : level.getEntitiesOfClass(ChemthrowerShot.class, box, shot -> shot.getOwner() == bulwark)) {
                if (drops.add(shot.getUUID()) && !shot.isOnFire()) seen[2] = true;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0] && seen[1], "escudo " + seen[0] + ", mira " + seen[1]);
            helper.assertTrue(!seen[2], "toda gota sai em chamas");
            helper.assertValueEqual(drops.size(), 41 * 8, "gotas do jato");
            helper.assertValueEqual(goal.combatState(), ShieldCombatGoal.State.STRAFE, "de volta a rodear");
            helper.assertTrue(!bulwark.isAiming() && bulwark.isUsingItem(), "de escudo erguido outra vez");
            bulwark.discard();
            villager.discard();
            level.getEntitiesOfClass(ChemthrowerShot.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(40.0)).forEach(ChemthrowerShot::discard);
        });
    }

    private static List<ItemStack> roll(GameTestHelper helper, LootTable table, AbstractIllager mob, @org.jetbrains.annotations.Nullable ServerPlayer killer) {
        ServerLevel level = helper.getLevel();
        LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, mob)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, killer != null ? level.damageSources().playerAttack(killer) : level.damageSources().generic());
        if (killer != null) params.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, killer);
        return table.getRandomItems(params.create(LootContextParamSets.ENTITY)).stream().filter(stack -> !stack.isEmpty()).toList();
    }

    /** Uma peça de revólver (cano, tambor ou cão) em metade das mortes, cada uma com qualidades sorteadas. */
    @GameTest(maxTicks = 1)
    public void commandoLootIsARevolverPart(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Commando commando = engineer(helper, SWEntities.COMMANDO.get(), new Vec3(4.5, 2.0, 4.5));
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("entities/commando")));
        helper.assertTrue(commando.getLootTable().isPresent() && commando.getLootTable().get().identifier().equals(Steelworks.id("entities/commando")),
                "a tabela do Comando: " + commando.getLootTable());
        FakePlayer hunter = FakePlayer.get(level, HUNTER);
        List<net.minecraft.world.item.Item> parts = List.of(SWItems.GUNPART_BARREL.get(), SWItems.GUNPART_DRUM.get(), SWItems.GUNPART_HAMMER.get());
        int found = 0;
        for (int i = 0; i < 300; i++) {
            List<ItemStack> drops = roll(helper, table, commando, hunter);
            helper.assertTrue(drops.size() <= 1, "uma rolagem só: " + drops);
            for (ItemStack stack : drops) {
                helper.assertTrue(parts.contains(stack.getItem()) && stack.getCount() == 1, "uma peça de revólver: " + stack);
                RevolverPerks perks = stack.get(SWComponents.REVOLVER_PERKS.get());
                helper.assertTrue(perks != null && perks.perks().containsKey(RevolverPerk.LUCK), "com qualidades sorteadas: " + perks);
                found++;
            }
        }
        helper.assertTrue(found > 110 && found < 190, "peças em 300 rolagens: " + found);
        for (int i = 0; i < 50; i++) helper.assertTrue(roll(helper, table, commando, null).isEmpty(), "sem jogador, nada");
        helper.succeed();
    }

    /** Esmeraldas (1 ou 2) em metade das mortes; a outra metade era o saco de shaders, que ficou de fora. */
    @GameTest(maxTicks = 1)
    public void bulwarkLootIsEmeraldsOrNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Bulwark bulwark = engineer(helper, SWEntities.BULWARK.get(), new Vec3(4.5, 2.0, 4.5));
        LootTable table = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Steelworks.id("entities/bulwark")));
        FakePlayer hunter = FakePlayer.get(level, HUNTER);
        int found = 0;
        for (int i = 0; i < 300; i++) {
            List<ItemStack> drops = roll(helper, table, bulwark, hunter);
            helper.assertTrue(drops.size() <= 1, "uma rolagem só: " + drops);
            for (ItemStack stack : drops) {
                helper.assertTrue(stack.is(Items.EMERALD) && stack.getCount() >= 1 && stack.getCount() <= 2, "1 ou 2 esmeraldas: " + stack);
                found++;
            }
        }
        helper.assertTrue(found > 110 && found < 190, "rolagens com esmeralda em 300: " + found);
        for (int i = 0; i < 50; i++) helper.assertTrue(roll(helper, table, bulwark, null).isEmpty(), "sem jogador, nada");
        helper.succeed();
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
