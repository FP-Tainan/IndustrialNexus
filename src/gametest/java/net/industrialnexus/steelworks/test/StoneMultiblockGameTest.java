package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.block.entity.AlloyKilnBlockEntity;
import net.industrialnexus.steelworks.block.entity.CokeOvenBlockEntity;
import net.industrialnexus.steelworks.block.entity.CrudeBlastFurnaceBlockEntity;
import net.industrialnexus.steelworks.multiblock.StoneMultiblock;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Coqueria e alto-forno bruto: martelo, lotes, creosoto, combustível e desmonte. */
public class StoneMultiblockGameTest {
    /** Centro da caixa, perto do canto da arena (casas grandes escrevem na arena do lado). */
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    private static void buildBox(GameTestHelper helper, Block brick) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.setBlock(CENTER.offset(dx, dy, dz), brick);
                }
            }
        }
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("industrialnexus", path));
    }

    /** Martelo na face norte do meio da frente, como um jogador faria. */
    private static void hammer(GameTestHelper helper, BlockPos clicked, Direction face) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(clicked).add(face.getStepX() * 0.5, 0, face.getStepZ() * 0.5),
                face, clicked, false);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND, hit);
    }

    static void expectFormed(GameTestHelper helper, StoneMultiblock structure, BlockPos master, Direction facing) {
        StoneMultiblockBlock block = structure.formed();
        for (int i = 0; i < structure.parts(); i++) {
            if (!structure.isPart(i)) continue;
            BlockPos pos = structure.toWorld(master, facing, structure.local(i));
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(block) || state.getValue(StoneMultiblockBlock.FACING) != facing || state.getValue(block.part()) != i) {
                helper.fail("a casa " + i + " deveria ser a parte " + i + " virada para " + facing + ", mas é " + state);
            }
        }
    }

    private static int count(GameTestHelper helper, Block block) {
        int found = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (helper.getBlockState(CENTER.offset(dx, dy, dz)).is(block)) found++;
                }
            }
        }
        return found;
    }

    /** Sem um tijolo o martelo não faz nada; com a caixa inteira, as 27 casas viram a coqueria. */
    @GameTest(maxTicks = 20)
    public void hammerFormsTheCokeOven(GameTestHelper helper) {
        buildBox(helper, SWBlocks.COKE_BRICK.get());
        BlockPos center = helper.absolutePos(CENTER);
        BlockPos clicked = center.relative(Direction.NORTH);
        helper.setBlock(CENTER.relative(Direction.UP).relative(Direction.EAST).relative(Direction.SOUTH), Blocks.STONE);
        hammer(helper, clicked, Direction.NORTH);
        if (count(helper, SWBlocks.COKE_BRICK.get()) != 26) helper.fail("sem um tijolo a coqueria não deveria se formar");

        helper.setBlock(CENTER.relative(Direction.UP).relative(Direction.EAST).relative(Direction.SOUTH), SWBlocks.COKE_BRICK.get());
        hammer(helper, clicked, Direction.UP);
        if (count(helper, SWBlocks.COKE_BRICK.get()) != 27) helper.fail("batendo em cima não deveria formar");

        hammer(helper, clicked, Direction.NORTH);
        expectFormed(helper, SWMultiblocks.COKE_OVEN, center, Direction.NORTH);
        helper.getBlockEntity(CENTER, CokeOvenBlockEntity.class);
        if (helper.getLevel().getBlockEntity(clicked) != null) helper.fail("só o mestre deveria ter block entity");
        helper.succeed();
    }

    /**
     * Dois carvões assam num lote só ({@code CokeOvenRecipe}: até 16, 6000 ticks): dois coques e 1000 mB de
     * creosoto, que depois enchem um balde.
     */
    @GameTest(maxTicks = 20)
    public void cokeOvenBakesABatch(GameTestHelper helper) {
        buildBox(helper, SWBlocks.COKE_BRICK.get());
        BlockPos center = helper.absolutePos(CENTER);
        ServerLevel level = helper.getLevel();
        if (!SWMultiblocks.COKE_OVEN.tryForm(level, center.relative(Direction.EAST), Direction.EAST)) {
            helper.fail("a caixa completa deveria formar a coqueria");
        }
        CokeOvenBlockEntity oven = helper.getBlockEntity(CENTER, CokeOvenBlockEntity.class);
        oven.inventory().setItem(CokeOvenBlockEntity.INPUT_SLOT, new ItemStack(Items.COAL, 2));
        oven.serverTick();
        if (!level.getBlockState(center.relative(Direction.EAST)).getValue(StoneMultiblockBlock.ACTIVE)) {
            helper.fail("com carvão dentro a frente deveria acender");
        }
        for (int tick = 0; tick < 6001; tick++) oven.serverTick();

        ItemStack output = oven.inventory().getItem(CokeOvenBlockEntity.OUTPUT_SLOT);
        if (!output.is(item("coke")) || output.getCount() != 2) helper.fail("deveria sair 2 coques, saiu " + output);
        if (!oven.inventory().getItem(CokeOvenBlockEntity.INPUT_SLOT).isEmpty()) helper.fail("o carvão deveria acabar");
        if (oven.creosoteMb() != 1000) helper.fail("deveria ter 1000 mB de creosoto, tem " + oven.creosoteMb());
        if (level.getBlockState(center.relative(Direction.EAST)).getValue(StoneMultiblockBlock.ACTIVE)) {
            helper.fail("sem nada para assar a frente deveria apagar");
        }

        oven.inventory().setItem(CokeOvenBlockEntity.EMPTY_CONTAINER_SLOT, new ItemStack(Items.BUCKET));
        oven.serverTick();
        ItemStack bucket = oven.inventory().getItem(CokeOvenBlockEntity.FULL_CONTAINER_SLOT);
        if (!bucket.is(IC2Fluids.CREOSOTE.bucket().get())) helper.fail("o balde deveria sair cheio de creosoto, saiu " + bucket);
        if (oven.creosoteMb() != 0) helper.fail("o balde deveria levar os 1000 mB");

        if (FluidStorage.SIDED.find(level, center.above(), Direction.UP) == null) {
            helper.fail("o tanque deveria aparecer para canos em qualquer casa");
        }
        helper.succeed();
    }

    /**
     * Um coque dá 1200 ticks de fogo, o bastante para um lingote de ferro virar aço com escória; o segundo lingote
     * espera mais combustível.
     */
    @GameTest(maxTicks = 20)
    public void crudeBlastFurnaceMakesSteel(GameTestHelper helper) {
        buildBox(helper, SWBlocks.BLAST_BRICK.get());
        BlockPos center = helper.absolutePos(CENTER);
        if (!SWMultiblocks.CRUDE_BLAST_FURNACE.tryForm(helper.getLevel(), center.relative(Direction.SOUTH), Direction.SOUTH)) {
            helper.fail("a caixa de tijolos refratários deveria formar o alto-forno");
        }
        expectFormed(helper, SWMultiblocks.CRUDE_BLAST_FURNACE, center, Direction.SOUTH);
        CrudeBlastFurnaceBlockEntity furnace = helper.getBlockEntity(CENTER, CrudeBlastFurnaceBlockEntity.class);
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 2));
        furnace.inventory().setItem(CrudeBlastFurnaceBlockEntity.FUEL_SLOT, new ItemStack(item("coke")));
        for (int tick = 0; tick < 1300; tick++) furnace.serverTick();

        ItemStack steel = furnace.inventory().getItem(CrudeBlastFurnaceBlockEntity.OUTPUT_SLOT);
        ItemStack slag = furnace.inventory().getItem(CrudeBlastFurnaceBlockEntity.SLAG_SLOT);
        if (!steel.is(item("ingot_steel")) || steel.getCount() != 1) helper.fail("deveria sair 1 lingote de aço, saiu " + steel);
        if (!slag.is(item("slag")) || slag.getCount() != 1) helper.fail("deveria sair 1 escória, saiu " + slag);
        if (furnace.inventory().getItem(CrudeBlastFurnaceBlockEntity.INPUT_SLOT).getCount() != 1) {
            helper.fail("o segundo lingote deveria esperar combustível");
        }
        if (!furnace.inventory().getItem(CrudeBlastFurnaceBlockEntity.FUEL_SLOT).isEmpty()) helper.fail("o coque deveria ter queimado");
        if (!furnace.canInsert(CrudeBlastFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.CHARCOAL))
                || furnace.canInsert(CrudeBlastFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL))) {
            helper.fail("o alto-forno queima carvão vegetal e coque, não carvão mineral");
        }
        helper.succeed();
    }

    /** Quebrar uma casa desmonta tudo: as outras voltam a ser tijolos e o que estava dentro cai no chão. */
    @GameTest(maxTicks = 20)
    public void breakingAPartTakesItApart(GameTestHelper helper) {
        buildBox(helper, SWBlocks.COKE_BRICK.get());
        BlockPos center = helper.absolutePos(CENTER);
        SWMultiblocks.COKE_OVEN.tryForm(helper.getLevel(), center.relative(Direction.WEST), Direction.WEST);
        CokeOvenBlockEntity oven = helper.getBlockEntity(CENTER, CokeOvenBlockEntity.class);
        oven.inventory().setItem(CokeOvenBlockEntity.INPUT_SLOT, new ItemStack(Items.COAL, 5));

        BlockPos corner = CENTER.offset(1, 1, 1);
        helper.getLevel().destroyBlock(helper.absolutePos(corner), true);
        if (count(helper, SWBlocks.COKE_BRICK.get()) != 26) {
            helper.fail("as outras 26 casas deveriam voltar a ser tijolos, são " + count(helper, SWBlocks.COKE_BRICK.get()));
        }
        if (count(helper, SWBlocks.COKE_OVEN.get()) != 0) helper.fail("não deveria sobrar parte da coqueria");
        helper.assertItemEntityPresent(Items.COAL, CENTER, 3.0);
        helper.assertItemEntityPresent(SWBlocks.COKE_BRICK.get().asItem(), corner, 2.0);
        helper.succeed();
    }

    /**
     * Forno de liga 2×2×2: o martelo pega em qualquer bloco da frente (o IE só aceitava o de cima, à direita), e níquel
     * com cobre, em qualquer ordem, dá duas constantãs ({@code AlloyRecipe}: 200 ticks) queimando carvão.
     */
    @GameTest(maxTicks = 20)
    public void alloyKilnMakesConstantan(GameTestHelper helper) {
        for (int x = 1; x <= 2; x++) {
            for (int y = 1; y <= 2; y++) {
                for (int z = 1; z <= 2; z++) helper.setBlock(new BlockPos(x, y, z), SWBlocks.KILN_BRICK.get());
            }
        }
        hammer(helper, helper.absolutePos(new BlockPos(1, 1, 1)), Direction.NORTH);
        AlloyKilnBlockEntity kiln = null;
        int parts = 0;
        for (int x = 1; x <= 2; x++) {
            for (int y = 1; y <= 2; y++) {
                for (int z = 1; z <= 2; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (helper.getBlockState(pos).is(SWBlocks.ALLOY_KILN.get())) parts++;
                    if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof AlloyKilnBlockEntity found) kiln = found;
                }
            }
        }
        if (parts != 8 || kiln == null) helper.fail("o martelo no canto de baixo da frente deveria formar o forno de liga (" + parts + " partes)");
        if (helper.getBlockState(new BlockPos(1, 1, 1)).getValue(StoneMultiblockBlock.FACING) != Direction.NORTH) {
            helper.fail("a frente deveria ficar para o lado batido");
        }

        kiln.inventory().setItem(AlloyKilnBlockEntity.INPUT_A, new ItemStack(item("ingot_nickel")));
        kiln.inventory().setItem(AlloyKilnBlockEntity.INPUT_B, new ItemStack(Items.COPPER_INGOT));
        kiln.inventory().setItem(AlloyKilnBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        for (int tick = 0; tick < 210; tick++) kiln.serverTick();

        ItemStack alloy = kiln.inventory().getItem(AlloyKilnBlockEntity.OUTPUT_SLOT);
        if (!alloy.is(item("ingot_constantan")) || alloy.getCount() != 2) helper.fail("deveriam sair 2 constantãs, saiu " + alloy);
        if (!kiln.inventory().getItem(AlloyKilnBlockEntity.INPUT_A).isEmpty() || !kiln.inventory().getItem(AlloyKilnBlockEntity.INPUT_B).isEmpty()) {
            helper.fail("o níquel e o cobre deveriam ter sido gastos");
        }
        if (!kiln.inventory().getItem(AlloyKilnBlockEntity.FUEL_SLOT).isEmpty()) helper.fail("o carvão deveria estar queimando");
        if (!kiln.canInsert(AlloyKilnBlockEntity.FUEL_SLOT, new ItemStack(Items.OAK_PLANKS))
                || kiln.canInsert(AlloyKilnBlockEntity.FUEL_SLOT, new ItemStack(Items.IRON_INGOT))) {
            helper.fail("o forno de liga queima qualquer combustível de fornalha");
        }
        helper.succeed();
    }
}
