package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.ItemBatcherBlock;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity.BatchMode;
import net.industrialnexus.steelworks.menu.ItemBatcherMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fatia 7ak do Steelworks: o loteador de itens. Posições e direções absolutas: o loteador de frente para o leste, um baú
 * na frente, e os itens entram por trás (oeste), como de uma esteira.
 */
public class ItemBatcherGameTest {
    private static final BlockPos BATCHER = new BlockPos(3, 2, 3);

    private static BlockPos batcher(GameTestHelper helper, boolean chest) {
        BlockPos abs = helper.absolutePos(BATCHER);
        helper.getLevel().setBlock(abs, SWBlocks.ITEM_BATCHER.get().defaultBlockState().setValue(ItemBatcherBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        if (chest) helper.getLevel().setBlock(abs.east(), Blocks.CHEST.defaultBlockState(), Block.UPDATE_ALL);
        return abs;
    }

    private static ItemBatcherBlockEntity entity(GameTestHelper helper, BlockPos abs) {
        return (ItemBatcherBlockEntity) helper.getLevel().getBlockEntity(abs);
    }

    private static Container chest(GameTestHelper helper, BlockPos abs) {
        return (Container) helper.getLevel().getBlockEntity(abs.east());
    }

    private static long insert(GameTestHelper helper, BlockPos abs, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), abs, Direction.WEST);
        helper.assertTrue(storage != null, "o loteador deveria aceitar itens por trás");
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            transaction.commit();
            return inserted;
        }
    }

    /** Por trás só entra o que tem filtro, na casa dele; pela frente, nada; e nada se tira. */
    @GameTest
    public void acceptsOnlyWhatIsFiltered(GameTestHelper helper) {
        BlockPos abs = batcher(helper, false);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.filters().setItem(2, new ItemStack(Items.IRON_INGOT, 4));
        helper.assertValueEqual(insert(helper, abs, new ItemStack(Items.IRON_INGOT, 10)), 10L, "ferro aceito");
        helper.assertValueEqual(batcher.buffers().getItem(2).getCount(), 10, "na casa de espera do filtro");
        helper.assertValueEqual(insert(helper, abs, new ItemStack(Items.STONE, 5)), 0L, "pedra recusada");
        helper.assertTrue(ItemStorage.SIDED.find(helper.getLevel(), abs, Direction.EAST) == null, "pela frente não se põe");
        Storage<ItemVariant> back = ItemStorage.SIDED.find(helper.getLevel(), abs, Direction.WEST);
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(back.extract(ItemVariant.of(Items.IRON_INGOT), 5, transaction), 0L, "nada se tira por trás");
        }
        helper.succeed();
    }

    /** No modo «tudo», nada sai até todos os filtros estarem cheios; então sai um lote de cada. */
    @GameTest(maxTicks = 100)
    public void allModeWaitsForEveryFilter(GameTestHelper helper) {
        BlockPos abs = batcher(helper, true);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.filters().setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        batcher.filters().setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
        insert(helper, abs, new ItemStack(Items.IRON_INGOT, 9));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(chest(helper, abs).countItem(Items.IRON_INGOT), 0, "sem o ouro, nada sai");
            insert(helper, abs, new ItemStack(Items.GOLD_INGOT, 2));
        });
        helper.runAfterDelay(60, () -> {
            Container chest = chest(helper, abs);
            helper.assertValueEqual(chest.countItem(Items.IRON_INGOT), 4, "um lote de ferro, e só um");
            helper.assertValueEqual(chest.countItem(Items.GOLD_INGOT), 2, "um lote de ouro");
            helper.assertValueEqual(batcher.buffers().getItem(0).getCount(), 5, "o resto do ferro espera");
            helper.succeed();
        });
    }

    /** No modo «um», cada filtro cheio manda o seu. */
    @GameTest(maxTicks = 100)
    public void singleModeSendsEachFilter(GameTestHelper helper) {
        BlockPos abs = batcher(helper, true);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.setBatchMode(BatchMode.SINGLE);
        batcher.filters().setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        batcher.filters().setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
        insert(helper, abs, new ItemStack(Items.IRON_INGOT, 4));
        helper.succeedWhen(() -> helper.assertValueEqual(chest(helper, abs).countItem(Items.IRON_INGOT), 4, "o ferro sai sem esperar o ouro"));
    }

    /** Com redstone, o loteador para. */
    @GameTest(maxTicks = 100)
    public void redstoneStopsIt(GameTestHelper helper) {
        BlockPos abs = batcher(helper, true);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.filters().setItem(0, new ItemStack(Items.IRON_INGOT, 1));
        helper.getLevel().setBlock(abs.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        insert(helper, abs, new ItemStack(Items.IRON_INGOT, 3));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(chest(helper, abs).countItem(Items.IRON_INGOT), 0, "parado pela redstone");
            helper.getLevel().setBlock(abs.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertValueEqual(chest(helper, abs).countItem(Items.IRON_INGOT), 3, "sem a redstone, sai um por vez");
            helper.succeed();
        });
    }

    /** Cada cor acende quando todas as casas dela estão cheias. */
    @GameTest
    public void colorsLightWhenFilled(GameTestHelper helper) {
        BlockPos abs = batcher(helper, false);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.filters().setItem(0, new ItemStack(Items.IRON_INGOT, 4));
        batcher.filters().setItem(1, new ItemStack(Items.GOLD_INGOT, 2));
        batcher.filters().setItem(2, new ItemStack(Items.COAL, 1));
        batcher.setColor(0, DyeColor.RED);
        batcher.setColor(1, DyeColor.RED);
        batcher.setColor(2, DyeColor.BLUE);
        helper.assertTrue(batcher.redstoneOutputs().isEmpty(), "vazio, nada aceso");
        insert(helper, abs, new ItemStack(Items.IRON_INGOT, 4));
        insert(helper, abs, new ItemStack(Items.COAL, 1));
        helper.assertValueEqual(batcher.redstoneOutputs(), List.of(DyeColor.BLUE), "o azul acende; o vermelho ainda espera o ouro");
        insert(helper, abs, new ItemStack(Items.GOLD_INGOT, 2));
        byte[] signals = new byte[16];
        batcher.bundle(Direction.UP).updateInput(signals, Direction.UP);
        helper.assertTrue(signals[DyeColor.RED.getId()] == 15 && signals[DyeColor.BLUE.getId()] == 15 && signals[DyeColor.WHITE.getId()] == 0,
                "vermelho e azul acesos, branco apagado");
        helper.succeed();
    }

    /** Na tela, o filtro copia a pilha da mão (o direito, uma unidade); o botão troca o modo e a cor. */
    @GameTest
    public void menuSetsFiltersAndButtons(GameTestHelper helper) {
        BlockPos abs = batcher(helper, false);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemBatcherMenu menu = new ItemBatcherMenu(1, player.getInventory(), batcher);
        menu.setCarried(new ItemStack(Items.IRON_INGOT, 10));
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertValueEqual(batcher.filters().getItem(0).getCount(), 10, "o esquerdo copia a pilha");
        menu.clicked(0, 1, ContainerInput.PICKUP, player);
        helper.assertValueEqual(batcher.filters().getItem(0).getCount(), 11, "o direito soma um");
        helper.assertValueEqual(menu.getCarried().getCount(), 10, "a mão não perde nada");
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(batcher.filters().getItem(0).isEmpty(), "a mão vazia limpa");
        menu.clickMenuButton(player, ItemBatcherMenu.BUTTON_MODE);
        helper.assertValueEqual(batcher.batchMode(), BatchMode.SINGLE, "modo trocado");
        menu.clickMenuButton(player, ItemBatcherMenu.BUTTON_COLOR + 3);
        helper.assertValueEqual(batcher.color(3), DyeColor.ORANGE, "a cor da casa 3 passa do branco ao laranja");
        helper.succeed();
    }

    /** O martelo vira o loteador em volta do eixo da face; agachado, no outro sentido. */
    @GameTest
    public void hammerTurnsIt(GameTestHelper helper) {
        BlockPos abs = batcher(helper, false);
        for (boolean sneaking : new boolean[]{false, true}) {
            helper.getLevel().setBlock(abs, SWBlocks.ITEM_BATCHER.get().defaultBlockState().setValue(ItemBatcherBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setShiftKeyDown(sneaking);
            ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
            player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs).relative(Direction.UP, 0.5), Direction.UP, abs, false));
            helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(ItemBatcherBlock.FACING), sneaking ? Direction.NORTH : Direction.SOUTH,
                    sneaking ? "agachado, pelo topo, do leste ao norte" : "pelo topo, do leste ao sul");
        }
        helper.succeed();
    }

    /** Salvo, guarda tudo; quebrado, solta o que esperava, mas não as cópias dos filtros. */
    @GameTest
    public void keepsAndDropsItsLoad(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = batcher(helper, false);
        ItemBatcherBlockEntity batcher = entity(helper, abs);
        batcher.filters().setItem(5, new ItemStack(Items.REDSTONE, 8));
        insert(helper, abs, new ItemStack(Items.REDSTONE, 6));
        batcher.setBatchMode(BatchMode.SINGLE);
        batcher.setColor(5, DyeColor.LIME);
        var tag = batcher.saveWithFullMetadata(level.registryAccess());
        ItemBatcherBlockEntity copy = (ItemBatcherBlockEntity) BlockEntity.loadStatic(abs, batcher.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(copy != null && copy.filters().getItem(5).getCount() == 8 && copy.buffers().getItem(5).getCount() == 6
                && copy.batchMode() == BatchMode.SINGLE && copy.color(5) == DyeColor.LIME, "a cópia salva deveria ter tudo");
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5));
        int redstone = drops.stream().filter(e -> e.getItem().is(Items.REDSTONE)).mapToInt(e -> e.getItem().getCount()).sum();
        helper.assertValueEqual(redstone, 6, "só o que esperava cai, não a cópia do filtro");
        helper.assertTrue(drops.stream().anyMatch(e -> e.getItem().is(SWBlocks.ITEM_BATCHER.get().asItem())), "o loteador cai");
        helper.succeed();
    }
}
