package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.steelworks.block.PipeValveBlock;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Válvula de cano do Steelworks. Posições e direções absolutas: um barril em cima despeja num cano, a válvula no meio e
 * outro cano que leva a um barril embaixo do outro lado.
 */
public class PipeValveGameTest {
    private static final long BUCKET = FluidConstants.BUCKET;
    private static final BlockPos FROM = new BlockPos(1, 3, 1);

    /** Monta a linha com a válvula virada para {@code facing}; devolve a posição absoluta da válvula. */
    private static BlockPos line(GameTestHelper helper, Direction facing) {
        BlockPos from = helper.absolutePos(FROM);
        BlockPos pipe = from.below();
        BlockPos valve = pipe.east();
        set(helper, from, SWBlocks.WOODEN_BARREL.get().defaultBlockState());
        set(helper, valve.east().below(), SWBlocks.WOODEN_BARREL.get().defaultBlockState());
        set(helper, pipe, SWBlocks.FLUID_PIPE.get().defaultBlockState());
        set(helper, valve, SWBlocks.PIPE_VALVE.get().defaultBlockState().setValue(PipeValveBlock.FACING, facing));
        set(helper, valve.east(), SWBlocks.FLUID_PIPE.get().defaultBlockState());
        ((BarrelBlockEntity) helper.getLevel().getBlockEntity(from)).setFluid(FluidVariant.of(Fluids.WATER), 4 * BUCKET);
        return valve;
    }

    private static void set(GameTestHelper helper, BlockPos abs, BlockState state) {
        helper.getLevel().setBlock(abs, state, Block.UPDATE_ALL);
    }

    private static long received(GameTestHelper helper, BlockPos valve) {
        return ((BarrelBlockEntity) helper.getLevel().getBlockEntity(valve.east().below())).amount();
    }

    /** No sentido da seta, a água passa e chega ao barril do outro lado. */
    @GameTest(maxTicks = 120)
    public void flowsWithTheArrow(GameTestHelper helper) {
        BlockPos valve = line(helper, Direction.EAST);
        helper.succeedWhen(() -> helper.assertTrue(received(helper, valve) >= BUCKET, "a água deveria passar: " + received(helper, valve)));
    }

    /** Contra a seta, nada passa. */
    @GameTest(maxTicks = 60)
    public void refusesAgainstTheArrow(GameTestHelper helper) {
        BlockPos valve = line(helper, Direction.WEST);
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(received(helper, valve), 0L, "contra a seta não passa nada");
            helper.succeed();
        });
    }

    /** Com sinal de redstone a válvula fecha; tirado o sinal, a água passa. */
    @GameTest(maxTicks = 160)
    public void redstoneClosesIt(GameTestHelper helper) {
        BlockPos valve = line(helper, Direction.EAST);
        set(helper, valve.above(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        helper.startSequence()
                .thenExecuteAfter(50, () -> {
                    helper.assertValueEqual(received(helper, valve), 0L, "fechada pela redstone");
                    set(helper, valve.above(), Blocks.AIR.defaultBlockState());
                })
                .thenWaitUntil(() -> helper.assertTrue(received(helper, valve) >= BUCKET, "aberta, a água passa: " + received(helper, valve)))
                .thenSucceed();
    }

    /** Uma alavanca ao lado faz aparecer a peça de ligação daquele lado; nos lados do cano, não. */
    @GameTest
    public void showsTheConnectorOfALever(GameTestHelper helper) {
        BlockPos valve = helper.absolutePos(new BlockPos(2, 2, 2));
        set(helper, valve, SWBlocks.PIPE_VALVE.get().defaultBlockState().setValue(PipeValveBlock.FACING, Direction.EAST));
        set(helper, valve.north(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL)
                .setValue(LeverBlock.FACING, Direction.NORTH));
        set(helper, valve.east(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        BlockState state = helper.getLevel().getBlockState(valve);
        helper.assertTrue(state.getValue(BlockStateProperties.NORTH), "a alavanca ao norte mostra a ligação");
        helper.assertTrue(!state.getValue(BlockStateProperties.EAST), "na frente do cano não há ligação");
        helper.succeed();
    }

    /** Posta, a seta aponta para dentro da face clicada. */
    @GameTest
    public void arrowPointsIntoTheClickedFace(GameTestHelper helper) {
        BlockPos stone = helper.absolutePos(new BlockPos(2, 2, 2));
        set(helper, stone, Blocks.STONE.defaultBlockState());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack valve = new ItemStack(SWBlocks.PIPE_VALVE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, valve);
        player.gameMode.useItemOn(player, helper.getLevel(), valve, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone).relative(Direction.EAST, 0.5), Direction.EAST, stone, false));
        BlockState state = helper.getLevel().getBlockState(stone.east());
        helper.assertTrue(state.is(SWBlocks.PIPE_VALVE.get()) && state.getValue(PipeValveBlock.FACING) == Direction.WEST,
                "clicada a face leste, a válvula fica a leste com a seta para o oeste");
        helper.succeed();
    }
}
