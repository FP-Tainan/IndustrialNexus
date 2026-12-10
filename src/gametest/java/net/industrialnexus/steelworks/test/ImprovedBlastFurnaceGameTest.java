package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.fabric.CraftEnergyApi;
import net.industrialnexus.steelworks.block.PreheaterBlock;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.ImprovedBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.block.entity.PreheaterBlockEntity;
import net.industrialnexus.steelworks.block.entity.StoneFurnaceBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Alto-forno aprimorado e pré-aquecedor: funil na estrutura, desmonte, velocidade, saídas e as bocas de canos. */
public class ImprovedBlastFurnaceGameTest {
    /** Mestre no meio; com a frente para o sul as casas do molde somam direto à posição (0..4 em x e z). */
    private static final BlockPos MASTER = new BlockPos(2, 2, 2);
    private static final Direction FACING = Direction.SOUTH;
    private static final StoneMultiblock STRUCTURE = SWMultiblocks.IMPROVED_BLAST_FURNACE;

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** Casa relativa da arena para a casa {@code (x, y, z)} do molde. */
    private static BlockPos at(int x, int y, int z) {
        return MASTER.offset(x - 1, y - 1, z - 1);
    }

    private static void build(GameTestHelper helper, boolean hopper) {
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                for (int z = 0; z < 3; z++) helper.setBlock(at(x, y, z), SWBlocks.REINFORCED_BLAST_BRICK.get());
            }
        }
        if (hopper) helper.setBlock(at(1, 3, 1), Blocks.HOPPER);
    }

    private static ImprovedBlastFurnaceBlockEntity form(GameTestHelper helper) {
        build(helper, true);
        if (!STRUCTURE.tryForm(helper.getLevel(), helper.absolutePos(at(1, 1, 2)), FACING)) {
            helper.fail("os tijolos reforçados com o funil deveriam formar o alto-forno aprimorado");
        }
        return helper.getBlockEntity(MASTER, ImprovedBlastFurnaceBlockEntity.class);
    }

    /** Pré-aquecedor de três blocos com a base na casa {@code (x, 0, 1)} do molde, cheio de energia. */
    private static PreheaterBlockEntity heater(GameTestHelper helper, int x) {
        BlockState base = SWBlocks.BLAST_FURNACE_PREHEATER.get().defaultBlockState().setValue(PreheaterBlock.FACING, Direction.NORTH);
        for (int part = 0; part < 3; part++) helper.setBlock(at(x, part, 1), base.setValue(PreheaterBlock.PART, part));
        PreheaterBlockEntity heater = helper.getBlockEntity(at(x, 0, 1), PreheaterBlockEntity.class);
        heater.energy().setStored(heater.energy().capacity());
        return heater;
    }

    private static int count(GameTestHelper helper, net.minecraft.world.level.block.Block block) {
        int found = 0;
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 4; y++) {
                for (int z = 0; z < 3; z++) if (helper.getBlockState(at(x, y, z)).is(block)) found++;
            }
        }
        return found;
    }

    /** Sem o funil não forma; com ele, as 28 casas viram o alto-forno e o resto da camada de cima fica no ar. */
    @GameTest(maxTicks = 20)
    public void improvedFormsWithTheHopper(GameTestHelper helper) {
        build(helper, false);
        ServerLevel level = helper.getLevel();
        if (STRUCTURE.tryForm(level, helper.absolutePos(at(1, 1, 2)), FACING)) helper.fail("sem o funil não deveria formar");
        helper.setBlock(at(1, 3, 1), Blocks.HOPPER);
        helper.setBlock(at(0, 3, 0), Blocks.STONE);
        // qualquer casa da frente serve para o martelo
        if (!STRUCTURE.tryForm(level, helper.absolutePos(at(0, 0, 2)), FACING)) helper.fail("com o funil deveria formar");
        StoneMultiblockGameTest.expectFormed(helper, STRUCTURE, helper.absolutePos(MASTER), FACING);
        if (!helper.getBlockState(at(0, 3, 0)).is(Blocks.STONE)) helper.fail("o que está nas casas de ar não faz parte");
        BlockState top = helper.getBlockState(at(1, 3, 1));
        if (top.getValue(SWBlocks.IMPROVED_BLAST_FURNACE.get().part()) != 31) helper.fail("o funil deveria ser a casa 31, é " + top);
        helper.succeed();
    }

    /** Quebrar o funil formado devolve um funil; as outras casas voltam a ser tijolos reforçados. */
    @GameTest(maxTicks = 20)
    public void breakingTheHopperGivesItBack(GameTestHelper helper) {
        form(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(at(1, 3, 1)), true);
        if (count(helper, SWBlocks.REINFORCED_BLAST_BRICK.get()) != 27) {
            helper.fail("os 27 tijolos deveriam voltar, são " + count(helper, SWBlocks.REINFORCED_BLAST_BRICK.get()));
        }
        if (count(helper, SWBlocks.IMPROVED_BLAST_FURNACE.get()) != 0) helper.fail("não deveria sobrar parte do alto-forno");
        helper.assertItemEntityPresent(Items.HOPPER, at(1, 3, 1), 2.0);
        helper.succeed();
    }

    /** Quebrando um tijolo, o funil volta ao seu lugar como funil e o tijolo quebrado cai. */
    @GameTest(maxTicks = 20)
    public void breakingABrickRestoresTheHopper(GameTestHelper helper) {
        form(helper);
        helper.getLevel().destroyBlock(helper.absolutePos(at(0, 0, 0)), true);
        if (!helper.getBlockState(at(1, 3, 1)).is(Blocks.HOPPER)) helper.fail("o funil deveria voltar a ser funil");
        if (count(helper, SWBlocks.REINFORCED_BLAST_BRICK.get()) != 26) helper.fail("26 tijolos deveriam voltar");
        helper.assertItemEntityPresent(SWBlocks.REINFORCED_BLAST_BRICK.get().asItem(), at(0, 0, 0), 2.0);
        helper.succeed();
    }

    /**
     * Com um pré-aquecedor carregado de cada lado o forno anda três vezes mais rápido, gastando 32 Flux (3.200 CW) por
     * batida de cada um; sem energia, o da esquerda apaga e a tela mostra isso.
     */
    @GameTest(maxTicks = 20)
    public void preheatersSpeedItUp(GameTestHelper helper) {
        ImprovedBlastFurnaceBlockEntity furnace = form(helper);
        PreheaterBlockEntity left = heater(helper, -1);
        PreheaterBlockEntity right = heater(helper, 3);
        if (furnace.heater(0) != left || furnace.heater(1) != right) helper.fail("o forno deveria achar os dois pré-aquecedores");
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT));
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.FUEL_SLOT, new ItemStack(item("coke")));
        // a primeira batida só acende o coque; a segunda começa o aço devagar; daí em diante, 3 por batida
        for (int tick = 0; tick < 100; tick++) furnace.serverTick();

        int done = furnace.data().get(StoneFurnaceBlockEntity.DATA_PROCESS_MAX) - furnace.data().get(StoneFurnaceBlockEntity.DATA_PROCESS);
        if (done != 1 + 98 * 3) helper.fail("com dois aquecedores deveria andar 3 por batida: andou " + done + " em 100");
        if (!left.isActive() || !right.isActive()) helper.fail("os dois pré-aquecedores deveriam acender");
        long spent = left.energy().capacity() - left.energy().stored();
        if (spent != 98 * PreheaterBlockEntity.CONSUMPTION) helper.fail("cada um deveria gastar 3.200 CW por batida, gastou " + spent);
        if (furnace.data().get(ImprovedBlastFurnaceBlockEntity.DATA_LEFT_HEATER) != 1) helper.fail("a tela deveria mostrar o da esquerda aceso");

        left.energy().setStored(0);
        furnace.serverTick();
        if (left.isActive()) helper.fail("sem energia o da esquerda deveria apagar");
        if (furnace.data().get(ImprovedBlastFurnaceBlockEntity.DATA_LEFT_HEATER) != 0) helper.fail("a luz da esquerda deveria apagar");
        int before = furnace.data().get(StoneFurnaceBlockEntity.DATA_PROCESS);
        furnace.serverTick();
        if (before - furnace.data().get(StoneFurnaceBlockEntity.DATA_PROCESS) != 2) helper.fail("com um só deveria andar 2 por batida");

        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.INPUT_SLOT, ItemStack.EMPTY);
        furnace.serverTick();
        furnace.serverTick();
        if (right.isActive()) helper.fail("com o forno parado o aquecedor deveria apagar");
        helper.succeed();
    }

    /** A cada 8 batidas o aço vai para o baú de trás e a escória para o da frente. */
    @GameTest(maxTicks = 40)
    public void pushesSteelBackAndSlagForward(GameTestHelper helper) {
        ImprovedBlastFurnaceBlockEntity furnace = form(helper);
        helper.setBlock(at(1, 0, -1), Blocks.CHEST);
        helper.setBlock(at(1, 0, 3), Blocks.CHEST);
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.OUTPUT_SLOT, new ItemStack(item("ingot_steel"), 3));
        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.SLAG_SLOT, new ItemStack(item("slag"), 2));
        helper.succeedWhen(() -> {
            Container back = helper.getBlockEntity(at(1, 0, -1), ChestBlockEntity.class);
            Container front = helper.getBlockEntity(at(1, 0, 3), ChestBlockEntity.class);
            helper.assertTrue(back.countItem(item("ingot_steel")) == 3, "o aço deveria ir para o baú de trás");
            helper.assertTrue(front.countItem(item("slag")) == 2, "a escória deveria ir para o baú da frente");
            helper.assertTrue(furnace.inventory().getItem(ImprovedBlastFurnaceBlockEntity.OUTPUT_SLOT).isEmpty(), "o slot de aço deveria esvaziar");
        });
    }

    /** Canos só entram por cima do funil e só tiram aço por trás e escória pela frente; a energia entra por cima. */
    @GameTest(maxTicks = 20)
    public void pipesOnlyReachTheThreeMouths(GameTestHelper helper) {
        ImprovedBlastFurnaceBlockEntity furnace = form(helper);
        ServerLevel level = helper.getLevel();
        BlockPos hopper = helper.absolutePos(at(1, 3, 1));
        Storage<ItemVariant> input = ItemStorage.SIDED.find(level, hopper, Direction.UP);
        if (input == null) helper.fail("por cima do funil deveria entrar");
        try (Transaction transaction = Transaction.openOuter()) {
            if (input.insert(ItemVariant.of(Items.IRON_INGOT), 4, transaction) != 4) helper.fail("o ferro deveria entrar por cima");
            if (input.insert(ItemVariant.of(item("coke")), 2, transaction) != 2) helper.fail("o coque deveria entrar por cima");
            if (input.insert(ItemVariant.of(Items.DIRT), 1, transaction) != 0) helper.fail("terra não deveria entrar");
            transaction.commit();
        }
        if (furnace.inventory().getItem(ImprovedBlastFurnaceBlockEntity.INPUT_SLOT).getCount() != 4) helper.fail("o ferro deveria estar na entrada");
        if (ItemStorage.SIDED.find(level, hopper, Direction.NORTH) != null) helper.fail("pelo lado do funil não deveria ter boca");
        if (ItemStorage.SIDED.find(level, helper.absolutePos(at(0, 1, 2)), FACING) != null) helper.fail("uma parede qualquer não tem boca");

        furnace.inventory().setItem(ImprovedBlastFurnaceBlockEntity.OUTPUT_SLOT, new ItemStack(item("ingot_steel"), 2));
        Storage<ItemVariant> steel = ItemStorage.SIDED.find(level, helper.absolutePos(at(1, 0, 0)), FACING.getOpposite());
        if (steel == null) helper.fail("o aço deveria sair por trás");
        try (Transaction transaction = Transaction.openOuter()) {
            if (steel.extract(ItemVariant.of(item("ingot_steel")), 2, transaction) != 2) helper.fail("deveria tirar os 2 aços");
            if (steel.insert(ItemVariant.of(Items.IRON_INGOT), 1, transaction) != 0) helper.fail("pela saída não se põe nada");
        }
        if (ItemStorage.SIDED.find(level, helper.absolutePos(at(1, 0, 2)), FACING) == null) helper.fail("a escória deveria sair pela frente");

        BlockState base = SWBlocks.BLAST_FURNACE_PREHEATER.get().defaultBlockState();
        for (int part = 0; part < 3; part++) helper.setBlock(at(-1, part, 1), base.setValue(PreheaterBlock.PART, part));
        if (CraftEnergyApi.NODE.find(level, helper.absolutePos(at(-1, 2, 1)), Direction.UP) == null) helper.fail("a energia deveria entrar por cima");
        if (CraftEnergyApi.NODE.find(level, helper.absolutePos(at(-1, 2, 1)), Direction.NORTH) != null) helper.fail("só por cima");
        if (CraftEnergyApi.NODE.find(level, helper.absolutePos(at(-1, 0, 1)), Direction.UP) != null) helper.fail("só no bloco de cima");
        helper.succeed();
    }

    /** O pré-aquecedor é um bloco de três: quebrar o do meio leva os outros dois e dá um item só. */
    @GameTest(maxTicks = 20)
    public void preheaterBreaksAsOne(GameTestHelper helper) {
        heater(helper, 1);
        helper.getLevel().destroyBlock(helper.absolutePos(at(1, 1, 1)), true);
        for (int part = 0; part < 3; part++) {
            if (!helper.getBlockState(at(1, part, 1)).isAir()) helper.fail("a parte " + part + " deveria sumir");
        }
        helper.assertItemEntityCountIs(SWBlocks.BLAST_FURNACE_PREHEATER.get().asItem(), at(1, 1, 1), 3.0, 1);
        helper.succeed();
    }
}
