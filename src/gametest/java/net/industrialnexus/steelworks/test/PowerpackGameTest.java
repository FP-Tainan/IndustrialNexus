package net.industrialnexus.steelworks.test;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEComponents;
import net.industrialnexus.energy.content.item.EnergyItems;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.block.entity.ElectromagnetBlockEntity;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.item.PowerpackItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.item.tool.ToolUpgrade;
import net.industrialnexus.steelworks.item.tool.ToolUpgrades;
import net.industrialnexus.steelworks.item.tool.UpgradeableTool;
import net.industrialnexus.steelworks.recipe.PowerpackAttachRecipe;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8l do Steelworks: a mochila acumuladora. A energia fica no capacitor posto na prancheta (o criativo não serve);
 * vestida no peito ou presa a um peitoral, carrega o que está nas mãos e a armadura, 256 Flux por peça e por tique, e,
 * com a indução, o inventário de quatro em quatro tiques; o eletroímã puxa os itens soltos; a bobina dá choque em quem
 * bate de perto; e a antena se prende ao fio desencapado acima da cabeça e tira dele 32 Flux por tique.
 */
public class PowerpackGameTest {
    private static final long FLUX = Voltages.energy(1);

    /** Jogador de mentira que leva dano e anda: a ligação dá-se por carregada e o criativo perde os poderes. */
    private static ServerPlayer player(GameTestHelper helper, Vec3 feet) {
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

    /** A mochila com um capacitor de baixa tensão carregado com {@code flux} e as melhorias dadas. */
    private static ItemStack pack(GameTestHelper helper, long flux, ToolUpgradeItem.Kind... kinds) {
        ItemStack pack = new ItemStack(SWItems.POWERPACK.get());
        ItemStack capacitor = new ItemStack(SWBlocks.CAPACITOR_LV.get());
        if (flux > 0) capacitor.set(CEComponents.STORED_ENERGY.get(), flux * FLUX);
        ToolContents.set(pack, 0, capacitor);
        for (int i = 0; i < kinds.length; i++) ToolContents.set(pack, 2 + i, new ItemStack(SWItems.TOOL_UPGRADES.get(kinds[i]).get()));
        SWItems.POWERPACK.get().recalculateUpgrades(pack, helper.getLevel());
        return pack;
    }

    /** Um escudo com a lâmpada: uma ferramenta de energia vazia, de 3.200 Flux. */
    private static ItemStack tool(GameTestHelper helper) {
        ItemStack shield = new ItemStack(SWItems.SHIELD.get());
        ToolContents.set(shield, 0, new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.SHIELD_FLASH).get()));
        SWItems.SHIELD.get().recalculateUpgrades(shield, helper.getLevel());
        return shield;
    }

    private static long flux(ItemStack stack) {
        return EnergyItems.getStored(stack) / FLUX;
    }

    /**
     * A energia da mochila fica no capacitor: a capacidade é a dele (100.000 Flux no de baixa tensão), o que entra vai
     * para o componente do capacitor, e sem capacitor, ou com o criativo, a mochila não guarda nada. A casa do capacitor
     * só aceita capacitores e a do estandarte, estandartes.
     */
    @GameTest
    public void theEnergyLivesInTheCapacitor(GameTestHelper helper) {
        ItemStack pack = pack(helper, 0);
        helper.assertValueEqual(SWItems.POWERPACK.get().energyCapacity(pack), Voltages.energy(100_000), "a capacidade do capacitor BT");
        long moved = EnergyItems.charge(pack, Voltages.energy(500), Voltages.LOW, false);
        helper.assertValueEqual(moved, Voltages.energy(500), "a mochila aceita a carga de uma vez");
        ItemStack capacitor = PowerpackItem.capacitor(pack);
        helper.assertValueEqual(capacitor.get(CEComponents.STORED_ENERGY.get()), Voltages.energy(500), "a carga fica no capacitor");
        helper.assertTrue(pack.get(CEComponents.STORED_ENERGY.get()) == null, "e não na própria mochila");
        helper.assertValueEqual(flux(pack), 500L, "a mochila lê o capacitor");

        ItemStack empty = new ItemStack(SWItems.POWERPACK.get());
        helper.assertValueEqual(SWItems.POWERPACK.get().energyCapacity(empty), 0L, "sem capacitor, nada");
        helper.assertValueEqual(EnergyItems.charge(empty, Voltages.energy(500), Voltages.LOW, false), 0L, "sem capacitor não carrega");
        ItemStack creative = new ItemStack(SWItems.POWERPACK.get());
        ToolContents.set(creative, 0, new ItemStack(SWBlocks.CAPACITOR_CREATIVE.get()));
        helper.assertTrue(PowerpackItem.isCapacitor(ToolContents.get(creative, 0)), "o criativo entra na casa");
        helper.assertValueEqual(SWItems.POWERPACK.get().energyCapacity(creative), 0L, "mas, como no IE, não dá energia");

        List<UpgradeableTool.Spec> slots = SWItems.POWERPACK.get().workbenchSlots(pack);
        helper.assertValueEqual(slots.size(), 4, "capacitor, estandarte e duas melhorias");
        helper.assertTrue(slots.get(0).filter().test(new ItemStack(SWBlocks.CAPACITOR_HV.get()))
                && !slots.get(0).filter().test(new ItemStack(Items.IRON_INGOT)), "a casa do capacitor");
        helper.assertTrue(slots.get(1).filter().test(new ItemStack(Items.BANNER.pick(net.minecraft.world.item.DyeColor.RED)))
                && !slots.get(1).filter().test(new ItemStack(SWBlocks.CAPACITOR_LV.get())), "a casa do estandarte");
        helper.assertTrue(slots.get(2).upgradeType().equals(PowerpackItem.TYPE) && slots.get(3).upgradeType().equals(PowerpackItem.TYPE),
                "as melhorias");
        helper.succeed();
    }

    /**
     * As melhorias: a antena e a bobina disputam o alto da mochila e não entram juntas; a indução e o ímã entram com
     * qualquer uma.
     */
    @GameTest
    public void theUpgradesOfTheBackpack(GameTestHelper helper) {
        ItemStack antenna = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.POWERPACK_ANTENNA).get());
        ItemStack tesla = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.POWERPACK_TESLA).get());
        ToolUpgrade antennaItem = (ToolUpgrade) antenna.getItem(), teslaItem = (ToolUpgrade) tesla.getItem();
        helper.assertTrue(antennaItem.upgradeTypes(antenna).equals(java.util.Set.of(PowerpackItem.TYPE)), "da mochila");
        ToolUpgrades withAntenna = antennaItem.applyUpgrades(ToolUpgrades.EMPTY, antenna);
        helper.assertTrue(withAntenna.has(ToolUpgrades.ANTENNA), "a antena");
        helper.assertTrue(!teslaItem.canApplyUpgrades(withAntenna, tesla), "a bobina não entra com a antena");
        ToolUpgrades withTesla = teslaItem.applyUpgrades(ToolUpgrades.EMPTY, tesla);
        helper.assertTrue(!antennaItem.canApplyUpgrades(withTesla, antenna), "nem a antena com a bobina");

        ItemStack pack = pack(helper, 0, ToolUpgradeItem.Kind.POWERPACK_INDUCTION, ToolUpgradeItem.Kind.POWERPACK_MAGNET);
        ToolUpgrades upgrades = UpgradeableTool.upgrades(pack);
        helper.assertTrue(upgrades.has(ToolUpgrades.INDUCTION) && upgrades.has(ToolUpgrades.MAGNET), "a indução e o ímã juntos");
        helper.assertValueEqual(upgrades.getInt(ToolUpgrades.MAGNET), -1, "o ímã é o efeito da luva, sem casa guardada");
        helper.succeed();
    }

    /**
     * Vestida no peito, a mochila carrega as duas mãos, 256 Flux por tique cada uma; o inventário fica de fora, e o
     * capacitor carregado na mão também (é bloco). Usar a mochila na mão veste, se o peito estiver livre.
     */
    @GameTest
    public void theBackpackChargesTheHands(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, pack(helper, 10_000));
        SWItems.POWERPACK.get().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(SWItems.POWERPACK.get()) && player.getMainHandItem().isEmpty(),
                "usar a mochila veste no peito");
        ItemStack second = new ItemStack(SWItems.POWERPACK.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        SWItems.POWERPACK.get().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem() == second, "com o peito ocupado, não troca");

        player.setItemInHand(InteractionHand.MAIN_HAND, tool(helper));
        player.setItemInHand(InteractionHand.OFF_HAND, tool(helper));
        player.getInventory().setItem(5, tool(helper));
        ItemStack capacitor = new ItemStack(SWBlocks.CAPACITOR_LV.get());
        player.getInventory().setItem(6, capacitor);
        player.doTick();
        helper.assertValueEqual(flux(player.getMainHandItem()), 256L, "a mão principal recebe 256 Flux");
        helper.assertValueEqual(flux(player.getOffhandItem()), 256L, "a secundária também");
        helper.assertValueEqual(flux(player.getInventory().getItem(5)), 0L, "sem a indução, o inventário fica de fora");
        helper.assertValueEqual(flux(player.getItemBySlot(EquipmentSlot.CHEST)), 10_000L - 512L, "a mochila paga as duas");
        helper.assertTrue(player.getInventory().getItem(6).get(CEComponents.STORED_ENERGY.get()) == null, "o capacitor no inventário fica");
        player.doTick();
        helper.assertValueEqual(flux(player.getMainHandItem()), 512L, "e de novo no tique seguinte");
        helper.succeed();
    }

    /** Com o carregador por indução, o inventário também carrega, uma vez a cada quatro tiques, fora a casa escolhida. */
    @GameTest
    public void theInductionChargesTheInventory(GameTestHelper helper) {
        ServerPlayer player = player(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.setItemSlot(EquipmentSlot.CHEST, pack(helper, 10_000, ToolUpgradeItem.Kind.POWERPACK_INDUCTION));
        player.getInventory().setSelectedSlot(0);
        player.getInventory().setItem(0, tool(helper));
        player.getInventory().setItem(5, tool(helper));
        player.getInventory().setItem(20, tool(helper));
        // o contador de tiques sobe no commonTick do nível, não no doTick: quatro tiques seguidos, um deles múltiplo de 4
        for (int i = 0; i < 4; i++) {
            player.tickCount++;
            player.doTick();
        }
        helper.assertValueEqual(flux(player.getInventory().getItem(5)), 256L, "uma passada da indução em quatro tiques");
        helper.assertValueEqual(flux(player.getInventory().getItem(20)), 256L, "em todo o inventário");
        helper.assertValueEqual(flux(player.getInventory().getItem(0)), 4L * 256L, "a casa escolhida só pela mão, todo tique");
        helper.succeed();
    }

    /**
     * Na bancada, a mochila prende num peitoral de verdade (não na élitra) e o peitoral sozinho a solta, devolvendo a
     * mochila na grade. Presa, ela trabalha a cada tique do jogador e a carga gasta volta ao peitoral.
     */
    @GameTest
    public void theBackpackAttachesToTheChestplate(GameTestHelper helper) {
        ItemStack pack = pack(helper, 10_000);
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        PowerpackAttachRecipe recipe = PowerpackAttachRecipe.INSTANCE;
        CraftingInput attach = CraftingInput.of(2, 1, List.of(pack, chestplate));
        helper.assertTrue(recipe.matches(attach, helper.getLevel()), "mochila com peitoral");
        helper.assertTrue(!recipe.matches(CraftingInput.of(2, 1, List.of(pack, new ItemStack(Items.ELYTRA))), helper.getLevel()),
                "a élitra não é armadura");
        helper.assertTrue(!recipe.matches(CraftingInput.of(1, 1, List.of(chestplate)), helper.getLevel()), "o peitoral sem mochila, sozinho, não");
        ItemStack armored = recipe.assemble(attach);
        helper.assertTrue(armored.is(Items.IRON_CHESTPLATE) && armored.has(SWComponents.CONTAINED_POWERPACK.get()), "o peitoral com a mochila");
        helper.assertTrue(!recipe.matches(CraftingInput.of(2, 1, List.of(pack, armored)), helper.getLevel()), "não prende duas");
        CraftingInput detach = CraftingInput.of(1, 1, List.of(armored));
        helper.assertTrue(recipe.matches(detach, helper.getLevel()), "o peitoral com mochila, sozinho, solta");
        helper.assertTrue(!recipe.assemble(detach).has(SWComponents.CONTAINED_POWERPACK.get()), "o peitoral sai solto");
        helper.assertTrue(recipe.getRemainingItems(detach).get(0).is(SWItems.POWERPACK.get()), "e a mochila fica na grade");

        ServerPlayer player = player(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.setItemSlot(EquipmentSlot.CHEST, armored);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool(helper));
        helper.assertTrue(PowerpackItem.worn(player).is(SWItems.POWERPACK.get()), "a mochila presa conta como vestida");
        player.doTick();
        helper.assertValueEqual(flux(player.getMainHandItem()), 256L, "presa, carrega a mão");
        ItemStack inside = player.getItemBySlot(EquipmentSlot.CHEST).get(SWComponents.CONTAINED_POWERPACK.get());
        helper.assertValueEqual(flux(inside), 10_000L - 256L, "e a carga gasta fica no peitoral");
        helper.succeed();
    }

    /**
     * O eletroímã portátil puxa os itens soltos em seis blocos, 8 Flux cada um por tique, e marca o item com o jogador;
     * item com espera para apanhar, ou marcado por outro ímã, fica.
     */
    @GameTest
    public void theMagnetPullsLooseItems(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, helper.absoluteVec(new Vec3(5.5, 1.0, 1.5)));
        player.setItemSlot(EquipmentSlot.CHEST, pack(helper, 1_000, ToolUpgradeItem.Kind.POWERPACK_MAGNET));
        Vec3 spot = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        ItemEntity loose = new ItemEntity(level, spot.x, spot.y, spot.z, new ItemStack(Items.COBBLESTONE));
        loose.setNoPickUpDelay();
        loose.setDeltaMovement(Vec3.ZERO);
        ItemEntity waiting = new ItemEntity(level, spot.x, spot.y, spot.z + 2.0, new ItemStack(Items.COBBLESTONE));
        waiting.setPickUpDelay(40);
        waiting.setDeltaMovement(Vec3.ZERO);
        ItemEntity claimed = new ItemEntity(level, spot.x, spot.y, spot.z + 4.0, new ItemStack(Items.COBBLESTONE));
        claimed.setNoPickUpDelay();
        claimed.setDeltaMovement(Vec3.ZERO);
        claimed.setAttached(ElectromagnetBlockEntity.MAGNET_SOURCE, "outro");
        for (ItemEntity item : List.of(loose, waiting, claimed)) level.addFreshEntity(item);
        player.doTick();
        helper.assertTrue(player.getStringUUID().equals(loose.getAttached(ElectromagnetBlockEntity.MAGNET_SOURCE)), "o item marcado com o jogador");
        Vec3 toPlayer = player.position().subtract(loose.position());
        helper.assertTrue(loose.getDeltaMovement().dot(toPlayer) > 0.0 && Math.abs(Math.abs(loose.getDeltaMovement().x) - 0.2) < 1.0E-3,
                "o item vem para o jogador, 0,2 do limite de um bloco: " + loose.getDeltaMovement());
        helper.assertTrue(waiting.getDeltaMovement().horizontalDistanceSqr() == 0.0 && !waiting.hasAttached(ElectromagnetBlockEntity.MAGNET_SOURCE),
                "com espera para apanhar, fica");
        helper.assertTrue(claimed.getDeltaMovement().horizontalDistanceSqr() == 0.0, "o de outro ímã fica");
        helper.assertValueEqual(flux(player.getItemBySlot(EquipmentSlot.CHEST)), 1_000L - 8L, "8 Flux pelo item puxado");
        helper.succeed();
    }

    /**
     * A bobina de Tesla em miniatura: quem bate de perto leva um choque de 2 a 5 e fica atordoado; a mochila gasta 1.024
     * Flux. Quem bate de longe, ou sem carga na mochila, nada.
     */
    @GameTest
    public void theTeslaCoilShocksAttackers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = player(helper, helper.absoluteVec(new Vec3(2.5, 1.0, 2.5)));
        player.setItemSlot(EquipmentSlot.CHEST, pack(helper, 5_000, ToolUpgradeItem.Kind.POWERPACK_TESLA));
        Zombie near = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(3, 1, 2));
        near.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) near.setItemSlot(slot, ItemStack.EMPTY);
        near.snapTo(player.getX() + 1.0, player.getY(), player.getZ(), 0.0F, 0.0F);
        player.hurtServer(level, level.damageSources().mobAttack(near), 3.0F);
        helper.assertTrue(near.getHealth() < near.getMaxHealth() - 1.5F && near.getHealth() > near.getMaxHealth() - 5.5F,
                "o choque de 2 a 5: " + near.getHealth());
        helper.assertTrue(near.hasEffect(SWEffects.stunned()), "atordoado");
        helper.assertValueEqual(flux(player.getItemBySlot(EquipmentSlot.CHEST)), 5_000L - 1_024L, "1.024 Flux por choque");

        Zombie far = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 2));
        far.setBaby(false);
        far.snapTo(player.getX() + 3.0, player.getY(), player.getZ(), 0.0F, 0.0F);
        player.setInvulnerableTime(0);
        player.hurtServer(level, level.damageSources().mobAttack(far), 3.0F);
        helper.assertValueEqual(far.getHealth(), far.getMaxHealth(), "de longe, sem choque");

        player.setItemSlot(EquipmentSlot.CHEST, pack(helper, 1_000, ToolUpgradeItem.Kind.POWERPACK_TESLA));
        float before = near.getHealth();
        near.removeAllEffects();
        player.setInvulnerableTime(0);
        near.setInvulnerableTime(0);
        player.hurtServer(level, level.damageSources().mobAttack(near), 3.0F);
        helper.assertValueEqual(near.getHealth(), before, "sem 1.024 Flux, sem choque");
        helper.assertValueEqual(flux(player.getItemBySlot(EquipmentSlot.CHEST)), 1_000L, "e a carga fica");
        helper.succeed();
    }

    /** Conector de baixa tensão em {@code rel}, preso no bloco de baixo. */
    private static ConnectionPoint connector(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return new ConnectionPoint(helper.absolutePos(rel), 0);
    }

    /**
     * A antena de carga: de pé debaixo de um fio desencapado de cobre (quatro blocos acima dos pés), ela se prende a ele
     * e tira da rede 32 Flux por tique, do capacitor na ponta; longe do fio, solta.
     */
    @GameTest(maxTicks = 100)
    public void theAntennaHangsOnBareWires(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // um capacitor carregado com a saída para cima numa ponta, uma coluna de pedra na outra, e o fio entre os conectores
        for (int y = 1; y <= 2; y++) helper.setBlock(new BlockPos(0, y, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(0, 3, 3), SWBlocks.CAPACITOR_LV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), SideConfig.OUTPUT));
        for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(7, y, 3), Blocks.STONE);
        ConnectionPoint a = connector(helper, new BlockPos(0, 4, 3));
        ConnectionPoint b = connector(helper, new BlockPos(7, 4, 3));
        ((CapacitorBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(0, 3, 3)))).setStoredEnergy(Voltages.energy(50_000));
        ServerPlayer installer = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 8);
        installer.setItemInHand(InteractionHand.MAIN_HAND, coil);
        for (ConnectionPoint point : List.of(a, b)) {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(point.pos()), Direction.UP, point.pos(), false);
            installer.gameMode.useItemOn(installer, level, coil, InteractionHand.MAIN_HAND, hit);
        }
        installer.discard();
        Connection wire = WireNetwork.get(level).at(a).stream().filter(c -> c.isEnd(b)).findFirst()
                .orElseThrow(() -> helper.assertionException("o fio deveria ligar os conectores"));
        helper.assertTrue(wire.type().shocking(), "o cobre desencapado");

        Vec3 middle = wire.point(0.5, wire.endA()).add(Vec3.atLowerCornerOf(wire.endA().pos()));
        BlockPos floor = helper.absolutePos(new BlockPos(3, 0, 3));
        for (int x = 2; x <= 5; x++) {
            helper.setBlock(new BlockPos(x, 0, 3), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 0, 7), Blocks.STONE);
        }
        ServerPlayer player = player(helper, new Vec3(middle.x, floor.getY() + 1.0, middle.z));
        helper.assertTrue(!WireNetwork.get(level).collisions().at(player.getOnPos().above(4)).isEmpty(),
                "o fio passa quatro blocos acima dos pés: " + middle + " e " + player.getOnPos());
        player.setItemSlot(EquipmentSlot.CHEST, pack(helper, 0, ToolUpgradeItem.Kind.POWERPACK_ANTENNA));
        // a rede se monta no tique seguinte
        helper.runAfterDelay(5, () -> {
            player.setOnGround(true);
            player.doTick();
            helper.assertTrue(wire.equals(PowerpackItem.attachedWire(player)), "a antena se prende ao fio");
            for (int i = 0; i < 3; i++) player.doTick();
            helper.assertValueEqual(flux(player.getItemBySlot(EquipmentSlot.CHEST)), 3L * 32L, "32 Flux por tique, presa");
            // longe do fio, a antena solta
            player.snapTo(player.getX(), player.getY(), player.getZ() + 4.0, 0.0F, 0.0F);
            player.setOnGround(true);
            player.doTick();
            player.doTick();
            helper.assertTrue(PowerpackItem.attachedWire(player) == null, "longe do fio, solta");
            helper.succeed();
        });
    }
}
