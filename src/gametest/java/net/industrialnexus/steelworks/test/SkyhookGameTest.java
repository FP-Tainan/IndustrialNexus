package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.entity.SkyhookUserData;
import net.industrialnexus.steelworks.entity.SkylineHelper;
import net.industrialnexus.steelworks.entity.SkylineHook;
import net.industrialnexus.steelworks.item.ElectricEquipment;
import net.industrialnexus.steelworks.item.SkyhookItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8j do Steelworks: o gancho do engenheiro. Pegar o fio passando os olhos por ele, descer pela gravidade até a
 * ponta e soltar com o gancho esfriando, trocar de fio no cruzamento pelo olhar, o limite de velocidade, a queda que
 * dói ao agarrar, o golpe solto, e as três melhorias: o motor de alto torque, a empunhadura isolada e os ganchos de
 * impacto pesado.
 */
public class SkyhookGameTest {
    /** Conector em cima de uma coluna de pedra de {@code height} blocos, na casa {@code (x, z)}; devolve o ponto. */
    private static ConnectionPoint connector(GameTestHelper helper, ConnectorKind kind, int x, int height, int z) {
        for (int y = 1; y <= height; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        BlockPos rel = new BlockPos(x, height + 1, z);
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return new ConnectionPoint(helper.absolutePos(rel), 0);
    }

    /** Estica um fio de cobre entre os dois conectores com o rolo, como o jogador; devolve a ligação. */
    private static Connection wire(GameTestHelper helper, ConnectionPoint a, ConnectionPoint b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, coil);
        for (ConnectionPoint point : List.of(a, b)) {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(point.pos()), Direction.UP, point.pos(), false);
            player.gameMode.useItemOn(player, helper.getLevel(), coil, InteractionHand.MAIN_HAND, hit);
        }
        player.discard();
        return WireNetwork.get(helper.getLevel()).at(a).stream().filter(c -> c.isEnd(b)).findFirst()
                .orElseThrow(() -> helper.assertionException("o fio deveria ligar " + a + " a " + b));
    }

    /** O ponto do fio a {@code pos} da ponta A, no mundo. */
    private static Vec3 along(Connection connection, double pos) {
        return connection.point(pos, connection.endA()).add(Vec3.atLowerCornerOf(connection.endA().pos()));
    }

    /** Jogador de mentira com o gancho na mão e os olhos no ponto {@code eyes} do mundo, sem voo de criativo. */
    private static ServerPlayer holder(GameTestHelper helper, Vec3 eyes, ItemStack skyhook) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.getInventory().clearContent();
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.getAbilities().instabuild = false;
        player.snapTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, skyhook);
        return player;
    }

    /** Vira o jogador para o ponto do mundo. */
    private static void look(ServerPlayer player, Vec3 target) {
        Vec3 d = target.subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.snapTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
    }

    /** Segura o uso e passa um tique de uso, como quem aperta o botão com os olhos no fio. */
    private static void grab(ServerLevel level, ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        stack.getItem().use(level, player, InteractionHand.MAIN_HAND);
        stack.getItem().onUseTick(level, player, stack, SkyhookItem.USE_DURATION - 1);
    }

    private static ItemStack upgraded(GameTestHelper helper, ToolUpgradeItem.Kind... kinds) {
        ItemStack stack = new ItemStack(SWItems.SKYHOOK.get());
        for (int i = 0; i < kinds.length; i++) ToolContents.set(stack, i, new ItemStack(SWItems.TOOL_UPGRADES.get(kinds[i]).get()));
        SWItems.SKYHOOK.get().recalculateUpgrades(stack, helper.getLevel());
        return stack;
    }

    /**
     * Com os olhos no fio, segurar o uso pendura o jogador num gancho invisível, no fio, logo acima da cabeça; o estado
     * passa a "segurando e pendurado". O botão pode ser solto na viagem; usar de novo solta o fio, com o gancho esfriando
     * dez tiques, e um dano no gancho também solta.
     */
    @GameTest
    public void theSkyhookGrabsTheWire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Connection connection = wire(helper, connector(helper, ConnectorKind.LV, 0, 4, 3), connector(helper, ConnectorKind.LV, 7, 4, 3));
        Vec3 middle = along(connection, 0.5);
        ServerPlayer player = holder(helper, middle, new ItemStack(SWItems.SKYHOOK.get()));
        helper.assertTrue(connection.equals(SkylineHelper.connectionMovedThrough(level, player)), "os olhos estão no fio");
        grab(level, player);
        helper.assertTrue(player.getVehicle() instanceof SkylineHook, "pendurado no gancho");
        SkylineHook hook = (SkylineHook) player.getVehicle();
        helper.assertTrue(hook.getConnection() == connection && hook.position().distanceTo(middle) < 0.2,
                "o gancho no fio, onde estavam os olhos: " + hook.position() + " e " + middle);
        helper.assertTrue(hook.isInvisible() && !hook.isPickable(), "invisível e sem caixa de clique");
        helper.assertValueEqual(SkyhookUserData.of(player).status(), SkyhookUserData.Status.HOLDING_RIDING, "segurando e pendurado");
        hook.positionRider(player);
        helper.assertTrue(player.getY() < hook.getY() - 2.0, "o jogador pendurado embaixo do fio: " + player.getY() + " e " + hook.getY());
        // o botão solto: segue pendurado
        player.releaseUsingItem();
        helper.assertTrue(player.getVehicle() == hook, "soltar o botão não solta o fio");
        helper.assertValueEqual(SkyhookUserData.of(player).status(), SkyhookUserData.Status.RIDING, "só pendurado");
        // usar de novo, pendurado, solta
        player.getMainHandItem().getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!player.isPassenger() && hook.isRemoved(), "usar de novo solta");
        helper.assertValueEqual(SkyhookUserData.of(player).status(), SkyhookUserData.Status.NONE, "e o gancho fica livre");
        helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "esfriando");
        // de novo no fio; um dano no gancho o solta
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(player.getMainHandItem()));
        player.snapTo(middle.x, middle.y - player.getEyeHeight(), middle.z, 0.0F, 0.0F);
        grab(level, player);
        helper.assertTrue(player.getVehicle() instanceof SkylineHook, "pendurado outra vez");
        SkylineHook second = (SkylineHook) player.getVehicle();
        second.hurtServer(level, level.damageSources().generic(), 1.0F);
        helper.assertTrue(!player.isPassenger() && second.isRemoved(), "um dano no gancho solta");
        helper.succeed();
    }

    /**
     * Num fio que desce, sem tecla nenhuma, a gravidade leva o gancho até a ponta de baixo; lá, sem outro fio, ele solta o
     * jogador com o gancho esfriando, e a distância vai para a estatística.
     */
    @GameTest(maxTicks = 200)
    public void gravityTakesTheHookDownTheWire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConnectionPoint high = connector(helper, ConnectorKind.LV, 0, 5, 3);
        ConnectionPoint low = connector(helper, ConnectorKind.LV, 7, 2, 3);
        Connection connection = wire(helper, high, low);
        double highPos = high.equals(connection.endA()) ? 0.3 : 0.7;
        Vec3 start = along(connection, highPos);
        ServerPlayer player = holder(helper, start, new ItemStack(SWItems.SKYHOOK.get()));
        grab(level, player);
        helper.assertTrue(player.getVehicle() instanceof SkylineHook, "pendurado no gancho");
        SkylineHook hook = (SkylineHook) player.getVehicle();
        double[] lowest = {hook.getY()};
        helper.onEachTick(() -> {
            if (!hook.isRemoved()) lowest[0] = Math.min(lowest[0], hook.getY());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hook.isRemoved() && !player.isPassenger(), "o gancho chega à ponta e solta");
            helper.assertTrue(lowest[0] < start.y - 1.0, "desceu pelo fio");
            Vec3 lowEnd = Vec3.atCenterOf(low.pos());
            helper.assertTrue(Math.abs(player.getX() - lowEnd.x) + Math.abs(player.getZ() - lowEnd.z) < 1.5,
                    "solto na ponta de baixo: " + player.position() + " e " + lowEnd);
            helper.assertTrue(player.getCooldowns().isOnCooldown(player.getMainHandItem()), "o gancho esfria");
            helper.assertTrue(player.getStats().getValue(Stats.CUSTOM.get(SkylineHook.SKYHOOK_DISTANCE)) > 100, "a distância conta");
        });
    }

    /**
     * No fim do fio, o gancho segue pelo fio do cruzamento que mais se alinha com o olhar; sem outro fio, solta. A
     * velocidade passa para o fio novo.
     */
    @GameTest
    public void theHookFollowsTheLookAtAJunction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ConnectionPoint hub = connector(helper, ConnectorKind.LV_RELAY, 4, 4, 4);
        Connection west = wire(helper, connector(helper, ConnectorKind.LV, 0, 4, 4), hub);
        Connection east = wire(helper, hub, connector(helper, ConnectorKind.LV, 7, 4, 4));
        Connection south = wire(helper, hub, connector(helper, ConnectorKind.LV, 4, 4, 7));
        ConnectionPoint westEnd = west.other(hub);
        ServerPlayer player = holder(helper, along(west, 0.5), new ItemStack(SWItems.SKYHOOK.get()));
        SkylineHook hook = new SkylineHook(level, west, westEnd, 0.95, InteractionHand.MAIN_HAND, 0.2, false, 1.0F);
        look(player, Vec3.atCenterOf(east.other(hub).pos()));
        hook.switchConnection(hub, player, 0.05);
        helper.assertTrue(hook.getConnection() == east && hub.equals(hook.start), "olhando para leste, segue a leste");
        helper.assertTrue(Math.abs(hook.horizontalSpeed - 0.2) < 0.05, "com a velocidade que trazia: " + hook.horizontalSpeed);
        SkylineHook other = new SkylineHook(level, west, westEnd, 0.95, InteractionHand.MAIN_HAND, 0.2, false, 1.0F);
        look(player, Vec3.atCenterOf(south.other(hub).pos()));
        other.switchConnection(hub, player, 0.05);
        helper.assertTrue(other.getConnection() == south, "olhando para o sul, segue ao sul");
        SkylineHook lone = new SkylineHook(level, east, hub, 0.95, InteractionHand.MAIN_HAND, 0.2, false, 1.0F);
        lone.switchConnection(east.other(hub), player, 0.05);
        helper.assertTrue(lone.isRemoved(), "na ponta sem outro fio, solta");
        helper.succeed();
    }

    /**
     * Agachado, o uso liga e desliga o limite de velocidade, sem pegar fio. Com o limite, o gancho não passa de 0,25
     * bloco por tique, nem num fio bem inclinado.
     */
    @GameTest(maxTicks = 100)
    public void theSpeedLimitHoldsTheHook(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack skyhook = new ItemStack(SWItems.SKYHOOK.get());
        ServerPlayer toggler = holder(helper, helper.absoluteVec(new Vec3(1.5, 2.6, 1.5)), skyhook);
        toggler.setShiftKeyDown(true);
        helper.assertTrue(!SkyhookItem.shouldLimitSpeed(skyhook), "vem sem limite");
        skyhook.getItem().use(level, toggler, InteractionHand.MAIN_HAND);
        helper.assertTrue(SkyhookItem.shouldLimitSpeed(skyhook) && !toggler.isUsingItem(), "agachado, liga o limite sem segurar");
        skyhook.getItem().use(level, toggler, InteractionHand.MAIN_HAND);
        helper.assertTrue(!SkyhookItem.shouldLimitSpeed(skyhook), "e desliga");
        toggler.discard();
        ConnectionPoint high = connector(helper, ConnectorKind.LV, 0, 6, 3);
        ConnectionPoint low = connector(helper, ConnectorKind.LV, 7, 1, 3);
        Connection connection = wire(helper, high, low);
        ItemStack limited = new ItemStack(SWItems.SKYHOOK.get());
        SkyhookItem.setLimitSpeed(limited, true);
        ServerPlayer player = holder(helper, along(connection, high.equals(connection.endA()) ? 0.2 : 0.8), limited);
        grab(level, player);
        helper.assertTrue(player.getVehicle() instanceof SkylineHook, "pendurado no gancho");
        SkylineHook hook = (SkylineHook) player.getVehicle();
        double[] fastest = {0.0};
        helper.onEachTick(() -> {
            if (!hook.isRemoved()) fastest[0] = Math.max(fastest[0], hook.getSpeed());
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(hook.isRemoved(), "o gancho chega à ponta");
            helper.assertTrue(fastest[0] > 0.2 && fastest[0] <= 0.25 + 1.0E-6, "a velocidade para em 0,25: " + fastest[0]);
        });
    }

    /** Zumbi parado, sem armadura, com os olhos no ponto {@code eyes} do mundo. */
    private static Zombie zombie(GameTestHelper helper, Vec3 eyes) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) zombie.setItemSlot(slot, ItemStack.EMPTY);
        zombie.snapTo(eyes.x, eyes.y - zombie.getEyeHeight(), eyes.z, 0.0F, 0.0F);
        zombie.setDeltaMovement(Vec3.ZERO);
        return zombie;
    }

    /**
     * Agarrar o fio caindo dói como queda, a 40%; agarrar parado, não. A conta da altura pela velocidade é a da queda do
     * vanilla. O jogador de mentira nasce sem levar dano, então quem agarra o fio aqui é um zumbi.
     */
    @GameTest
    public void grabbingWhileFallingHurts(GameTestHelper helper) {
        helper.assertTrue(Math.abs(SkylineHelper.fallDistanceFromSpeed(-1.0) - 7.1) < 0.2, "a 1 bloco por tique, uns 7 blocos de queda: "
                + SkylineHelper.fallDistanceFromSpeed(-1.0));
        Connection connection = wire(helper, connector(helper, ConnectorKind.LV, 0, 4, 3), connector(helper, ConnectorKind.LV, 7, 4, 3));
        Zombie still = zombie(helper, along(connection, 0.5));
        SkylineHelper.spawnHook(still, connection, InteractionHand.MAIN_HAND, false, 1.0F);
        helper.assertTrue(still.getVehicle() instanceof SkylineHook && still.getHealth() == still.getMaxHealth(), "parado, não dói");
        Zombie falling = zombie(helper, along(connection, 0.4));
        falling.setDeltaMovement(0.0, -1.5, 0.0);
        SkylineHelper.spawnHook(falling, connection, InteractionHand.MAIN_HAND, false, 1.0F);
        // a 1,5 por tique são uns 18,6 blocos: (18,6 - 3) × 0,4 arredondado para baixo dá 6
        helper.assertTrue(falling.getVehicle() instanceof SkylineHook, "pendurado");
        helper.assertValueEqual(falling.getMaxHealth() - falling.getHealth(), 6.0F, "caindo, dói");
        helper.assertValueEqual(falling.fallDistance, 0.0, "e a queda zera");
        helper.succeed();
    }

    /**
     * As três melhorias são só do gancho e cabem juntas. O motor de alto torque põe a inclinação pela metade; os ganchos
     * de impacto pesado fazem o golpe de quem cai crescer como o da maça, e zeram a queda depois do golpe; a empunhadura
     * isolada segura o choque do fio, pendurado ou segurando o uso, e só ele.
     */
    @GameTest
    public void theUpgradesOfTheSkyhook(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ToolUpgradeItem.Kind kind : List.of(ToolUpgradeItem.Kind.SKYHOOK_SLOPE, ToolUpgradeItem.Kind.SKYHOOK_INSULATION,
                ToolUpgradeItem.Kind.SKYHOOK_MACE)) {
            ItemStack upgrade = new ItemStack(SWItems.TOOL_UPGRADES.get(kind).get());
            List<String> types = List.copyOf(((ToolUpgrade) upgrade.getItem()).upgradeTypes(upgrade));
            helper.assertTrue(types.equals(List.of(SkyhookItem.TYPE)), kind + " é só do gancho: " + types);
        }
        helper.assertValueEqual(SkyhookItem.slopeModifier(new ItemStack(SWItems.SKYHOOK.get())), 1.0F, "sem motor, inclinação inteira");
        helper.assertValueEqual(SkyhookItem.slopeModifier(upgraded(helper, ToolUpgradeItem.Kind.SKYHOOK_SLOPE)), 0.5F, "com o motor, metade");
        // a maça
        ItemStack mace = upgraded(helper, ToolUpgradeItem.Kind.SKYHOOK_MACE, ToolUpgradeItem.Kind.SKYHOOK_SLOPE);
        helper.assertTrue(UpgradeableTool.upgrades(mace).has(ToolUpgrades.MACE) && UpgradeableTool.upgrades(mace).has(ToolUpgrades.SLOPE),
                "duas melhorias juntas");
        ServerPlayer smasher = holder(helper, helper.absoluteVec(new Vec3(1.5, 2.6, 1.5)), mace);
        var source = level.damageSources().playerAttack(smasher);
        float[][] cases = {{1.0F, 0.0F}, {2.0F, 8.0F}, {5.0F, 16.0F}, {10.0F, 24.0F}};
        for (float[] c : cases) {
            smasher.fallDistance = c[0];
            helper.assertValueEqual(mace.getItem().getAttackDamageBonus(smasher, 6.0F, source), c[1], "o bônus caindo " + c[0]);
        }
        ItemStack plain = new ItemStack(SWItems.SKYHOOK.get());
        smasher.setItemInHand(InteractionHand.MAIN_HAND, plain);
        helper.assertValueEqual(plain.getItem().getAttackDamageBonus(smasher, 6.0F, source), 0.0F, "sem os ganchos pesados, nada");
        smasher.setItemInHand(InteractionHand.MAIN_HAND, mace);
        smasher.fallDistance = 5.0;
        mace.getItem().postHurtEnemy(mace, smasher, smasher);
        helper.assertValueEqual(smasher.fallDistance, 0.0, "depois do golpe, a queda zera");
        // a empunhadura isolada
        ItemStack insulated = upgraded(helper, ToolUpgradeItem.Kind.SKYHOOK_INSULATION);
        ServerPlayer rider = holder(helper, helper.absoluteVec(new Vec3(5.5, 2.6, 5.5)), insulated);
        float level1 = WireType.COPPER.electricLevel();
        helper.assertValueEqual(ElectricEquipment.strike(rider, 10.0F, level1, true), 10.0F, "sem segurar nem estar pendurado, o choque passa");
        rider.startUsingItem(InteractionHand.MAIN_HAND);
        helper.assertValueEqual(ElectricEquipment.strike(rider, 10.0F, level1, true), 0.0F, "segurando o uso, o choque do fio não passa");
        helper.assertValueEqual(ElectricEquipment.strike(rider, 10.0F, ElectricEquipment.TESLA_HIGH, false), 10.0F, "o da bobina passa");
        rider.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.SKYHOOK.get()));
        rider.startUsingItem(InteractionHand.MAIN_HAND);
        helper.assertValueEqual(ElectricEquipment.strike(rider, 10.0F, level1, true), 10.0F, "sem a empunhadura, passa");
        helper.succeed();
    }
}
