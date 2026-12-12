package net.industrialnexus.steelworks.test;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.TurretBlock;
import net.industrialnexus.steelworks.block.entity.TurretBlockEntity;
import net.industrialnexus.steelworks.block.entity.TurretGunBlockEntity;
import net.industrialnexus.steelworks.item.bullet.Bullets;
import net.industrialnexus.steelworks.menu.TurretMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * Fatia 8o: a torreta de balas do IE. O alcance é 16 blocos e passa das arenas vizinhas, então toda torreta que atira
 * fica no modo de lista dos atacados, só com o nome do bicho desta prova — assim não mira em nada de outra arena. Os
 * bichos são creepers parados (não pegam fogo de dia).
 */
public class TurretGameTest {
    private static final BlockPos BASE = new BlockPos(2, 1, 4);
    private static final BlockPos TARGET = new BlockPos(6, 1, 4);

    /** Uma torreta posta direto, sem dono. */
    private static TurretGunBlockEntity turret(GameTestHelper helper, BlockPos abs) {
        ServerLevel level = helper.getLevel();
        BlockState state = SWBlocks.TURRET_GUN.get().defaultBlockState().setValue(TurretBlock.FACING, Direction.NORTH);
        level.setBlock(abs, state, Block.UPDATE_ALL);
        state.getBlock().setPlacedBy(level, abs, state, null, ItemStack.EMPTY);
        helper.assertTrue(level.getBlockEntity(abs) instanceof TurretGunBlockEntity, "a base deveria ter a entidade da torreta");
        return (TurretGunBlockEntity) level.getBlockEntity(abs);
    }

    /** Ligada, cheia, com cartuchos e mirando só no bicho com {@code name}. */
    private static TurretGunBlockEntity armed(GameTestHelper helper, String name, int bullets) {
        BlockPos abs = helper.absolutePos(BASE);
        TurretGunBlockEntity turret = turret(helper, abs);
        turret.setConfig(TurretBlockEntity.Config.DEFAULT.withWhitelist(true).withTargetList(List.of(name)));
        turret.setStoredEnergy(TurretBlockEntity.CAPACITY);
        turret.setItem(TurretGunBlockEntity.SLOT_AMMO, new ItemStack(SWItems.BULLET_CASULL.get(), bullets));
        return turret;
    }

