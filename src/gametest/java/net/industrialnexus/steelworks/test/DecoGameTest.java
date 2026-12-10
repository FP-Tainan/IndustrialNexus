package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.deco.LampBlock;
import net.industrialnexus.steelworks.block.deco.MetalLadderBlock;
import net.industrialnexus.steelworks.block.deco.WarningSignBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Fatia 4b do Steelworks: a decoração de metal. */
public class DecoGameTest {
    private static final BlockPos CENTER = new BlockPos(3, 2, 3);

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos rel, Direction face) {
        BlockPos abs = helper.absolutePos(rel);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** O andaime: cubo para a mira, colisão um pixel para dentro para quem está perto, luz passando. */
    @GameTest(maxTicks = 20)
    public void scaffoldingIsHollow(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.SCAFFOLDING.get("steel_scaffolding").get());
        BlockState state = helper.getBlockState(CENTER);
        BlockPos abs = helper.absolutePos(CENTER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atBottomCenterOf(abs.north()));
        double minX = state.getCollisionShape(helper.getLevel(), abs, CollisionContext.of(player)).min(Direction.Axis.X);
        helper.assertTrue(Math.abs(minX - 1.0 / 16) < 1e-6, "a colisão deveria começar um pixel para dentro: " + minX);
        helper.assertTrue(state.getShape(helper.getLevel(), abs).max(Direction.Axis.Y) == 1.0, "a forma da mira deveria ser o cubo");
        helper.assertTrue(state.propagatesSkylightDown(), "a luz do céu deveria passar pelo andaime");
        helper.succeed();
    }

    /** A escada coberta fica de pé no ar; a simples não. O martelo agachado abre a frente; sem agachar, gira. */
    @GameTest(maxTicks = 20)
    public void coveredLadderStandsAlone(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CENTER);
        helper.assertTrue(SWBlocks.METAL_LADDER_STEEL.get().defaultBlockState().canSurvive(helper.getLevel(), abs), "a coberta deveria parar no ar");
        helper.assertFalse(SWBlocks.METAL_LADDER.get().defaultBlockState().canSurvive(helper.getLevel(), abs), "a simples precisa de parede");
        helper.setBlock(CENTER, SWBlocks.METAL_LADDER_STEEL.get().defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), CENTER, Direction.UP);
        helper.assertTrue(helper.getBlockState(CENTER).getValue(MetalLadderBlock.OPEN), "o martelo agachado deveria abrir a frente");
        player.setShiftKeyDown(false);
        click(helper, player, new ItemStack(CEItems.HAMMER.get()), CENTER, Direction.UP);
        helper.assertTrue(helper.getBlockState(CENTER).getValue(LadderBlock.FACING) == Direction.EAST, "o martelo deveria girar a escada");
        helper.succeed();
    }

    /** A cerca de aço liga no portão de aço e na outra cerca de metal. */
    @GameTest(maxTicks = 20)
    public void fencesConnect(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.STEEL_FENCE.get());
        helper.setBlock(CENTER.east(), SWBlocks.ALUMINUM_FENCE.get());
        helper.setBlock(CENTER.north(), SWBlocks.STEEL_FENCE_GATE.get().defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
        BlockState fence = helper.getBlockState(CENTER);
        helper.assertTrue(fence.getValue(FenceBlock.EAST), "a cerca de aço deveria ligar na de alumínio");
        helper.assertTrue(fence.getValue(FenceBlock.NORTH), "a cerca deveria ligar no portão");
        helper.succeed();
    }

    /** A porta de aço abre com a mão; com sinal de redstone, tranca e não abre. */
    @GameTest(maxTicks = 20)
    public void steelDoorLocksWithRedstone(GameTestHelper helper) {
        BlockPos door = new BlockPos(3, 1, 3);
        helper.setBlock(door.below(), Blocks.STONE);
        BlockState lower = SWBlocks.STEEL_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH)
                .setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER);
        helper.setBlock(door, lower);
        helper.setBlock(door.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, ItemStack.EMPTY, door, Direction.SOUTH);
        helper.assertTrue(helper.getBlockState(door).getValue(DoorBlock.OPEN), "a mão deveria abrir a porta");
        click(helper, player, ItemStack.EMPTY, door, Direction.SOUTH);
        helper.assertFalse(helper.getBlockState(door).getValue(DoorBlock.OPEN), "a mão deveria fechar a porta");
        helper.setBlock(door.east(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(helper.getBlockState(door).getValue(DoorBlock.POWERED), "a porta deveria sentir o sinal");
        helper.assertFalse(helper.getBlockState(door).getValue(DoorBlock.OPEN), "o sinal não deveria abrir a porta");
        click(helper, player, ItemStack.EMPTY, door, Direction.SOUTH);
        helper.assertFalse(helper.getBlockState(door).getValue(DoorBlock.OPEN), "trancada, a mão não deveria abrir");
        helper.succeed();
    }

    /** A placa de aviso com tinta brilhante passa a brilhar com luz 9. */
    @GameTest(maxTicks = 20)
    public void warningSignGlows(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.WARNING_SIGNS.get("electric").get());
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 0, "a placa nova não deveria brilhar");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(Items.GLOW_INK_SAC), CENTER, Direction.SOUTH);
        BlockState state = helper.getBlockState(CENTER);
        helper.assertTrue(state.getValue(WarningSignBlock.GLOWING) && state.getLightEmission() == 9, "a tinta brilhante deveria dar luz 9");
        helper.succeed();
    }

    /** A luminária de gaiola acende com redstone; a chave de fenda troca a luz e, agachado, inverte. */
    @GameTest(maxTicks = 20)
    public void cagelampFollowsRedstone(GameTestHelper helper) {
        helper.setBlock(CENTER, SWBlocks.CAGELAMP.get().defaultBlockState().setValue(LampBlock.FACING, Direction.UP));
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 0, "sem sinal, apagada");
        helper.setBlock(CENTER.east(), Blocks.REDSTONE_BLOCK);
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 14, "com sinal, luz 14: " + helper.getBlockState(CENTER).getLightEmission());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, new ItemStack(SWItems.SCREWDRIVER.get()), CENTER, Direction.UP);
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 15, "a chave de fenda deveria passar a luz para 15");
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        click(helper, player, new ItemStack(SWItems.SCREWDRIVER.get()), CENTER, Direction.UP);
        helper.assertTrue(helper.getBlockState(CENTER).getValue(LampBlock.INVERTED), "agachado, deveria inverter");
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 0, "invertida e com sinal, apagada");
        helper.setBlock(CENTER.east(), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(CENTER).getLightEmission() == 15, "invertida e sem sinal, acesa");
        helper.succeed();
    }
}
