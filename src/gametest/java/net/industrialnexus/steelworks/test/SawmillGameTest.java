package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.SawmillBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Serraria: forma com as esteiras correndo para a direita e volta com elas assim ao desmontar; a tora que cai na
 * esteira de entrada sai tábuas à direita e serragem na frente; sem lâmina, só descascada; cada tora gasta 5 da
 * lâmina e o comparador mostra o que resta; com ela ligada a lâmina não sai, desligada pela redstone sai; quem encosta
 * na lâmina apanha.
 */
public class SawmillGameTest {
    private static final BlockPos ORIGIN = new BlockPos(1, 1, 1);

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    /** A planta do livro, camada a camada; as esteiras para a direita de quem olha a frente. */
    private static void build(GameTestHelper helper) {
        String[][] layers = {{"SLLLS", "SSSHS", "SMMMS"}, {".LLL.", "CHCCC", "RM..."}};
        for (int y = 0; y < layers.length; y++) {
            for (int z = 0; z < 3; z++) {
                for (int x = 0; x < 5; x++) {
                    Block block = switch (layers[y][z].charAt(x)) {
                        case 'S' -> SWBlocks.SCAFFOLDING.get("steel_scaffolding").get();
                        case 'L' -> SWBlocks.LIGHT_ENGINEERING.get();
                        case 'H' -> SWBlocks.HEAVY_ENGINEERING.get();
                        case 'M' -> SWBlocks.SHEETMETAL.get("sheetmetal_iron").get();
                        case 'R' -> SWBlocks.RS_ENGINEERING.get();
                        case 'C' -> SWBlocks.CONVEYOR_BASIC.get();
                        default -> null;
                    };
                    if (block == null) continue;
                    var state = block.defaultBlockState();
                    if (block == SWBlocks.CONVEYOR_BASIC.get()) state = state.setValue(ConveyorBlock.FACING, front(helper).getCounterClockWise());
                    helper.setBlock(at(new BlockPos(x, y, z)), state);
                }
            }
        }
    }