    private static Mob target(GameTestHelper helper, String name) {
        Mob mob = EntityTypes.CREEPER.create(helper.getLevel(), EntitySpawnReason.MOB_SUMMONED);
        helper.assertTrue(mob != null, "deveria criar o creeper");
        mob.setNoAi(true);
        mob.setCustomName(Component.literal(name));
        mob.setPos(Vec3.atBottomCenterOf(helper.absolutePos(TARGET)));
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    private static void power(GameTestHelper helper) {
        helper.getLevel().setBlock(helper.absolutePos(BASE).south(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
    }

    private static boolean shotByTurret(LivingEntity entity) {
        return entity.getLastDamageSource() != null && entity.getLastDamageSource().is(Bullets.REVOLVER_CASULL_TURRET);
    }

    private static void useOn(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, float yaw) {
        player.setPos(Vec3.atCenterOf(abs).add(2.5, 1.0, 2.5));
        player.setYRot(yaw);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, hit);
    }

    /** Longe de tudo, para não ficar na linha de tiro. */
    private static void away(ServerPlayer player) {
        player.setPos(player.position().add(0.0, 80.0, 0.0));
    }

    private static int count(ServerLevel level, BlockPos around, net.minecraft.world.item.Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(2)).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /**
     * Posta pela mão: dois blocos de altura, virada para onde o jogador olhava, com quem pôs como dono e já na lista
     * (que poupa). Sem lugar em cima, nada é posto. A parte de cima tem a forma do canhão, encostada atrás.
     */
    @GameTest(maxTicks = 20)
    public void standsTwoTallWithTheOwnerSpared(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos floor = helper.absolutePos(new BlockPos(2, 0, 2));
        level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        useOn(helper, player, new ItemStack(SWBlocks.TURRET_GUN.get()), floor, -90.0F);
        BlockState base = level.getBlockState(floor.above());
        BlockState top = level.getBlockState(floor.above(2));
        helper.assertTrue(base.is(SWBlocks.TURRET_GUN.get()) && !base.getValue(TurretBlock.DUMMY) && base.getValue(TurretBlock.FACING) == Direction.EAST,
                "a base deveria estar no chão, virada para o leste (para onde o jogador olhava): " + base);
        helper.assertTrue(top.is(SWBlocks.TURRET_GUN.get()) && top.getValue(TurretBlock.DUMMY), "a parte de cima deveria estar em cima da base: " + top);
        helper.assertTrue(top.getShape(level, floor.above(2), net.minecraft.world.phys.shapes.CollisionContext.empty()).bounds()
                        .equals(new AABB(0.0, 0.0625, 0.125, 0.875, 0.875, 0.875)), "virada para o leste, a forma de cima deveria encostar no oeste");
        TurretGunBlockEntity turret = (TurretGunBlockEntity) level.getBlockEntity(floor.above());
        String name = player.getName().getString();
        helper.assertTrue(name.equals(turret.owner()), "quem pôs deveria ser o dono: " + turret.owner());
        helper.assertTrue(turret.config().targetList().equals(List.of(name)) && !turret.config().whitelist(),
                "o dono deveria entrar na lista dos poupados: " + turret.config());
        helper.assertFalse(turret.isValidTarget(player, true), "o dono, na lista, não deveria ser alvo");
        BlockPos blocked = helper.absolutePos(new BlockPos(5, 0, 2));
        level.setBlock(blocked, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(blocked.above(2), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        useOn(helper, player, new ItemStack(SWBlocks.TURRET_GUN.get()), blocked, -90.0F);
        helper.assertTrue(level.getBlockState(blocked.above()).isAir(), "sem lugar em cima, a torreta não deveria ser posta");
        helper.succeed();
    }

    /**
     * Quebrar a base solta a torreta com a configuração e o que tinha dentro; quebrar a parte de cima, como no IE, leva
     * a base sem soltar os cartuchos e a torreta volta de fábrica. Posta de novo, a configuração volta junto.
     */
    @GameTest(maxTicks = 20)
    public void breakingKeepsTheConfigButTheTopLosesTheAmmo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos first = helper.absolutePos(new BlockPos(1, 1, 1));
        TurretGunBlockEntity turret = turret(helper, first);
        turret.setConfig(TurretBlockEntity.Config.DEFAULT.withWhitelist(true).withAttackAnimals(true).withTargetList(List.of("Fulano")));
        turret.setItem(TurretGunBlockEntity.SLOT_AMMO, new ItemStack(SWItems.BULLET_CASULL.get(), 12));
        turret.setItem(TurretGunBlockEntity.SLOT_CASINGS, new ItemStack(SWItems.EMPTY_CASING.get(), 5));
        level.destroyBlock(first, true);
        helper.assertTrue(level.getBlockState(first.above()).isAir(), "a parte de cima deveria sair junto com a base");
        BlockPos second = helper.absolutePos(new BlockPos(6, 1, 6));
        TurretGunBlockEntity other = turret(helper, second);
        other.setItem(TurretGunBlockEntity.SLOT_AMMO, new ItemStack(SWItems.BULLET_CASULL.get(), 7));
        level.destroyBlock(second.above(), true);
        helper.assertTrue(level.getBlockState(second).isAir(), "a base deveria sair junto com a parte de cima");
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(count(level, first, SWBlocks.TURRET_GUN.get().asItem()) == 1, "a base deveria soltar uma torreta");
            helper.assertTrue(count(level, first, SWItems.BULLET_CASULL.get()) == 12, "a base deveria soltar os cartuchos");
            helper.assertTrue(count(level, first, SWItems.EMPTY_CASING.get()) == 5, "a base deveria soltar as cápsulas");
            ItemEntity dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(first).inflate(2)).stream()
                    .filter(entity -> entity.getItem().is(SWBlocks.TURRET_GUN.get().asItem())).findFirst().orElseThrow();
            TurretBlockEntity.Config config = dropped.getItem().get(SWComponents.TURRET_DATA.get());
            helper.assertTrue(config != null && config.whitelist() && config.attackAnimals() && config.targetList().equals(List.of("Fulano")),
                    "a torreta quebrada deveria levar a configuração: " + config);
            helper.assertTrue(count(level, second, SWBlocks.TURRET_GUN.get().asItem()) == 1, "a parte de cima deveria soltar uma torreta");
            helper.assertTrue(count(level, second, SWItems.BULLET_CASULL.get()) == 0, "quebrando em cima, os cartuchos se perdem, como no IE");
            ItemEntity topDrop = level.getEntitiesOfClass(ItemEntity.class, new AABB(second).inflate(2)).stream()
                    .filter(entity -> entity.getItem().is(SWBlocks.TURRET_GUN.get().asItem())).findFirst().orElseThrow();
            helper.assertTrue(topDrop.getItem().get(SWComponents.TURRET_DATA.get()) == null, "a de cima deveria voltar sem configuração");
            // posta de novo, a configuração volta e o dono entra na lista
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            BlockPos floor = helper.absolutePos(new BlockPos(2, 0, 6));
            level.setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            useOn(helper, player, dropped.getItem().copy(), floor, 0.0F);
            helper.assertTrue(level.getBlockEntity(floor.above()) instanceof TurretGunBlockEntity, "a torreta deveria ser posta de novo");
            TurretGunBlockEntity placed = (TurretGunBlockEntity) level.getBlockEntity(floor.above());
            helper.assertTrue(placed.config().whitelist() && placed.config().attackAnimals()
                            && placed.config().targetList().equals(List.of("Fulano", player.getName().getString())),
                    "posta de novo, deveria voltar com a configuração e o dono na lista: " + placed.config());
            helper.succeed();
        });
    }

