package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.MetalPressBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Prensa de metal: forma com as esteiras correndo para a direita (e pelo outro lado, com elas ao contrário); ao
 * desmontar, o pistão volta para baixo e as esteiras na mesma direção; com molde de placa, o lingote que cai na esteira
 * de entrada sai placa no baú da direita; sem molde, nada entra; os moldes de compactar seguem a bancada; o clique com
 * molde prende e, agachado com a mão vazia, tira.
 */
public class MetalPressGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    /** A planta do livro com as esteiras para {@code belts} (absoluto); a frente da estrutura sai do giro da arena. */
    private static void build(GameTestHelper helper, Direction belts) {
        for (int x = 0; x < 3; x++) helper.setBlock(at(new BlockPos(x, 0, 0)), x == 1 ? SWBlocks.RS_ENGINEERING.get() : SWBlocks.SCAFFOLDING.get("steel_scaffolding").get());
        for (int x : new int[]{0, 2}) {
            helper.setBlock(at(new BlockPos(x, 1, 0)), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(ConveyorBlock.FACING, belts));
        }
        helper.setBlock(at(new BlockPos(1, 1, 0)), Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.DOWN));
        helper.setBlock(at(new BlockPos(1, 2, 0)), SWBlocks.HEAVY_ENGINEERING.get());
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    private static MetalPressBlockEntity form(GameTestHelper helper, Item mold) {
        build(helper, front(helper).getCounterClockWise());
        if (!SWMultiblocks.METAL_PRESS.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 0))), front(helper))) {
            helper.fail("a planta do livro deveria formar a prensa com o martelo no pistão");
        }
        MetalPressBlockEntity press = helper.getBlockEntity(at(new BlockPos(1, 1, 0)), MetalPressBlockEntity.class);
        press.setStoredEnergy(MetalPressBlockEntity.CAPACITY);
        if (mold != null) press.setMold(new ItemStack(mold));
        return press;
    }

    private static ChestBlockEntity outputChest(GameTestHelper helper) {
        helper.setBlock(at(MetalPressBlockEntity.OUTPUT), Blocks.CHEST);
        return helper.getBlockEntity(at(MetalPressBlockEntity.OUTPUT), ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(item)) total += chest.getItem(slot).getCount();
        return total;
    }

    private static long insert(GameTestHelper helper, Item item, int amount) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(MetalPressBlockEntity.INPUT)), Direction.UP);
        helper.assertTrue(storage != null, "a casa de entrada devia aceitar canos");
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), amount, transaction);
            transaction.commit();
            return inserted;
        }
    }

    @GameTest(maxTicks = 20)
    public void pressFormsAndComesBackApart(GameTestHelper helper) {
        form(helper, null);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.METAL_PRESS, helper.absolutePos(at(new BlockPos(1, 1, 0))), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(1, 2, 0))), false);
        helper.assertBlockProperty(at(new BlockPos(1, 1, 0)), PistonBaseBlock.FACING, Direction.DOWN);
        helper.assertBlockProperty(at(new BlockPos(0, 1, 0)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        helper.assertBlockProperty(at(new BlockPos(2, 1, 0)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void beltsTellTheFront(GameTestHelper helper) {
        Direction front = front(helper);
        build(helper, front.getClockWise());
        BlockPos piston = helper.absolutePos(at(new BlockPos(1, 1, 0)));
        helper.assertFalse(SWMultiblocks.METAL_PRESS.tryForm(helper.getLevel(), piston, front),
                "com as esteiras ao contrário não devia formar por este lado");
        helper.assertTrue(SWMultiblocks.METAL_PRESS.tryForm(helper.getLevel(), piston, front.getOpposite()),
                "com as esteiras ao contrário devia formar pelo outro lado");
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void ingotOnTheBeltBecomesAPlate(GameTestHelper helper) {
        form(helper, SWItems.MOLDS.get("plate").get());
        ChestBlockEntity chest = outputChest(helper);
        BlockPos input = at(MetalPressBlockEntity.INPUT);
        helper.spawnItem(Items.IRON_INGOT, new Vec3(input.getX() + 0.5, input.getY() + 0.2, input.getZ() + 0.5));
        Item plate = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.industrialnexus.steelworks.Steelworks.id("plate_iron"));
        helper.succeedWhen(() -> helper.assertTrue(count(chest, plate) == 1, "o lingote devia sair placa de ferro no baú da direita"));
    }

    @GameTest(maxTicks = 40)
    public void nothingEntersWithoutAMold(GameTestHelper helper) {
        MetalPressBlockEntity press = form(helper, null);
        helper.assertValueEqual(0L, insert(helper, Items.IRON_INGOT, 1), "itens aceitos sem molde");
        helper.assertTrue(press.queue().isEmpty(), "sem molde a fila devia ficar vazia");
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void packingMoldFollowsTheCraftingTable(GameTestHelper helper) {
        form(helper, SWItems.MOLDS.get("packing_9").get());
        ChestBlockEntity chest = outputChest(helper);
        helper.assertValueEqual(9L, insert(helper, Items.IRON_NUGGET, 9), "pepitas aceitas pelo molde de 3×3");
        helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.IRON_INGOT) == 1, "nove pepitas deviam virar um lingote"));
    }

    @GameTest(maxTicks = 120)
    public void unpackingMoldUndoesABlock(GameTestHelper helper) {
        form(helper, SWItems.MOLDS.get("unpacking").get());
        ChestBlockEntity chest = outputChest(helper);
        helper.assertValueEqual(1L, insert(helper, Items.IRON_BLOCK, 1), "bloco aceito pelo molde de descompactar");
        helper.succeedWhen(() -> helper.assertTrue(count(chest, Items.IRON_INGOT) == 9, "o bloco de ferro devia virar nove lingotes"));
    }

    @GameTest(maxTicks = 20)
    public void clickSwapsTheMold(GameTestHelper helper) {
        MetalPressBlockEntity press = form(helper, null);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item plate = SWItems.MOLDS.get("plate").get(), gear = SWItems.MOLDS.get("gear").get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(plate));
        press.useItem(player, InteractionHand.MAIN_HAND, new BlockPos(1, 1, 0));
        helper.assertTrue(press.mold().is(plate) && player.getMainHandItem().isEmpty(), "o molde da mão devia ir para a prensa");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(gear));
        press.useItem(player, InteractionHand.MAIN_HAND, new BlockPos(1, 1, 0));
        helper.assertTrue(press.mold().is(gear) && player.getMainHandItem().is(plate), "o molde novo entra e o velho volta para a mão");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        press.useItem(player, InteractionHand.MAIN_HAND, new BlockPos(1, 1, 0));
        helper.assertTrue(press.mold().isEmpty() && player.getMainHandItem().is(gear), "agachado com a mão vazia, o molde sai");
        helper.succeed();
    }
}
