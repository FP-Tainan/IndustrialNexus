package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.FluidPumpBlock;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.industrialnexus.steelworks.block.entity.BottlingMachineBlockEntity;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Envasadora: forma com a bomba de pressão e as esteiras para a direita; ao desmontar a bomba volta inteira, e quebrar
 * qualquer das duas casas dela dá uma bomba só; o balde vazio que entra pela esquerda sai cheio no baú da direita; o pó
 * de concreto sai concreto e gasta 125 CL de água por peça; sem fluido bastante o balde espera, até o martelo mandar
 * deixar passar meio cheio; a redstone para a esteira e a chave de fenda inverte; o tanque só aceita fluido pelas faces
 * de fora da chapa de trás, e a energia entra por cima da engenharia leve de trás.
 */
public class BottlingMachineGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);
    private static final BlockPos MASTER = new BlockPos(1, 1, 0);

    private static BlockPos at(BlockPos local) {
        return ORIGIN.offset(local);
    }

    private static Direction front(GameTestHelper helper) {
        return helper.getAbsoluteDirection(Direction.SOUTH);
    }

    /** A planta do livro: a frente sai do giro da arena e as esteiras correm para a direita dela. */
    private static void build(GameTestHelper helper) {
        Direction front = front(helper);
        BlockState scaffolding = SWBlocks.SCAFFOLDING.get("steel_scaffolding").get().defaultBlockState();
        for (int x = 0; x < 3; x++) {
            helper.setBlock(at(new BlockPos(x, 0, 1)), x == 1 ? SWBlocks.RS_ENGINEERING.get().defaultBlockState() : scaffolding);
            helper.setBlock(at(new BlockPos(x, 1, 1)), SWBlocks.CONVEYOR_BASIC.get().defaultBlockState().setValue(ConveyorBlock.FACING, front.getCounterClockWise()));
        }
        for (int y = 0; y < 2; y++) {
            helper.setBlock(at(new BlockPos(0, y, 0)), SWBlocks.SHEETMETAL.get("sheetmetal_iron").get());
            helper.setBlock(at(new BlockPos(2, y, 0)), SWBlocks.LIGHT_ENGINEERING.get());
        }
        helper.setBlock(at(new BlockPos(1, 0, 0)), scaffolding);
        BlockState pump = SWBlocks.PRESSURE_PUMP.get().defaultBlockState();
        helper.setBlock(at(MASTER), pump);
        helper.setBlock(at(new BlockPos(1, 2, 0)), pump.setValue(FluidPumpBlock.DUMMY, true));
    }

    private static BottlingMachineBlockEntity form(GameTestHelper helper) {
        build(helper);
        if (!SWMultiblocks.BOTTLING_MACHINE.tryForm(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 1, 1))), front(helper))) {
            helper.fail("a planta do livro deveria formar a envasadora com o martelo na esteira do meio");
        }
        BottlingMachineBlockEntity machine = helper.getBlockEntity(at(MASTER), BottlingMachineBlockEntity.class);
        machine.setStoredEnergy(BottlingMachineBlockEntity.CAPACITY);
        return machine;
    }

    private static ChestBlockEntity outputChest(GameTestHelper helper) {
        helper.setBlock(at(BottlingMachineBlockEntity.OUTPUT), Blocks.CHEST);
        return helper.getBlockEntity(at(BottlingMachineBlockEntity.OUTPUT), ChestBlockEntity.class);
    }

    private static int count(ChestBlockEntity chest, Item item) {
        int total = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) if (chest.getItem(slot).is(item)) total += chest.getItem(slot).getCount();
        return total;
    }

    /** Pela face esquerda da esteira de entrada, como um cano ou outra esteira. */
    private static long insert(GameTestHelper helper, Item item, int amount) {
        Direction left = front(helper).getClockWise();
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(BottlingMachineBlockEntity.INPUT)), left);
        helper.assertTrue(storage != null, "a esquerda da esteira de entrada devia aceitar itens");
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), amount, transaction);
            transaction.commit();
            return inserted;
        }
    }

    private static void dropOnTheBelt(GameTestHelper helper, Item item, int count) {
        BlockPos input = at(BottlingMachineBlockEntity.INPUT);
        helper.spawnItem(item, new Vec3(input.getX() + 0.5, input.getY() + 0.2, input.getZ() + 0.5)).getItem().setCount(count);
    }

    /** As bombas soltas em volta da máquina (caixa curta: a arena do lado também tem as suas). */
    private static int pumpsDropped(GameTestHelper helper) {
        AABB box = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(at(new BlockPos(-1, -1, -1)))),
                Vec3.atLowerCornerOf(helper.absolutePos(at(new BlockPos(4, 4, 3)))));
        Item pump = SWBlocks.PRESSURE_PUMP.get().asItem();
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, box, item -> item.getItem().is(pump))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }

    @GameTest(maxTicks = 20)
    public void formsWithThePumpAndGivesItBack(GameTestHelper helper) {
        form(helper);
        StoneMultiblockGameTest.expectFormed(helper, SWMultiblocks.BOTTLING_MACHINE, helper.absolutePos(at(MASTER)), front(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(0, 0, 0))), false);
        BlockState bottom = helper.getBlockState(at(MASTER)), top = helper.getBlockState(at(new BlockPos(1, 2, 0)));
        helper.assertTrue(bottom.is(SWBlocks.PRESSURE_PUMP.get()) && !bottom.getValue(FluidPumpBlock.DUMMY), "a bomba devia voltar no meio de trás");
        helper.assertTrue(top.is(SWBlocks.PRESSURE_PUMP.get()) && top.getValue(FluidPumpBlock.DUMMY), "a coluna devia voltar em cima da bomba");
        for (int x = 0; x < 3; x++) {
            helper.assertBlockProperty(at(new BlockPos(x, 1, 1)), ConveyorBlock.FACING, front(helper).getCounterClockWise());
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void breakingThePumpBottomGivesOnePump(GameTestHelper helper) {
        form(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(at(MASTER)), true);
        helper.assertBlockPresent(Blocks.AIR, at(new BlockPos(1, 2, 0)));
        helper.assertValueEqual(1, pumpsDropped(helper), "bombas soltas");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void breakingThePumpTopGivesOnePump(GameTestHelper helper) {
        form(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(at(new BlockPos(1, 2, 0))), true);
        helper.assertBlockPresent(Blocks.AIR, at(MASTER));
        helper.assertValueEqual(1, pumpsDropped(helper), "bombas soltas");
        helper.succeed();
    }

    @GameTest(maxTicks = 120)
    public void emptyBucketComesOutFull(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(FluidVariant.of(Fluids.WATER), 2 * FluidConstants.BUCKET);
        ChestBlockEntity chest = outputChest(helper);
        helper.assertValueEqual(1L, insert(helper, Items.BUCKET, 16), "baldes aceitos de uma vez");
        helper.succeedWhen(() -> {
            helper.assertValueEqual(1, count(chest, Items.WATER_BUCKET), "baldes de água no baú da direita");
            helper.assertValueEqual(FluidConstants.BUCKET, machine.amount(), "água que sobrou no tanque");
        });
    }

    /** Fatia 8w: poção de arremesso de força no tanque; os frascos de vidro saem poções de arremesso de força, 250 CL cada. */
    @GameTest(maxTicks = 160)
    public void potionFillsBottlesOfItsKind(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.STRENGTH), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.SPLASH), FluidConstants.BUCKET);
        ChestBlockEntity chest = outputChest(helper);
        dropOnTheBelt(helper, Items.GLASS_BOTTLE, 2);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(2, count(chest, Items.SPLASH_POTION), "poções de arremesso no baú da direita");
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                ItemStack stack = chest.getItem(slot);
                if (stack.is(Items.SPLASH_POTION)) {
                    var contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                    helper.assertTrue(contents != null && contents.is(net.minecraft.world.item.alchemy.Potions.STRENGTH), "a poção do frasco: " + contents);
                }
            }
            helper.assertValueEqual(FluidConstants.BUCKET / 2, machine.amount(), "poção depois de dois frascos de 250 CL");
        });
    }

    /** O cartucho de frasco vazio enche de poção comum (250 CL), e a água comum enche frasco de água. */
    @GameTest(maxTicks = 160)
    public void potionBulletAndWaterBottleFill(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(net.industrialnexus.steelworks.fluid.PotionFluid.variant(java.util.Optional.of(net.minecraft.world.item.alchemy.Potions.HEALING), net.industrialnexus.steelworks.fluid.PotionFluid.BottleType.REGULAR), FluidConstants.BUCKET);
        ChestBlockEntity chest = outputChest(helper);
        Item bullet = net.industrialnexus.steelworks.registry.SWItems.BULLET_POTION.get();
        var water = net.industrialnexus.steelworks.recipe.SWRecipes.bottling(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET,
                java.util.List.of(new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(water != null && water.fluidAmount() == 250 && water.outputs().getFirst().is(Items.POTION)
                && water.outputs().getFirst().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(net.minecraft.world.item.alchemy.Potions.WATER),
                "água com frasco de vidro: " + water);
        dropOnTheBelt(helper, bullet, 1);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(1, count(chest, bullet), "cartucho no baú da direita");
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                ItemStack stack = chest.getItem(slot);
                if (stack.is(bullet)) {
                    var contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
                    helper.assertTrue(contents != null && contents.is(net.minecraft.world.item.alchemy.Potions.HEALING), "a poção do cartucho: " + contents);
                }
            }
            helper.assertValueEqual(FluidConstants.BUCKET * 3 / 4, machine.amount(), "poção depois de um cartucho");
        });
    }

    @GameTest(maxTicks = 160)
    public void concretePowderSetsOnTheBelt(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET);
        ChestBlockEntity chest = outputChest(helper);
        dropOnTheBelt(helper, Items.CONCRETE_POWDER.white(), 2);
        helper.succeedWhen(() -> {
            helper.assertValueEqual(2, count(chest, Items.CONCRETE.white()), "concretos no baú da direita");
            helper.assertValueEqual(FluidConstants.BUCKET * 3 / 4, machine.amount(), "água depois de duas peças de 125 CL");
        });
    }

    @GameTest(maxTicks = 140)
    public void bucketWaitsUntilTheHammerLetsItGo(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET / 2);
        ChestBlockEntity chest = outputChest(helper);
        helper.assertValueEqual(1L, insert(helper, Items.BUCKET, 1), "balde aceito");
        helper.runAfterDelay(70, () -> {
            helper.assertValueEqual(0, count(chest, Items.BUCKET), "o balde devia esperar debaixo do bico");
            helper.assertTrue(machine.queue().size() == 1 && machine.queue().getFirst().tick() < 30, "o balde devia estar parado no ponto de troca");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CEItems.HAMMER.get()));
            machine.useItem(player, InteractionHand.MAIN_HAND, new BlockPos(0, 0, 0));
            helper.assertTrue(machine.allowPartialFill(), "o martelo devia mandar deixar passar meio cheio");
        });
        helper.succeedWhen(() -> {
            helper.assertValueEqual(1, count(chest, Items.BUCKET), "o balde vazio devia passar depois do martelo");
            helper.assertValueEqual(FluidConstants.BUCKET / 2, machine.amount(), "a água devia ficar no tanque");
        });
    }

    @GameTest(maxTicks = 160)
    public void redstoneStopsTheBeltAndTheScrewdriverInverts(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        machine.setFluid(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET);
        ChestBlockEntity chest = outputChest(helper);
        helper.setBlock(at(new BlockPos(1, 0, 2)), Blocks.REDSTONE_BLOCK);
        helper.assertValueEqual(1L, insert(helper, Items.SPONGE, 1), "esponja aceita");
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(machine.queue().size() == 1 && machine.queue().getFirst().tick() == 0, "com sinal a esteira devia ficar parada");
            machine.toggleRedstone();
        });
        helper.succeedWhen(() -> helper.assertValueEqual(1, count(chest, Items.WET_SPONGE), "esponjas molhadas depois da chave de fenda"));
    }

    /** Uma receita com fluido ou item que não existe some calada na carga; aqui ela grita. */
    @GameTest(maxTicks = 5)
    public void everyBottlingRecipeLoads(GameTestHelper helper) {
        var bottling = net.industrialnexus.steelworks.recipe.SWRecipes.BOTTLING;
        helper.assertValueEqual(bottling.loaded().size(), 28, "receitas de envasadora no disco");
        helper.assertValueEqual(bottling.loaded().size(), bottling.all().size(), "receitas de envasadora que carregaram");
        helper.succeed();
    }

    @GameTest(maxTicks = 20)
    public void tankAndPowerOnlyFromTheBack(GameTestHelper helper) {
        BottlingMachineBlockEntity machine = form(helper);
        Direction front = front(helper);
        BlockPos fluidPart = helper.absolutePos(at(BottlingMachineBlockEntity.FLUID_INPUT));
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), fluidPart, front) == null, "a face da frente não devia ter tanque");
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), fluidPart, Direction.UP) == null, "a face de cima não devia ter tanque");
        helper.assertTrue(FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(at(new BlockPos(1, 0, 0))), front.getOpposite()) == null,
                "o andaime do meio não devia ter tanque");
        for (Direction side : new Direction[]{front.getOpposite(), front.getClockWise()}) {
            var storage = FluidStorage.SIDED.find(helper.getLevel(), fluidPart, side);
            helper.assertTrue(storage != null, "a chapa de trás devia aceitar fluido pela face " + side);
            try (Transaction transaction = Transaction.openOuter()) {
                helper.assertValueEqual(FluidConstants.BUCKET, storage.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction), "água aceita");
                helper.assertValueEqual(0L, storage.extract(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction), "água tirada");
                transaction.commit();
            }
        }
        helper.assertValueEqual(2 * FluidConstants.BUCKET, machine.amount(), "água no tanque");
        BlockPos energyPart = helper.absolutePos(at(BottlingMachineBlockEntity.ENERGY));
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), energyPart, Direction.UP) != null, "a energia devia entrar por cima");
        helper.assertTrue(CraftEnergyApi.NODE.find(helper.getLevel(), energyPart, front.getOpposite()) == null, "a energia não devia entrar por trás");
        helper.succeed();
    }
}