    /**
     * Ligada pela redstone: acha o creeper da lista, carrega 5 tiques e atira. O tiro é da torreta (o dano de torreta
     * do cartucho), a cápsula fica na casa de baixo e a energia sai: 64 Flux por tique vigiando e 32 por tiro.
     */
    @GameTest(maxTicks = 200)
    public void shootsTheListedTargetAndKeepsTheCasing(GameTestHelper helper) {
        String name = "Alvo da Torreta 8o-1";
        TurretGunBlockEntity turret = armed(helper, name, 10);
        Mob creeper = target(helper, name);
        power(helper);
        long watch = Voltages.energy(64), shot = TurretGunBlockEntity.SHOT_ENERGY;
        helper.succeedWhen(() -> {
            helper.assertTrue(shotByTurret(creeper), "o creeper da lista deveria levar o tiro da torreta");
            int fired = 10 - turret.getItem(TurretGunBlockEntity.SLOT_AMMO).getCount();
            ItemStack casings = turret.getItem(TurretGunBlockEntity.SLOT_CASINGS);
            helper.assertTrue(fired >= 1 && casings.is(SWItems.EMPTY_CASING.get()) && casings.getCount() == fired,
                    "cada tiro deveria deixar uma cápsula na casa de baixo: " + fired + " / " + casings);
            long spent = TurretBlockEntity.CAPACITY - turret.storedEnergy();
            long watching = spent - fired * shot;
            helper.assertTrue(watching > 0 && watching % watch == 0, "deveria gastar 64 Flux por tique e 32 por tiro: " + spent);
        });
    }

