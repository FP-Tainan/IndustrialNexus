package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireCollisions;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 5b do Steelworks: o bloco posto no caminho corta o fio, e o fio desencapado com energia dá choque. */
public class WireHazardGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    private static BlockPos connector(GameTestHelper helper, ConnectorKind kind, BlockPos below) {
        if (helper.getBlockState(below).isAir()) helper.setBlock(below, Blocks.STONE);
        BlockPos rel = below.above();
        helper.setBlock(rel, SWBlocks.CONNECTORS.get(kind).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        return helper.absolutePos(rel);
    }

    private static void wire(GameTestHelper helper, WireType type, BlockPos a, BlockPos b) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack coil = new ItemStack(SWItems.WIRE_COILS.get(type).get(), 4);
        for (BlockPos abs : new BlockPos[]{a, b}) {
            player.setItemInHand(InteractionHand.MAIN_HAND, coil);
            player.gameMode.useItemOn(player, helper.getLevel(), coil, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        }
    }

    private static WireNetwork wires(GameTestHelper helper) {
        return WireNetwork.get(helper.getLevel());
    }

    /** O meio da curva do fio, em coordenadas do mundo. */
    private static Vec3 middle(Connection connection) {
        return Vec3.atLowerCornerOf(connection.endA().pos()).add(connection.catenary().point(0.5));
    }

    /** Pedra posta na casa do meio do fio: o fio sai e o rolo cai num vizinho vazio. */
    @GameTest(maxTicks = 20)
    public void blockInTheWayCutsTheWire(GameTestHelper helper) {
        BlockPos a = connector(helper, ConnectorKind.LV, new BlockPos(1, 1, 1));
        BlockPos b = connector(helper, ConnectorKind.LV, new BlockPos(6, 1, 1));
        wire(helper, WireType.COPPER, a, b);
        List<Connection> placed = wires(helper).at(a);
        helper.assertTrue(placed.size() == 1, "deveria haver um fio: " + placed.size());
        BlockPos inTheWay = BlockPos.containing(middle(placed.getFirst()));
        helper.assertFalse(wires(helper).collisions().at(inTheWay).isEmpty(), "o fio deveria passar pela casa " + inTheWay);

        // ar não corta nada; a pedra corta
        helper.getLevel().setBlock(inTheWay, Blocks.TORCH.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(wires(helper).at(a).size() == 1, "uma tocha (sem colisão) não deveria cortar o fio");
        helper.getLevel().setBlock(inTheWay, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.assertTrue(wires(helper).at(a).isEmpty(), "a pedra deveria ter cortado o fio");
        helper.assertTrue(wires(helper).collisions().at(inTheWay).isEmpty(), "o fio cortado não deveria ficar no índice");
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(inTheWay).inflate(1.5),
                entity -> entity.getItem().is(SWItems.WIRE_COILS.get(WireType.COPPER).get()));
        helper.assertTrue(drops.size() == 1, "deveria cair um rolo: " + drops.size());
        helper.succeed();
    }

    /** Gerador aceso → fio de cobre desencapado: o porco que encosta no meio dele perde vida. */
    @GameTest(maxTicks = 200)
    public void bareWireWithPowerShocks(GameTestHelper helper) {
        Pig pig = shockScene(helper, WireType.COPPER);
        helper.succeedWhen(() -> {
            if (pig.getHealth() >= pig.getMaxHealth()) helper.fail("o porco ainda não levou choque");
        });
    }

    /** O mesmo com fio isolado: nada. */
    @GameTest(maxTicks = 100)
    public void insulatedWireDoesNotShock(GameTestHelper helper) {
        Pig pig = shockScene(helper, WireType.COPPER_INSULATED);
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(pig.getHealth() >= pig.getMaxHealth(), "o fio isolado não deveria dar choque: " + pig.getHealth());
            helper.succeed();
        });
    }

    /** Gerador com carvão e BatBox ligados por um fio; um porco parado, sem gravidade, com o meio do fio no corpo. */
    private static Pig shockScene(GameTestHelper helper, WireType type) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos batboxPos = new BlockPos(6, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        BlockPos a = connector(helper, ConnectorKind.LV, generator);
        BlockPos b = connector(helper, ConnectorKind.LV, batboxPos);
        wire(helper, type, a, b);
        List<Connection> placed = wires(helper).at(a);
        helper.assertTrue(placed.size() == 1, "deveria haver um fio: " + placed.size());
        WireCollisions.Path path = wires(helper).collisions().path(placed.getFirst());
        helper.assertTrue(path != null, "o fio deveria ter caminho");
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));

        Vec3 middle = middle(placed.getFirst());
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, helper.relativeVec(middle.subtract(0.0, 0.45, 0.0)));
        pig.setNoGravity(true);
        pig.setPos(middle.x, middle.y - 0.45, middle.z);
        helper.assertTrue(path.touches(pig.getBoundingBox()), "o porco deveria estar encostado no fio");
        return pig;
    }
}
