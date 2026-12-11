package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.GardenClocheBlock;
import net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity;
import net.industrialnexus.steelworks.menu.GardenClocheMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

/**
 * Fatia 7u do Steelworks: a redoma de cultivo (o {@code cloche} do IE). Uma dose de fertilizante gasta 250 mB do tanque
 * e vale 6000 batidas; cada batida com receita, energia e dose cresce 1 vezes o modificador do fertilizante e gasta 8
 * Flux; ao passar do tempo da receita, a colheita vai às casas de saída e daí ao inventário em frente à portinhola do andar do meio. A frente é o lado oposto ao
 * {@code FACING}: o que fica virado para quem pôs a redoma.
 */
public class GardenClocheGameTest {
    private static final BlockPos LOCAL = new BlockPos(2, 1, 2);

    private static GardenClocheBlockEntity place(GameTestHelper helper, BlockPos local) {
        Direction facing = helper.getAbsoluteDirection(Direction.NORTH);
        BlockState state = SWBlocks.GARDEN_CLOCHE.get().defaultBlockState().setValue(GardenClocheBlock.FACING, facing);
        helper.setBlock(local, state);
        state.getBlock().setPlacedBy(helper.getLevel(), helper.absolutePos(local), state, null, ItemStack.EMPTY);
        GardenClocheBlockEntity cloche = helper.getBlockEntity(local, GardenClocheBlockEntity.class);
        cloche.energy().setStored(cloche.energy().capacity());
        return cloche;
    }

    private static void plant(GardenClocheBlockEntity cloche, Item soil, Item seed, Fluid fluid) {
        cloche.inventory().setItem(GardenClocheBlockEntity.SLOT_SOIL, new ItemStack(soil));
        cloche.inventory().setItem(GardenClocheBlockEntity.SLOT_SEED, new ItemStack(seed));
        cloche.setFluid(fluid, GardenClocheBlockEntity.TANK);
    }