    /**
     * Sem sinal, parada: não gasta nem atira. A chave de fenda em pé não faz nada; agachado (também na parte de cima),
     * inverte a redstone e ela passa a atirar sem sinal. Com a ejeção ligada, a cápsula cai ao lado do canhão.
     */
    @GameTest(maxTicks = 260)
    public void screwdriverInvertsAndCasingsCanBeExpelled(GameTestHelper helper) {
        String name = "Alvo da Torreta 8o-2";
        TurretGunBlockEntity turret = armed(helper, name, 10);
        turret.setExtraOption(true);
        Mob creeper = target(helper, name);
        ServerLevel level = helper.getLevel();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(turret.storedEnergy() == TurretBlockEntity.CAPACITY, "sem sinal, a torreta não deveria gastar");
            helper.assertFalse(shotByTurret(creeper), "sem sinal, a torreta não deveria atirar");
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.SCREWDRIVER.get()));
            turret.screwdriver(player);
            helper.assertFalse(turret.config().redstoneControlInverted(), "em pé, a chave de fenda não deveria inverter");
            player.setShiftKeyDown(true);
            BlockPos top = helper.absolutePos(BASE).above();
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(turret.config().redstoneControlInverted(), "agachado, a chave de fenda na parte de cima deveria inverter");
            away(player);
            helper.succeedWhen(() -> {
                helper.assertTrue(shotByTurret(creeper), "invertida, a torreta deveria atirar sem sinal");
                helper.assertTrue(turret.getItem(TurretGunBlockEntity.SLOT_CASINGS).isEmpty(), "ejetando, a casa das cápsulas deveria ficar vazia");
                helper.assertTrue(count(level, helper.absolutePos(BASE), SWItems.EMPTY_CASING.get()) >= 1, "a cápsula deveria cair ao lado do canhão");
            });
        });
    }

    /** Com a casa das cápsulas cheia de outra coisa, a torreta mira mas não atira: não tem onde pôr a cápsula. */
    @GameTest(maxTicks = 80)
    public void aFullCasingSlotHoldsFire(GameTestHelper helper) {
        String name = "Alvo da Torreta 8o-3";
        TurretGunBlockEntity turret = armed(helper, name, 10);
        turret.setItem(TurretGunBlockEntity.SLOT_CASINGS, new ItemStack(SWItems.EMPTY_SHELL.get(), 3));
        Mob creeper = target(helper, name);
        power(helper);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(turret.target() == creeper, "a torreta deveria mirar no creeper");
            helper.assertTrue(turret.getItem(TurretGunBlockEntity.SLOT_AMMO).getCount() == 10, "sem lugar para a cápsula, não deveria atirar");
            helper.assertFalse(shotByTurret(creeper), "o creeper não deveria levar tiro");
            helper.succeed();
        });
    }

    /**
     * As regras de alvo: por padrão a lista poupa e só os monstros são alvo; animais, jogadores e neutros vêm com as
     * caixas. O nome do tipo também vale na lista. Quem não é o dono não abre a tela nem consegue quebrar.
     */
    @GameTest(maxTicks = 20)
    public void targetRulesAndOwnerRights(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TurretGunBlockEntity turret = turret(helper, helper.absolutePos(BASE));
        Mob creeper = EntityTypes.CREEPER.create(level, EntitySpawnReason.MOB_SUMMONED);
        Mob pig = EntityTypes.PIG.create(level, EntitySpawnReason.MOB_SUMMONED);
        Mob villager = EntityTypes.VILLAGER.create(level, EntitySpawnReason.MOB_SUMMONED);
        FakePlayer stranger = FakePlayer.get(level, new GameProfile(UUID.fromString("5f0b4c7e-8a1d-4a51-9a0e-3a2f8d0c8b11"), "Intruso"));
        helper.assertTrue(turret.isValidTarget(creeper, false), "um monstro deveria ser alvo por padrão");
        helper.assertFalse(turret.isValidTarget(pig, false), "um animal só deveria ser alvo com a caixa marcada");
        helper.assertFalse(turret.isValidTarget(villager, false), "um neutro só deveria ser alvo com a caixa marcada");
        helper.assertFalse(turret.isValidTarget(stranger, false), "um jogador só deveria ser alvo com a caixa marcada");
        turret.setConfig(turret.config().withAttackAnimals(true).withAttackNeutrals(true).withAttackPlayers(true)
                .withTargetList(List.of(creeper.getType().getDescription().getString())));
        helper.assertFalse(turret.isValidTarget(creeper, false), "o nome do tipo na lista deveria poupar o creeper");
        helper.assertTrue(turret.isValidTarget(pig, false) && turret.isValidTarget(villager, false) && turret.isValidTarget(stranger, false),
                "com as caixas marcadas, animais, neutros e jogadores deveriam ser alvo");
        turret.placedBy(helper.makeMockServerPlayerInLevel());
        helper.assertFalse(turret.hasOwnerRights(stranger), "quem não é o dono não deveria ter direito");
        helper.assertFalse(turret.canUseGui(stranger), "quem não é o dono não deveria abrir a tela");
        helper.assertTrue(SWBlocks.TURRET_GUN.get().defaultBlockState().getDestroyProgress(stranger, level, helper.absolutePos(BASE)) == 0.0F,
                "quem não é o dono não deveria conseguir quebrar");
        helper.assertTrue(SWBlocks.TURRET_GUN.get().defaultBlockState().setValue(TurretBlock.DUMMY, true)
                .getDestroyProgress(stranger, level, helper.absolutePos(BASE).above()) == 0.0F, "nem pela parte de cima");
        helper.succeed();
    }

    /**
     * A tela: pôr e tirar nomes (no IE 12.4.2 isso dava erro; aqui funciona), as caixas e a ejeção; o Shift leva o
     * cartucho do inventário para a casa de cima. A energia entra pela base, por qualquer lado; cartuchos entram e
     * cápsulas saem só por baixo e por trás.
     */
    @GameTest(maxTicks = 20)
    public void theMenuAndThePorts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(BASE);
        TurretGunBlockEntity turret = turret(helper, abs);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        TurretMenu.Gun menu = new TurretMenu.Gun(1, player.getInventory(), turret);
        menu.receive("add", 0, "Fulano");
        menu.receive("add", 0, "Beltrano");
        menu.receive("remove", 0, "");
        menu.receive("whitelist", 1, "");
        menu.receive("attackPlayers", 1, "");
        menu.receive("extra", 1, "");
        helper.assertTrue(turret.config().targetList().equals(List.of("Beltrano")), "a lista deveria ter só o segundo nome: " + turret.config());
        helper.assertTrue(turret.config().whitelist() && turret.config().attackPlayers() && menu.extraOption() && menu.attackPlayers(),
                "as caixas e a ejeção deveriam mudar: " + turret.config());
        player.getInventory().setItem(9, new ItemStack(SWItems.BULLET_CASULL.get(), 20));
        menu.quickMoveStack(player, 2);
        helper.assertTrue(turret.getItem(TurretGunBlockEntity.SLOT_AMMO).getCount() == 20, "o Shift deveria levar os cartuchos para a casa de cima");
        for (Direction side : Direction.values()) {
            helper.assertTrue(CraftEnergyApi.NODE.find(level, abs, side) != null, "a base deveria receber energia por " + side);
        }
        Direction back = turret.facing().getOpposite();
        helper.assertTrue(insert(level, abs, back) == 1 && insert(level, abs, Direction.DOWN) == 1, "por trás e por baixo, o cartucho deveria entrar");
        helper.assertTrue(insert(level, abs, turret.facing()) == 0 && insert(level, abs, Direction.UP) == 0, "pela frente e por cima, não");
        turret.setItem(TurretGunBlockEntity.SLOT_CASINGS, new ItemStack(SWItems.EMPTY_CASING.get(), 4));
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, abs, back);
        try (Transaction transaction = Transaction.openOuter()) {
            long casings = storage.extract(ItemVariant.of(SWItems.EMPTY_CASING.get()), 64, transaction);
            long bullets = storage.extract(ItemVariant.of(SWItems.BULLET_CASULL.get()), 64, transaction);
            helper.assertTrue(casings == 4 && bullets == 0, "por trás deveriam sair só as cápsulas: " + casings + " / " + bullets);
        }
        helper.succeed();
    }

    private static long insert(ServerLevel level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) return 0;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(SWItems.BULLET_CASULL.get()), 1, transaction);
            transaction.commit();
            return inserted;
        }
    }
}