    private static SawmillBlockEntity form(GameTestHelper helper, boolean blade) {
        build(helper);
        if (!SWMultiblocks.SAWMILL.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(2, 0, 2))), front(helper))) {
            helper.fail("a planta do livro deveria formar a serraria com o martelo na chapa do meio da frente");
        }
        SawmillBlockEntity saw = helper.getBlockEntity(at(SawmillBlockEntity.MASTER), SawmillBlockEntity.class);
        saw.setStoredEnergy(SawmillBlockEntity.CAPACITY);
        if (blade) saw.setBlade(new ItemStack(SWItems.SAWBLADE.get()));
        return saw;
    }

    private static ChestBlockEntity chest(GameTestHelper helper, BlockPos local) {
        helper.setBlock(at(local), Blocks.CHEST);
        return helper.getBlockEntity(at(local), ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(item)) total += chest.getItem(slot).getCount();
        return total;
    }

    private static long insert(GameTestHelper helper, Item item) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(SawmillBlockEntity.INPUT)), Direction.UP);
        helper.assertTrue(storage != null, "a casa de entrada devia aceitar canos");
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), 4, transaction);
            transaction.commit();
            return inserted;
        }
    }

    @GameTest(maxTicks = 20)
    public void sawmillFormsAndComesBackApart(GameTestHelper helper) {
        form(helper, false);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.SAWMILL, helper.absolutePos(at(SawmillBlockEntity.MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(2, 0, 2))), false);
        for (int x : new int[]{0, 2, 3, 4}) {
            helper.assertBlockProperty(at(new BlockPos(x, 1, 1)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        }
        helper.assertBlockPresent(SWBlocks.HEAVY_ENGINEERING.get(), at(new BlockPos(1, 1, 1)));
        helper.succeed();
    }

    @GameTest(maxTicks = 200)
    public void logBecomesPlanksAndSawdust(GameTestHelper helper) {
        SawmillBlockEntity saw = form(helper, true);
        ChestBlockEntity planks = chest(helper, SawmillBlockEntity.PRIMARY_OUTPUT);
        ChestBlockEntity sawdust = chest(helper, SawmillBlockEntity.SIDE_OUTPUT);
        BlockPos input = at(SawmillBlockEntity.INPUT);
        helper.spawnItem(Items.OAK_LOG, new Vec3(input.getX() + 0.5, input.getY() + 0.2, input.getZ() + 0.5));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(6, count(planks, Items.OAK_PLANKS), "tábuas no baú da direita");
            helper.assertValueEqual(2, count(sawdust, SWItems.DUST_WOOD.get()), "serragem do descascador e da lâmina no baú da frente");
            helper.assertValueEqual(SawmillBlockEntity.BLADE_DAMAGE, saw.blade().getDamageValue(), "vida que a lâmina perdeu");
        });
    }

    @GameTest(maxTicks = 200)
    public void withoutABladeTheLogOnlyGetsStripped(GameTestHelper helper) {
        form(helper, false);
        ChestBlockEntity out = chest(helper, SawmillBlockEntity.PRIMARY_OUTPUT);
        ChestBlockEntity sawdust = chest(helper, SawmillBlockEntity.SIDE_OUTPUT);
        helper.assertValueEqual(1L, insert(helper, Items.OAK_LOG), "toras aceitas de uma vez pelo cano");
        helper.succeedWhen(() -> {
            helper.assertValueEqual(1, count(out, Items.STRIPPED_OAK_LOG), "tronco descascado no baú da direita");
            helper.assertValueEqual(1, count(sawdust, SWItems.DUST_WOOD.get()), "só a serragem do descascador");
            helper.assertValueEqual(0, count(out, Items.OAK_PLANKS), "tábuas sem lâmina");
        });
    }

    @GameTest(maxTicks = 20)
    public void comparatorShowsWhatIsLeftOfTheBlade(GameTestHelper helper) {
        SawmillBlockEntity saw = form(helper, false);
        helper.assertValueEqual(0, saw.comparator(SawmillBlockEntity.REDSTONE), "sinal sem lâmina");
        saw.setBlade(new ItemStack(SWItems.SAWBLADE.get()));
        helper.assertValueEqual(15, saw.comparator(SawmillBlockEntity.REDSTONE), "sinal da lâmina nova");
        ItemStack worn = new ItemStack(SWItems.SAWBLADE.get());
        worn.setDamageValue(worn.getMaxDamage() / 2);
        saw.setBlade(worn);
        helper.assertValueEqual(8, saw.comparator(SawmillBlockEntity.REDSTONE), "sinal da lâmina pela metade");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void theBladeOnlyComesOutWhenTurnedOff(GameTestHelper helper) {
        SawmillBlockEntity saw = form(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.assertValueEqual(InteractionResult.FAIL, saw.useItem(player, InteractionHand.MAIN_HAND, SawmillBlockEntity.MASTER),
                "clique agachado com a serraria ligada");
        helper.assertTrue(!saw.blade().isEmpty() && player.getMainHandItem().isEmpty(), "ligada, a lâmina devia ficar");
        helper.setBlock(at(SawmillBlockEntity.REDSTONE.above()), Blocks.REDSTONE_BLOCK);
        helper.assertFalse(saw.enabled(), "o sinal na engenharia de redstone devia desligar a serraria");
        saw.useItem(player, InteractionHand.MAIN_HAND, SawmillBlockEntity.MASTER);
        helper.assertTrue(saw.blade().isEmpty() && player.getMainHandItem().is(SWItems.SAWBLADE.get()), "desligada, a lâmina devia vir para a mão");
        helper.succeed();
    }

    @GameTest(maxTicks = 100)
    public void theBladeHurtsWhoTouchesIt(GameTestHelper helper) {
        form(helper, true);
        Pig pig = helper.spawn(EntityTypes.PIG, new Vec3(ORIGIN.getX() + 3.5, ORIGIN.getY() + 1.15, ORIGIN.getZ() + 1.5));
        pig.setNoAi(true);
        helper.succeedWhen(() -> helper.assertTrue(!pig.isAlive() || pig.getHealth() < pig.getMaxHealth(), "o porco na lâmina devia apanhar"));
    }
}
