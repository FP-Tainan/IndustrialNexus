package net.industrialnexus.steelworks.test;

import java.util.List;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.item.ItemFluidStorage;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.block.entity.WorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BuzzsawItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.item.ToolUpgradeItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.network.ScrollwheelPayload;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8e do Steelworks: a serra circular ({@code BuzzsawItem}) e as lâminas. Os números das três lâminas; o tanque
 * só de biodiesel; a lâmina de serra derruba a árvore inteira (agachado não); a corta-rocha tira a pedra inteira; o
 * disco corta metal, se gasta dez vezes no resto, descasca tronco e corta arame farpado; a lâmina de serra entalha
 * abóbora; a aljava na prancheta põe as duas reservas, que a rodinha gira e que ficam na serra sem a aljava.
 */
public class BuzzsawGameTest {
    private static final long MB = MiningDrillItem.MB;

    private static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.getValue(Identifier.parse(id));
    }

    /** Uma serra com essa lâmina e o tanque cheio de biodiesel, com o encanto e o golpe da lâmina. */
    private static ItemStack saw(GameTestHelper helper, Item blade, boolean fuel) {
        ItemStack saw = new ItemStack(SWItems.BUZZSAW.get());
        if (blade != null) BuzzsawItem.setHead(saw, new ItemStack(blade));
        if (fuel) ItemFluidStorage.set(saw, FluidVariant.of(fluid("industrialnexus:biodiesel")), BuzzsawItem.CAPACITY * MB);
        BuzzsawItem.refreshBlade(saw, helper.getLevel().registryAccess());
        return saw;
    }

    private static double modifier(ItemStack stack, Holder<Attribute> attribute) {
        double total = 0;
        for (ItemAttributeModifiers.Entry entry : stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
            if (entry.attribute().equals(attribute)) total += entry.modifier().amount();
        }
        return total;
    }

    private static int silkTouch(GameTestHelper helper, ItemStack stack) {
        Holder<Enchantment> silk = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).getLevel(silk);
    }

    private static ServerPlayer holding(GameTestHelper helper, ItemStack stack) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /**
     * Os números do IE: lâmina de serra 10000 usos, velocidade 8; corta-rocha 5000 e 8; disco 4000 e 20; todas com dano
     * 9. Cada uma corta bem só o seu; a corta-rocha e o disco dão Toque Suave. Sem combustível não serve; o golpe gasta.
     */
    @GameTest
    public void theBladesAndTheSaw(GameTestHelper helper) {
        helper.assertValueEqual(new ItemStack(SWItems.SAWBLADE.get()).getMaxDamage(), 10000, "os usos da lâmina de serra");
        helper.assertValueEqual(new ItemStack(SWItems.ROCKCUTTER.get()).getMaxDamage(), 5000, "os usos da corta-rocha");
        helper.assertValueEqual(new ItemStack(SWItems.GRINDINGDISK.get()).getMaxDamage(), 4000, "os usos do disco");
        helper.assertFalse(new ItemStack(SWItems.SAWBLADE.get()).isEnchantable(), "a lâmina não se encanta");

        ItemStack sawblade = saw(helper, SWItems.SAWBLADE.get(), true);
        ItemStack rockcutter = saw(helper, SWItems.ROCKCUTTER.get(), true);
        ItemStack disk = saw(helper, SWItems.GRINDINGDISK.get(), true);
        BlockState log = Blocks.OAK_LOG.defaultBlockState(), stone = Blocks.STONE.defaultBlockState(), iron = Blocks.IRON_BLOCK.defaultBlockState();
        helper.assertValueEqual(sawblade.getDestroySpeed(log), 8.0F, "a lâmina de serra no tronco");
        helper.assertValueEqual(sawblade.getDestroySpeed(stone), 1.0F, "a lâmina de serra na pedra");
        helper.assertValueEqual(rockcutter.getDestroySpeed(stone), 8.0F, "a corta-rocha na pedra");
        helper.assertValueEqual(rockcutter.getDestroySpeed(log), 1.0F, "a corta-rocha no tronco");
        helper.assertTrue(rockcutter.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "a corta-rocha colhe obsidiana");
        helper.assertTrue(rockcutter.isCorrectToolForDrops(Blocks.CALCITE.defaultBlockState()), "e calcita (bloco do jogo na etiqueta)");
        helper.assertValueEqual(disk.getDestroySpeed(iron), 20.0F, "o disco no ferro");
        helper.assertValueEqual(disk.getDestroySpeed(Blocks.ANVIL.defaultBlockState()), 20.0F, "o disco na bigorna");
        helper.assertValueEqual(disk.getDestroySpeed(stone), 1.0F, "o disco na pedra");
        helper.assertFalse(disk.isCorrectToolForDrops(Blocks.COAL_BLOCK.defaultBlockState()), "carvão não é metal");
        helper.assertTrue(disk.isCorrectToolForDrops(iron), "o disco colhe o ferro");
        for (ItemStack each : List.of(sawblade, rockcutter, disk)) {
            helper.assertValueEqual(modifier(each, Attributes.ATTACK_DAMAGE), 9.0, "o dano da lâmina");
            helper.assertValueEqual(modifier(each, Attributes.ATTACK_SPEED), -2.5, "a velocidade de golpe");
        }
        helper.assertValueEqual(silkTouch(helper, sawblade), 0, "a lâmina de serra não tem Toque Suave");
        helper.assertValueEqual(silkTouch(helper, rockcutter), 1, "a corta-rocha tem Toque Suave");
        helper.assertValueEqual(silkTouch(helper, disk), 1, "o disco tem Toque Suave");

        for (ItemStack useless : List.of(saw(helper, null, true), saw(helper, SWItems.SAWBLADE.get(), false))) {
            helper.assertFalse(BuzzsawItem.canToolBeUsed(useless), "sem lâmina ou sem combustível não deveria servir");
            helper.assertValueEqual(useless.getDestroySpeed(log), 1.0F, "a velocidade sem poder usar");
            helper.assertValueEqual(modifier(useless, Attributes.ATTACK_DAMAGE), 0.0, "sem poder usar não tem dano");
        }

        ServerPlayer player = holding(helper, sawblade);
        Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(2, 1, 2));
        sawblade.hurtEnemy(pig, player);
        helper.assertValueEqual(BuzzsawItem.headDamage(sawblade), 1, "o desgaste do golpe");
        helper.assertValueEqual(ItemFluidStorage.amount(sawblade), (BuzzsawItem.CAPACITY - 1) * MB, "o combustível do golpe");
        helper.succeed();
    }

    /** O tanque leva 2000 CL e só de combustível de furadeira. */
    @GameTest
    public void onlyBiodieselGoesIn(GameTestHelper helper) {
        SimpleContainer box = new SimpleContainer(new ItemStack(SWItems.BUZZSAW.get()));
        ContainerItemContext context = ContainerItemContext.ofSingleSlot(ContainerStorage.of(box, null).getSlot(0));
        Storage<FluidVariant> tank = context.find(FluidStorage.ITEM);
        helper.assertTrue(tank != null, "a serra deveria ter tanque");
        try (Transaction tx = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(FluidVariant.of(fluid("minecraft:water")), 1000 * MB, tx), 0L, "a água não deveria entrar");
            helper.assertValueEqual(tank.insert(FluidVariant.of(fluid("industrialnexus:biodiesel")), 5000 * MB, tx), 2000 * MB,
                    "deveriam entrar 2000 CL de biodiesel");
            tx.commit();
        }
        helper.succeed();
    }

    /** Um carvalho pequeno: quatro troncos e folhas em cima e em volta do último. Devolve o tronco de baixo. */
    private static BlockPos tree(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(3, 1, 3));
        for (int y = 0; y < 4; y++) helper.getLevel().setBlock(base.above(y), Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_ALL);
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(LeavesBlock.PERSISTENT, false);
        BlockPos top = base.above(3);
        for (BlockPos pos : List.of(top.above(), top.north(), top.south(), top.east(), top.west())) {
            helper.getLevel().setBlock(pos, leaves, Block.UPDATE_ALL);
        }
        return base;
    }

    private static int items(GameTestHelper helper, BlockPos base, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(base).inflate(3, 6, 3)).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /**
     * Cortando o tronco de baixo com a lâmina de serra a árvore toda cai nos tiques seguintes: os quatro troncos dão
     * madeira, as folhas saem, e cada tronco gasta 1 da lâmina e 1 CL.
     */
    @GameTest(maxTicks = 40)
    public void theSawbladeFellsTheTree(GameTestHelper helper) {
        BlockPos base = tree(helper);
        ServerPlayer player = holding(helper, saw(helper, SWItems.SAWBLADE.get(), true));
        player.gameMode.destroyBlock(base);
        helper.succeedWhen(() -> {
            for (int y = 0; y < 5; y++) helper.assertTrue(helper.getLevel().getBlockState(base.above(y)).isAir(), "deveria ter caído " + y);
            helper.assertTrue(helper.getLevel().getBlockState(base.above(3).north()).isAir(), "as folhas também");
            helper.assertValueEqual(items(helper, base, Items.OAK_LOG), 4, "a madeira dos quatro troncos");
            ItemStack saw = player.getMainHandItem();
            helper.assertTrue(BuzzsawItem.headDamage(saw) >= 4, "cada tronco gasta 1 da lâmina: " + BuzzsawItem.headDamage(saw));
            helper.assertTrue(ItemFluidStorage.amount(saw) <= (BuzzsawItem.CAPACITY - 4) * MB, "e 1 CL");
        });
    }

    /** Agachado, ou com a corta-rocha, só sai o tronco cortado. */
    @GameTest(maxTicks = 40)
    public void sneakingOrRockcutterKeepsTheTree(GameTestHelper helper) {
        BlockPos base = tree(helper);
        ServerPlayer player = holding(helper, saw(helper, SWItems.SAWBLADE.get(), true));
        player.setShiftKeyDown(true);
        player.gameMode.destroyBlock(base);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(helper.getLevel().getBlockState(base.above()).is(Blocks.OAK_LOG), "agachado a árvore fica");
            ServerPlayer cutter = holding(helper, saw(helper, SWItems.ROCKCUTTER.get(), true));
            cutter.gameMode.destroyBlock(base.above());
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(helper.getLevel().getBlockState(base.above(2)).is(Blocks.OAK_LOG), "a corta-rocha não derruba árvore");
                helper.succeed();
            });
        });
    }

    /** A corta-rocha tira a pedra e o vidro inteiros (Toque Suave) e se gasta 1 por bloco. */
    @GameTest(maxTicks = 20)
    public void theRockcutterCutsWholeBlocks(GameTestHelper helper) {
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 2));
        BlockPos glass = helper.absolutePos(new BlockPos(5, 1, 5));
        helper.getLevel().setBlock(stone, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(glass, Blocks.GLASS.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = holding(helper, saw(helper, SWItems.ROCKCUTTER.get(), true));
        player.gameMode.destroyBlock(stone);
        player.gameMode.destroyBlock(glass);
        helper.assertValueEqual(items(helper, stone, Items.STONE), 1, "a pedra sai inteira");
        helper.assertValueEqual(items(helper, stone, Items.COBBLESTONE), 0, "e não como pedregulho");
        helper.assertValueEqual(items(helper, glass, Items.GLASS), 1, "o vidro sai inteiro");
        helper.assertValueEqual(BuzzsawItem.headDamage(player.getMainHandItem()), 2, "1 por bloco");
        helper.succeed();
    }

    /**
     * O disco de desbaste: no que não é metal se gasta 10; descasca o tronco como um machado (gastando 1); corta o arame
     * farpado, que a lâmina de serra não tira.
     */
    @GameTest(maxTicks = 20)
    public void theGrindingDisk(GameTestHelper helper) {
        BlockPos stone = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlock(stone, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = holding(helper, saw(helper, SWItems.GRINDINGDISK.get(), true));
        player.gameMode.destroyBlock(stone);
        helper.assertValueEqual(BuzzsawItem.headDamage(player.getMainHandItem()), 10, "a pedra gasta 10 do disco");

        BlockPos log = helper.absolutePos(new BlockPos(4, 1, 2));
        helper.getLevel().setBlock(log, Blocks.OAK_LOG.defaultBlockState(), Block.UPDATE_ALL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(log), Direction.UP, log, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getLevel().getBlockState(log).is(Blocks.STRIPPED_OAK_LOG), "o tronco deveria sair descascado");
        helper.assertValueEqual(BuzzsawItem.headDamage(player.getMainHandItem()), 11, "descascar gasta 1");

        BlockPos wire = helper.absolutePos(new BlockPos(6, 1, 2));
        helper.getLevel().setBlock(wire, SWBlocks.RAZOR_WIRE.get().defaultBlockState(), Block.UPDATE_ALL);
        BlockState wireState = helper.getLevel().getBlockState(wire);
        helper.assertTrue(wireState.getDestroyProgress(player, helper.getLevel(), wire) > 0.0F, "o disco corta o arame");
        // sem o disco o arame às vezes fere quem tenta (uma vez em quatro): o jogador sem conexão não aguenta o golpe
        ServerPlayer inLevel = helper.makeMockServerPlayerInLevel();
        inLevel.setItemInHand(InteractionHand.MAIN_HAND, saw(helper, SWItems.SAWBLADE.get(), true));
        helper.assertValueEqual(wireState.getDestroyProgress(inLevel, helper.getLevel(), wire), 0.0F, "a lâmina de serra não");
        helper.succeed();
    }

    /** A lâmina de serra entalha abóbora, como a tesoura, sem se gastar. */
    @GameTest(maxTicks = 20)
    public void theSawbladeCarvesPumpkins(GameTestHelper helper) {
        BlockPos pumpkin = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.getLevel().setBlock(pumpkin, Blocks.PUMPKIN.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = holding(helper, saw(helper, SWItems.SAWBLADE.get(), true));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pumpkin), Direction.NORTH, pumpkin, false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(helper.getLevel().getBlockState(pumpkin).is(Blocks.CARVED_PUMPKIN), "a abóbora deveria sair entalhada");
        helper.assertValueEqual(BuzzsawItem.headDamage(player.getMainHandItem()), 0, "entalhar não gasta a lâmina");
        helper.succeed();
    }

    private static WorkbenchBlockEntity workbench(GameTestHelper helper) {
        BlockPos master = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = SWBlocks.ENGINEERS_WORKBENCH.get().defaultBlockState().setValue(WorkbenchBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlock(master, state, Block.UPDATE_ALL);
        helper.getLevel().setBlock(WorkbenchBlock.otherHalf(master, state), state.setValue(WorkbenchBlock.DUMMY, true), Block.UPDATE_ALL);
        return (WorkbenchBlockEntity) helper.getLevel().getBlockEntity(master);
    }

    private static void assertSlot(GameTestHelper helper, WorkbenchMenu menu, int index, int x, int y) {
        var slot = menu.getSlot(WorkbenchMenu.FIRST_TOOL + index);
        helper.assertTrue(slot.isActive() && slot.x == x && slot.y == y, "a casa " + index + " em " + x + "," + y + ": " + slot.x + "," + slot.y);
    }

    /**
     * Na prancheta: a lâmina em (98, 22) e duas melhorias; a aljava leva a lâmina para (88, 22) e abre as reservas em
     * (108, 12) e (108, 32). A rodinha gira as três lâminas e o Toque Suave acompanha. Sem a aljava as reservas somem
     * da tela mas ficam na serra, e voltam com ela.
     */
    @GameTest(maxTicks = 20)
    public void theQuiverAndTheScrollwheel(GameTestHelper helper) {
        WorkbenchBlockEntity bench = workbench(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        WorkbenchMenu menu = new WorkbenchMenu(1, player.getInventory(), bench);
        menu.getSlot(0).set(saw(helper, null, true));
        assertSlot(helper, menu, 0, 98, 22);
        assertSlot(helper, menu, 1, 88, 52);
        assertSlot(helper, menu, 2, 108, 52);
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 3).isActive(), "sem aljava, sem reservas");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL).mayPlace(new ItemStack(SWItems.DRILLHEAD_STEEL.get())), "ponta não é lâmina");
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).mayPlace(new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.DRILL_DAMAGE).get())),
                "as brocas são só da furadeira");

        menu.getSlot(WorkbenchMenu.FIRST_TOOL).set(new ItemStack(SWItems.SAWBLADE.get()));
        ItemStack quiver = new ItemStack(SWItems.TOOL_UPGRADES.get(ToolUpgradeItem.Kind.BUZZSAW_SPAREBLADES).get());
        helper.assertTrue(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).mayPlace(quiver), "a aljava entra");
        menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).set(quiver);
        assertSlot(helper, menu, 0, 88, 22);
        assertSlot(helper, menu, 3, 108, 12);
        assertSlot(helper, menu, 4, 108, 32);
        helper.assertTrue(menu.getSlot(WorkbenchMenu.FIRST_TOOL).getItem().is(SWItems.SAWBLADE.get()), "a lâmina continua na casa dela");
        menu.getSlot(WorkbenchMenu.FIRST_TOOL + 3).set(new ItemStack(SWItems.ROCKCUTTER.get()));
        menu.getSlot(WorkbenchMenu.FIRST_TOOL + 4).set(new ItemStack(SWItems.GRINDINGDISK.get()));
        ItemStack onTable = bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL);
        helper.assertTrue(BuzzsawItem.sawblade(onTable, 1).is(SWItems.ROCKCUTTER.get()), "a primeira reserva");
        helper.assertTrue(BuzzsawItem.sawblade(onTable, 2).is(SWItems.GRINDINGDISK.get()), "a segunda reserva");

        // sem a aljava as reservas ficam guardadas; com ela de volta, reaparecem
        menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).set(ItemStack.EMPTY);
        assertSlot(helper, menu, 0, 98, 22);
        helper.assertFalse(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 3).isActive(), "sem aljava as reservas somem da tela");
        helper.assertTrue(ToolContents.get(bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL), 3).is(SWItems.ROCKCUTTER.get()),
                "mas ficam dentro da serra");
        menu.getSlot(WorkbenchMenu.FIRST_TOOL + 1).set(quiver.copy());
        helper.assertTrue(menu.getSlot(WorkbenchMenu.FIRST_TOOL + 3).getItem().is(SWItems.ROCKCUTTER.get()), "e voltam com a aljava");

        // a rodinha, pelo pacote: para a frente vem a segunda reserva
        ServerPlayer holder = holding(helper, bench.inventory().getItem(WorkbenchBlockEntity.SLOT_TOOL).copy());
        new ScrollwheelPayload(true).apply(holder);
        ItemStack held = holder.getMainHandItem();
        helper.assertTrue(BuzzsawItem.head(held).is(SWItems.GRINDINGDISK.get()), "para a frente vem o disco");
        helper.assertTrue(BuzzsawItem.sawblade(held, 1).is(SWItems.SAWBLADE.get()), "a lâmina vai para a primeira reserva");
        helper.assertTrue(BuzzsawItem.sawblade(held, 2).is(SWItems.ROCKCUTTER.get()), "a corta-rocha para a segunda");
        helper.assertValueEqual(silkTouch(helper, held), 1, "o disco traz o Toque Suave");
        new ScrollwheelPayload(false).apply(holder);
        helper.assertTrue(BuzzsawItem.head(held).is(SWItems.SAWBLADE.get()), "para trás volta a lâmina de serra");
        helper.assertValueEqual(silkTouch(helper, held), 0, "e o Toque Suave sai");
        helper.succeed();
    }
}