    private static int count(Container container, Item item) {
        int total = 0;
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(item)) total += container.getItem(slot).getCount();
        }
        return total;
    }

    /** A redoma ocupa três blocos virados para o mesmo lado; quebrando o de cima somem os três e cai uma redoma só. */
    @GameTest(maxTicks = 1)
    public void clocheStandsThreeTallAndBreaksWhole(GameTestHelper helper) {
        place(helper, LOCAL);
        Direction facing = helper.getAbsoluteDirection(Direction.NORTH);
        for (int part = 0; part <= 2; part++) {
            BlockState state = helper.getBlockState(LOCAL.above(part));
            helper.assertTrue(state.is(SWBlocks.GARDEN_CLOCHE.get()), "falta a parte " + part);
            helper.assertValueEqual(state.getValue(GardenClocheBlock.PART), part, "número da parte");
            helper.assertValueEqual(state.getValue(GardenClocheBlock.FACING), facing, "frente da parte " + part);
        }
        helper.getLevel().destroyBlock(helper.absolutePos(LOCAL.above(2)), true);
        for (int part = 0; part <= 2; part++) {
            helper.assertTrue(!helper.getBlockState(LOCAL.above(part)).is(SWBlocks.GARDEN_CLOCHE.get()), "sobrou a parte " + part);
        }
        int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(LOCAL)).inflate(3),
                item -> item.getItem().is(SWBlocks.GARDEN_CLOCHE.get().asItem())).stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertValueEqual(dropped, 1, "redomas derrubadas");
        helper.succeed();
    }

    /**
     * A primeira batida dá a dose: 250 mB a menos no tanque, 6000 batidas de fertilizante e a farinha de osso gasta, que
     * multiplica o crescimento por 1,3. Daí em diante cada batida cresce 1,3 e gasta 8 Flux.
     */
    @GameTest(maxTicks = 20)
    public void firstDoseUsesFluidAndFertilizer(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        plant(cloche, Items.DIRT, Items.WHEAT_SEEDS, Fluids.WATER);
        cloche.inventory().setItem(GardenClocheBlockEntity.SLOT_FERTILIZER, new ItemStack(Items.BONE_MEAL, 2));
        long full = cloche.energy().stored();
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(cloche.tank().amount, GardenClocheBlockEntity.TANK - FluidConstants.BUCKET / 4, "água depois de uma dose");
            helper.assertValueEqual(cloche.inventory().getItem(GardenClocheBlockEntity.SLOT_FERTILIZER).getCount(), 1, "farinha de osso que sobra");
            helper.assertTrue(Math.abs(cloche.fertilizerMod() - 1.3F) < 1e-6, "modificador da farinha de osso: " + cloche.fertilizerMod());
            int ticks = GardenClocheBlockEntity.FERTILIZER_TICKS - cloche.fertilizerAmount();
            helper.assertTrue(ticks > 0 && ticks < 10, "batidas de crescimento: " + ticks);
            helper.assertTrue(Math.abs(cloche.growth() - 1.3F * ticks) < 1e-3, "crescimento " + cloche.growth() + " em " + ticks + " batidas");
            helper.assertValueEqual(full - cloche.energy().stored(), GardenClocheBlockEntity.CONSUMPTION * ticks, "energia gasta");
            helper.succeed();
        });
    }

    /** Sem item na casa do fertilizante, a dose só tem o fluido: o crescimento é 1 por batida. */
    @GameTest(maxTicks = 20)
    public void doseWithoutFertilizerGrowsAtOne(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        plant(cloche, Items.DIRT, Items.WHEAT_SEEDS, Fluids.WATER);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(cloche.fertilizerMod() == 1.0F, "modificador sem fertilizante: " + cloche.fertilizerMod());
            int ticks = GardenClocheBlockEntity.FERTILIZER_TICKS - cloche.fertilizerAmount();
            helper.assertTrue(Math.abs(cloche.growth() - ticks) < 1e-3, "crescimento " + cloche.growth() + " em " + ticks + " batidas");
            helper.succeed();
        });
    }

    /** Passando dos 640 do trigo, sai a colheita (dois trigos sempre; a semente, às vezes) e o crescimento volta a zero. */
    @GameTest(maxTicks = 30)
    public void wheatHarvestsIntoOutputs(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        plant(cloche, Items.DIRT, Items.WHEAT_SEEDS, Fluids.WATER);
        // depois da primeira dose: o crescimento sem dose volta a zero
        helper.runAfterDelay(3, () -> cloche.setGrowth(639.5F));
        helper.succeedWhen(() -> {
            helper.assertValueEqual(count(cloche.inventory(), Items.WHEAT), 2, "trigo colhido");
            helper.assertTrue(cloche.growth() < 3.0F, "o crescimento devia recomeçar: " + cloche.growth());
            helper.assertTrue(cloche.inventory().getItem(GardenClocheBlockEntity.SLOT_SEED).is(Items.WHEAT_SEEDS), "a semente fica");
        });
    }

    /** Os fungos do Nether pedem lava: com água a dose sai, mas nada cresce. */
    @GameTest(maxTicks = 20)
    public void netherFungusNeedsLava(GameTestHelper helper) {
        GardenClocheBlockEntity watered = place(helper, new BlockPos(1, 1, 2));
        GardenClocheBlockEntity lava = place(helper, new BlockPos(4, 1, 2));
        plant(watered, Items.CRIMSON_NYLIUM, Items.CRIMSON_FUNGUS, Fluids.WATER);
        plant(lava, Items.CRIMSON_NYLIUM, Items.CRIMSON_FUNGUS, Fluids.LAVA);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(watered.recipe() == null, "com água não há receita");
            helper.assertTrue(watered.growth() == 0.0F, "com água não cresce: " + watered.growth());
            helper.assertTrue(lava.recipe() != null, "com lava há receita");
            helper.assertTrue(lava.growth() > 0.0F, "com lava cresce");
            helper.succeed();
        });
    }

    /** Com sinal de redstone a redoma para: nem dose, nem crescimento. */
    @GameTest(maxTicks = 20)
    public void redstoneStopsTheCloche(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        plant(cloche, Items.DIRT, Items.WHEAT_SEEDS, Fluids.WATER);
        helper.setBlock(LOCAL.east(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(cloche.fertilizerAmount(), 0, "sem dose com sinal");
            helper.assertValueEqual(cloche.tank().amount, GardenClocheBlockEntity.TANK, "tanque intacto");
            helper.assertTrue(cloche.growth() == 0.0F, "sem crescimento com sinal");
            helper.succeed();
        });
    }

    /** A colheita sai de 16 em 16, a cada 8 batidas, para o baú em frente à portinhola do andar do meio. */
    @GameTest(maxTicks = 40)
    public void harvestGoesToTheChestInFront(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        Direction facing = helper.getAbsoluteDirection(Direction.NORTH);
        BlockPos chest = cloche.getBlockPos().above().relative(facing.getOpposite());
        helper.getLevel().setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
        cloche.inventory().setItem(GardenClocheBlockEntity.FIRST_OUTPUT, new ItemStack(Items.WHEAT, 20));
        // o primeiro lote é o que aparece primeiro no baú: em que batida cai depende da fase do relógio de 8
        int[] first = {0};
        helper.onEachTick(() -> {
            if (first[0] != 0) return;
            ChestBlockEntity box = (ChestBlockEntity) helper.getLevel().getBlockEntity(chest);
            first[0] = count(box, Items.WHEAT);
        });
        helper.succeedWhen(() -> {
            ChestBlockEntity box = (ChestBlockEntity) helper.getLevel().getBlockEntity(chest);
            helper.assertValueEqual(first[0], 16, "o primeiro lote é de 16");
            helper.assertValueEqual(count(box, Items.WHEAT), 20, "trigo no baú");
            helper.assertTrue(cloche.inventory().getItem(GardenClocheBlockEntity.FIRST_OUTPUT).isEmpty(), "a casa de saída devia esvaziar");
        });
    }

    /**
     * De fora: a energia entra pelos lados de través da parte de baixo e por cima da de cima; o fertilizante e o fluido,
     * pela frente, por trás, por cima e por baixo da de baixo; a colheita sai só pela portinhola da frente, no andar do
     * meio, e não entra nada.
     */
    @GameTest(maxTicks = 1)
    public void clocheSidesFollowTheOriginal(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        var level = helper.getLevel();
        BlockPos bottom = cloche.getBlockPos(), middle = bottom.above(), top = bottom.above(2);
        Direction facing = helper.getAbsoluteDirection(Direction.NORTH), across = facing.getClockWise();
        helper.assertTrue(CraftEnergyApi.NODE.find(level, bottom, across) != null, "energia pelo lado");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, bottom, across.getOpposite()) != null, "energia pelo outro lado");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, bottom, facing) == null, "sem energia por trás");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, top, Direction.UP) != null, "energia por cima");
        helper.assertTrue(CraftEnergyApi.NODE.find(level, middle, across) == null, "sem energia no meio");

        var fertilizer = ItemStorage.SIDED.find(level, bottom, facing);
        helper.assertTrue(fertilizer != null, "fertilizante por trás");
        helper.assertTrue(ItemStorage.SIDED.find(level, bottom, across) == null, "nada de itens pelo lado");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(fertilizer.insert(ItemVariant.of(Items.DIAMOND), 1, transaction), 0L, "diamante não é fertilizante");
            helper.assertValueEqual(fertilizer.insert(ItemVariant.of(Items.BONE_MEAL), 4, transaction), 4L, "farinha de osso entra");
            helper.assertValueEqual(fertilizer.insert(ItemVariant.of(SWItems.INDUSTRIAL_FERTILIZER.get()), 1, transaction), 0L,
                    "a casa já tem farinha de osso");
            transaction.commit();
        }
        helper.assertValueEqual(cloche.inventory().getItem(GardenClocheBlockEntity.SLOT_FERTILIZER).getCount(), 4, "farinha na casa");

        var tank = FluidStorage.SIDED.find(level, bottom, facing.getOpposite());
        helper.assertTrue(tank != null, "tanque pela frente");
        helper.assertTrue(FluidStorage.SIDED.find(level, bottom, across) == null, "sem tanque pelo lado");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction), FluidConstants.BUCKET, "água entra");
            transaction.abort();
        }
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(tank.insert(FluidVariant.of(net.industrialnexus.ic2.fluid.IC2Fluids.CREOSOTE.fluid()), FluidConstants.BUCKET,
                    transaction), 0L, "creosoto não serve a nenhuma receita");
        }

        cloche.inventory().setItem(GardenClocheBlockEntity.FIRST_OUTPUT, new ItemStack(Items.WHEAT, 3));
        var outputs = ItemStorage.SIDED.find(level, middle, facing.getOpposite());
        helper.assertTrue(outputs != null, "colheita pela portinhola do meio");
        helper.assertTrue(ItemStorage.SIDED.find(level, middle, facing) == null, "nada por trás do meio");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertValueEqual(outputs.insert(ItemVariant.of(Items.WHEAT), 1, transaction), 0L, "a saída não aceita nada");
            helper.assertValueEqual(outputs.extract(ItemVariant.of(Items.WHEAT), 3, transaction), 3L, "a colheita sai");
        }
        helper.succeed();
    }

    /**
     * Na tela, semente e solo são um de cada e só entram se formam par com o que está na outra casa em alguma receita;
     * com a outra casa vazia, qualquer semente ou solo de receita serve.
     */
    @GameTest(maxTicks = 1)
    public void plantSlotsOnlyTakeMatchingPairs(GameTestHelper helper) {
        GardenClocheBlockEntity cloche = place(helper, LOCAL);
        var player = helper.makeMockServerPlayerInLevel();
        GardenClocheMenu menu = new GardenClocheMenu(0, player.getInventory(), cloche);
        var soil = menu.getSlot(0);
        var seed = menu.getSlot(1);
        helper.assertTrue(seed.mayPlace(new ItemStack(Items.WHEAT_SEEDS)), "trigo com solo vazio");
        helper.assertTrue(!seed.mayPlace(new ItemStack(Items.DIAMOND)), "diamante não é semente");
        helper.assertValueEqual(seed.getMaxStackSize(), 1, "uma semente só");
        cloche.inventory().setItem(GardenClocheBlockEntity.SLOT_SEED, new ItemStack(Items.WHEAT_SEEDS));
        helper.assertTrue(soil.mayPlace(new ItemStack(Items.DIRT)), "terra para o trigo");
        helper.assertTrue(!soil.mayPlace(new ItemStack(Items.END_STONE)), "pedra do End não é solo de trigo");
        cloche.inventory().setItem(GardenClocheBlockEntity.SLOT_SEED, new ItemStack(Items.RED_MUSHROOM));
        helper.assertTrue(soil.mayPlace(new ItemStack(Items.MYCELIUM)), "micélio para o cogumelo");
        helper.assertTrue(soil.mayPlace(new ItemStack(Items.PODZOL)), "podzol para o cogumelo");
        helper.assertTrue(!soil.mayPlace(new ItemStack(Items.DIRT)), "terra não é solo de cogumelo");
        helper.assertTrue(menu.getSlot(2).mayPlace(new ItemStack(SWItems.INDUSTRIAL_FERTILIZER.get())), "fertilizante industrial");
        helper.assertTrue(!menu.getSlot(2).mayPlace(new ItemStack(Items.WHEAT_SEEDS)), "semente não é fertilizante");
        helper.succeed();
    }
}
