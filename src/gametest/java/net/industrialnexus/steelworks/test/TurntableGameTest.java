package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.TurntableBlock;
import net.industrialnexus.steelworks.block.entity.TurntableBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ah do Steelworks: a mesa giratória. Tudo em posições absolutas, para não depender do giro da arena: a mesa
 * deitada de frente para cima ({@code UP}), o bloco girado em cima dela, e o sinal chegando por um lado.
 */
public class TurntableGameTest {
    private static final BlockPos TABLE = new BlockPos(3, 1, 3);

    /** A mesa de frente para cima e, em cima, {@code front}; devolve a posição absoluta da mesa. */
    private static BlockPos table(GameTestHelper helper, BlockState front) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(TABLE);
        level.setBlock(abs, SWBlocks.TURNTABLE.get().defaultBlockState().setValue(TurntableBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        level.setBlock(abs.above(), front, Block.UPDATE_ALL);
        return abs;
    }

    private static void power(GameTestHelper helper, BlockPos abs, Direction side, boolean on) {
        helper.getLevel().setBlock(abs.relative(side), (on ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState(), Block.UPDATE_ALL);
    }

    private static void hammer(GameTestHelper helper, BlockPos abs, Direction face, boolean sneaking) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(sneaking);
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).relative(face, 0.5), face, abs, false));
    }

    private static BlockState stairs(Direction facing) {
        return Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    /** O sinal que chega por um lado gira o bloco da frente 90°; só a subida conta, e de novo a cada subida. */
    @GameTest
    public void redstoneTurnsTheBlockInFront(GameTestHelper helper) {
        BlockPos abs = table(helper, stairs(Direction.NORTH));
        power(helper, abs, Direction.EAST, true);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.EAST, "degrau depois do sinal");
        helper.getLevel().setBlock(abs.relative(Direction.SOUTH), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.EAST, "sinal parado não gira de novo");
        power(helper, abs, Direction.EAST, false);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.EAST, "a descida não gira");
        power(helper, abs, Direction.EAST, true);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.SOUTH, "a segunda subida gira de novo");
        helper.succeed();
    }

    /** Agachado, o martelo troca o giro do lado clicado: 90°, 180°, -90° e de volta; pela frente, nada. */
    @GameTest
    public void hammerCyclesASide(GameTestHelper helper) {
        BlockPos abs = table(helper, stairs(Direction.NORTH));
        TurntableBlockEntity table = (TurntableBlockEntity) helper.getLevel().getBlockEntity(abs);
        helper.assertValueEqual(table.rotation(Direction.WEST), Rotation.CLOCKWISE_90, "giro de fábrica");
        helper.assertValueEqual(table.rotation(Direction.UP), Rotation.NONE, "a frente não gira");
        hammer(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(table.rotation(Direction.WEST), Rotation.CLOCKWISE_180, "um clique");
        helper.assertValueEqual(table.rotation(Direction.EAST), Rotation.CLOCKWISE_90, "os outros lados ficam");
        power(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.SOUTH, "meia volta pelo oeste");
        power(helper, abs, Direction.WEST, false);
        hammer(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(table.rotation(Direction.WEST), Rotation.COUNTERCLOCKWISE_90, "dois cliques");
        power(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs.above()).getValue(StairBlock.FACING), Direction.EAST, "90° para o outro lado");
        hammer(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(table.rotation(Direction.WEST), Rotation.CLOCKWISE_90, "três cliques voltam ao começo");
        hammer(helper, abs, Direction.UP, true);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(TurntableBlock.FACING), Direction.UP, "pela frente, agachado, nada");
        helper.succeed();
    }

    /** Sem agachar, o martelo vira a mesa em volta do eixo da face clicada, e o giro de cada lado vai junto. */
    @GameTest
    public void hammerReorientsLikeAPiston(GameTestHelper helper) {
        BlockPos abs = table(helper, Blocks.AIR.defaultBlockState());
        TurntableBlockEntity table = (TurntableBlockEntity) helper.getLevel().getBlockEntity(abs);
        hammer(helper, abs, Direction.EAST, true);
        helper.assertValueEqual(table.rotation(Direction.EAST), Rotation.CLOCKWISE_180, "o leste em meia volta");
        hammer(helper, abs, Direction.EAST, false);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(TurntableBlock.FACING), Direction.NORTH, "pelo leste, de cima para o norte");
        TurntableBlockEntity after = (TurntableBlockEntity) helper.getLevel().getBlockEntity(abs);
        helper.assertTrue(after == table, "a mesa é a mesma");
        helper.assertValueEqual(table.rotation(Direction.EAST), Rotation.CLOCKWISE_180, "o leste continua em meia volta");
        helper.assertValueEqual(table.rotation(Direction.UP), Rotation.CLOCKWISE_90, "o de cima, que era o sul, tem o giro de fábrica");
        hammer(helper, abs, Direction.WEST, false);
        helper.assertValueEqual(helper.getLevel().getBlockState(abs).getValue(TurntableBlock.FACING), Direction.UP, "pelo oeste, de volta para cima");
        helper.assertValueEqual(table.rotation(Direction.EAST), Rotation.CLOCKWISE_180, "o leste de novo em meia volta");
        helper.succeed();
    }

    /** O baú duplo não gira; a tocha de parede que ficaria sem apoio volta atrás. */
    @GameTest
    public void refusesWhatWouldBreak(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = table(helper, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.LEFT));
        level.setBlock(abs.above().east(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH).setValue(ChestBlock.TYPE, ChestType.RIGHT), Block.UPDATE_ALL);
        power(helper, abs, Direction.WEST, true);
        helper.assertValueEqual(level.getBlockState(abs.above()).getValue(ChestBlock.FACING), Direction.NORTH, "o baú duplo fica");

        BlockPos torchTable = helper.absolutePos(new BlockPos(3, 1, 6));
        level.setBlock(torchTable, SWBlocks.TURNTABLE.get().defaultBlockState().setValue(TurntableBlock.FACING, Direction.UP), Block.UPDATE_ALL);
        level.setBlock(torchTable.above().north(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        level.setBlock(torchTable.above(), Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        power(helper, torchTable, Direction.WEST, true);
        BlockState torch = level.getBlockState(torchTable.above());
        helper.assertTrue(torch.is(Blocks.WALL_TORCH) && torch.getValue(WallTorchBlock.FACING) == Direction.SOUTH, "a tocha deveria ficar como estava: " + torch);
        helper.succeed();
    }

    /** O giro de cada lado se guarda ao salvar; posta, a frente olha para onde o jogador olha (agachado, ao contrário). */
    @GameTest
    public void keepsItsSidesWhenSaved(GameTestHelper helper) {
        BlockPos abs = table(helper, Blocks.AIR.defaultBlockState());
        TurntableBlockEntity table = (TurntableBlockEntity) helper.getLevel().getBlockEntity(abs);
        hammer(helper, abs, Direction.SOUTH, true);
        hammer(helper, abs, Direction.SOUTH, true);
        var tag = table.saveWithFullMetadata(helper.getLevel().registryAccess());
        TurntableBlockEntity copy = (TurntableBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(abs, table.getBlockState(), tag,
                helper.getLevel().registryAccess());
        helper.assertTrue(copy != null && copy.rotation(Direction.SOUTH) == Rotation.COUNTERCLOCKWISE_90 && copy.rotation(Direction.NORTH) == Rotation.CLOCKWISE_90,
                "a cópia salva deveria ter os mesmos giros");
        // posta olhando para baixo, a frente vai para baixo; agachado, para cima
        for (boolean sneaking : new boolean[]{false, true}) {
            BlockPos floor = helper.absolutePos(new BlockPos(sneaking ? 6 : 1, 1, 6));
            helper.getLevel().setBlock(floor, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            player.setXRot(90.0F);
            player.setShiftKeyDown(sneaking);
            ItemStack item = new ItemStack(SWBlocks.TURNTABLE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, item);
            item.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(floor).relative(Direction.UP, 0.5), Direction.UP, floor, false)));
            BlockState placed = helper.getLevel().getBlockState(floor.above());
            helper.assertTrue(placed.is(SWBlocks.TURNTABLE.get()) && placed.getValue(TurntableBlock.FACING) == (sneaking ? Direction.UP : Direction.DOWN),
                    (sneaking ? "agachado" : "em pé") + ", a frente saiu errada: " + placed);
        }
        helper.succeed();
    }
}
