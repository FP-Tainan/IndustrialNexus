package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.entity.SheetmetalTankBlockEntity;
import net.industrialnexus.steelworks.block.entity.SiloBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/**
 * Tanque de chapa e silo: as plantas do livro formam com o martelo; o tanque enche pelos canos, só recebe por cima e
 * solta o fluido com sinal de redstone (a chave de fenda inverte); o comparador lê o nível por camada; o silo guarda
 * um item só, solta com sinal e, quebrado, derruba tudo.
 */
public class TankSiloGameTest {
    /** Casa da arena onde fica a casa (0, 0, 0) do molde; com a frente para o sul o molde soma direto. */
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);
    private static final Direction FACING = Direction.SOUTH;
    private static final long BUCKET = 1000 * SheetmetalTankBlockEntity.MB;

    private static BlockPos at(int x, int y, int z) {
        return ORIGIN.offset(x, y, z);
    }

    private static BlockPos at(BlockPos local) {
        return at(local.getX(), local.getY(), local.getZ());
    }

    private static void build(GameTestHelper helper, String key) {
        GuideStructures.Structure structure = GuideStructures.ALL.get(key);
        for (int y = 0; y < structure.sizeY(); y++) {
            for (int z = 0; z < structure.sizeZ(); z++) {
                for (int x = 0; x < structure.sizeX(); x++) {
                    String state = structure.at(x, y, z);
                    if (state == null) continue;
                    try {
                        helper.setBlock(at(x, y, z), BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState());
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado de bloco que não se lê na planta " + key + ": " + state);
                    }
                }
            }
        }
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> T form(GameTestHelper helper, String key,
                                                                                         StoneMultiblock structure, Class<T> type) {
        build(helper, key);
        if (!structure.tryForm(helper.getLevel(), helper.absolutePos(at(1, 1, 2)), FACING)) {
            helper.fail("a planta do livro deveria formar " + key + " com o martelo no meio da frente");
        }
        return helper.getBlockEntity(at(1, 0, 1), type);
    }

    private static long insertFluid(Storage<FluidVariant> storage, long amount) {
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(FluidVariant.of(Fluids.WATER), amount, transaction);
            transaction.commit();
            return inserted;
        }
    }

    private static int comparator(GameTestHelper helper, BlockPos local) {
        BlockPos pos = helper.absolutePos(at(local));
        return helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos, Direction.NORTH);
    }

    /** As 38 casas do tanque formam; quebrar uma perna devolve a cerca e o resto volta a chapa de ferro. */
    @GameTest(maxTicks = 20)
    public void tankBlueprintForms(GameTestHelper helper) {
        form(helper, "sheetmetal_tank", SWMultiblocks.SHEETMETAL_TANK, SheetmetalTankBlockEntity.class);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.SHEETMETAL_TANK, helper.absolutePos(at(1, 0, 1)), FACING);
        helper.getLevel().destroyBlock(helper.absolutePos(at(0, 0, 0)), true);
        helper.assertItemEntityPresent(SWBlocks.TREATED_FENCE.get().asItem(), at(0, 0, 0), 2.0);
        if (!helper.getBlockState(at(1, 4, 1)).is(SWBlocks.SHEETMETAL.get("sheetmetal_iron").get())) {
            helper.fail("a tampa deveria voltar a chapa de ferro");
        }
        if (!helper.getBlockState(at(2, 0, 2)).is(SWBlocks.TREATED_FENCE.get())) helper.fail("as outras pernas deveriam voltar a cerca");
        helper.succeed();
    }

    /**
     * Três baldes pelo bloco de baixo; o de cima só recebe. Sem sinal nada sai; com um bloco de redstone encostado, um
     * balde vai para o caldeirão da frente.
     */
    @GameTest(maxTicks = 60)
    public void tankDrainsOnlyWithRedstone(GameTestHelper helper) {
        SheetmetalTankBlockEntity tank = form(helper, "sheetmetal_tank", SWMultiblocks.SHEETMETAL_TANK, SheetmetalTankBlockEntity.class);
        Storage<FluidVariant> bottom = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(SheetmetalTankBlockEntity.IO)), Direction.DOWN);
        Storage<FluidVariant> top = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(SheetmetalTankBlockEntity.INPUT)), Direction.UP);
        if (bottom == null || top == null) helper.fail("o tanque deveria aceitar canos no meio de baixo e no meio de cima");
        if (FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(0, 2, 0)), Direction.NORTH) != null) {
            helper.fail("a parede não deveria aceitar canos");
        }
        if (insertFluid(bottom, 2 * BUCKET) != 2 * BUCKET || insertFluid(top, BUCKET) != BUCKET) helper.fail("os três baldes deveriam entrar");
        try (Transaction transaction = Transaction.openOuter()) {
            if (top.extract(FluidVariant.of(Fluids.WATER), BUCKET, transaction) != 0) helper.fail("por cima não deveria sair fluido");
        }
        helper.setBlock(at(1, 0, 2), Blocks.CAULDRON);
        helper.runAfterDelay(10, () -> {
            if (!helper.getBlockState(at(1, 0, 2)).is(Blocks.CAULDRON)) helper.fail("sem sinal o tanque não deveria soltar nada");
            helper.setBlock(at(1, 0, 0), Blocks.REDSTONE_BLOCK);
            helper.succeedWhen(() -> {
                var cauldron = helper.getBlockState(at(1, 0, 2));
                if (!cauldron.is(Blocks.WATER_CAULDRON) || cauldron.getValue(LayeredCauldronBlock.LEVEL) != 3) {
                    helper.fail("com sinal, o caldeirão da frente deveria encher: " + cauldron);
                }
                if (tank.amount() != 2 * BUCKET) helper.fail("deveriam sobrar dois baldes, há " + tank.amount() / SheetmetalTankBlockEntity.MB + " mB");
            });
        });
    }

    /** A chave de fenda inverte: aí o tanque solta sem sinal. */
    @GameTest(maxTicks = 40)
    public void screwdriverInvertsTheTank(GameTestHelper helper) {
        SheetmetalTankBlockEntity tank = form(helper, "sheetmetal_tank", SWMultiblocks.SHEETMETAL_TANK, SheetmetalTankBlockEntity.class);
        insertFluid(tank.tank(), BUCKET);
        if (!tank.isRedstonePart(SheetmetalTankBlockEntity.IO) || tank.isRedstonePart(SheetmetalTankBlockEntity.INPUT)) {
            helper.fail("a chave de fenda deveria valer só no bloco de baixo");
        }
        tank.toggleRedstone();
        helper.setBlock(at(1, 0, 2), Blocks.CAULDRON);
        helper.succeedWhen(() -> {
            if (!helper.getBlockState(at(1, 0, 2)).is(Blocks.WATER_CAULDRON)) helper.fail("invertido, o tanque deveria soltar sem sinal");
        });
    }

    /** Meio tanque: o bloco de baixo dá 7; as pernas e a primeira parede, 15 (camadas cheias); a terceira camada, 0. */
    @GameTest(maxTicks = 20)
    public void tankComparatorReadsLayers(GameTestHelper helper) {
        SheetmetalTankBlockEntity tank = form(helper, "sheetmetal_tank", SWMultiblocks.SHEETMETAL_TANK, SheetmetalTankBlockEntity.class);
        insertFluid(tank.tank(), SheetmetalTankBlockEntity.CAPACITY_MB / 2 * SheetmetalTankBlockEntity.MB);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(comparator(helper, SheetmetalTankBlockEntity.IO), 7, "o total no bloco de baixo");
            helper.assertValueEqual(comparator(helper, new BlockPos(0, 0, 0)), 15, "a perna (primeira camada)");
            helper.assertValueEqual(comparator(helper, new BlockPos(1, 1, 2)), 15, "a segunda camada");
            helper.assertValueEqual(comparator(helper, new BlockPos(1, 2, 2)), 0, "a terceira camada");
        });
    }

    /** Silo: um item só; sem sinal guarda, com sinal solta um item a cada 8 ticks no baú da frente; por cima também sai. */
    @GameTest(maxTicks = 80)
    public void siloStoresOneKindAndReleasesWithRedstone(GameTestHelper helper) {
        SiloBlockEntity silo = form(helper, "silo", SWMultiblocks.SILO, SiloBlockEntity.class);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.SILO, helper.absolutePos(at(1, 0, 1)), FACING);
        Storage<ItemVariant> bottom = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(SiloBlockEntity.IO)), Direction.DOWN);
        Storage<ItemVariant> top = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(SiloBlockEntity.TOP)), Direction.UP);
        if (bottom == null || top == null) helper.fail("o silo deveria aceitar canos no meio de baixo e no meio de cima");
        try (Transaction transaction = Transaction.openOuter()) {
            if (bottom.insert(ItemVariant.of(Items.COBBLESTONE), 100, transaction) != 100) helper.fail("cem pedregulhos deveriam entrar");
            if (top.insert(ItemVariant.of(Items.DIRT), 1, transaction) != 0) helper.fail("outro item não deveria entrar");
            if (top.extract(ItemVariant.of(Items.COBBLESTONE), 10, transaction) != 10) helper.fail("por cima deveriam sair dez");
            transaction.commit();
        }
        helper.setBlock(at(1, 0, 2), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        ChestBlockEntity chest = helper.getBlockEntity(at(1, 0, 2), ChestBlockEntity.class);
        helper.runAfterDelay(20, () -> {
            if (!chest.isEmpty()) helper.fail("sem sinal o silo não deveria soltar nada");
            helper.setBlock(at(1, 0, 0), Blocks.REDSTONE_BLOCK);
            helper.runAfterDelay(20, () -> {
                int moved = chest.countItem(Items.COBBLESTONE);
                if (moved < 2 || moved > 3) helper.fail("em 20 ticks deveriam sair 2 ou 3 pedregulhos, saíram " + moved);
                if (silo.count() != 90 - moved) helper.fail("o silo deveria ter " + (90 - moved) + ", tem " + silo.count());
                helper.assertValueEqual(comparator(helper, SiloBlockEntity.IO), 0, "o total de 88 em 41.472");
                helper.succeed();
            });
        });
    }

    /** Quebrar o silo derruba tudo o que ele tinha, em pilhas. */
    @GameTest(maxTicks = 20)
    public void siloDropsEverythingWhenBroken(GameTestHelper helper) {
        SiloBlockEntity silo = form(helper, "silo", SWMultiblocks.SILO, SiloBlockEntity.class);
        try (Transaction transaction = Transaction.openOuter()) {
            silo.storage().insert(ItemVariant.of(Items.COBBLESTONE), 130, transaction);
            transaction.commit();
        }
        helper.getLevel().destroyBlock(helper.absolutePos(at(0, 3, 0)), true);
        AABB box = new AABB(helper.absolutePos(at(1, 0, 1))).inflate(1.5);
        int dropped = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) {
            if (item.getItem().is(Items.COBBLESTONE)) dropped += item.getItem().getCount();
        }
        helper.assertValueEqual(dropped, 130, "pedregulhos no chão");
        helper.succeed();
    }
}
