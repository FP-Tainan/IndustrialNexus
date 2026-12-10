package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.DynamoBlock;
import net.industrialnexus.steelworks.block.WatermillBlock;
import net.industrialnexus.steelworks.block.WindmillBlock;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.block.entity.WatermillBlockEntity;
import net.industrialnexus.steelworks.block.entity.WindmillBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Fatia 6b do Steelworks: dínamo, roda d'água e moinho de vento. A arena {@code cinetica} (16×14×16, só ar) cabe o
 * disco de nove de altura do moinho com os sete blocos de vento à frente, e a roda com o aro em volta.
 */
public class MillGameTest {
    private static final String ARENA = "industrialnexus-test:cinetica";

    /** Jogador de mentira num canto da arena, longe de onde as rodas vão. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(14, 1, 14))));
        return player;
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = Vec3.atCenterOf(abs).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** Moinho olhando para o norte com o dínamo atrás e um capacitor de BT embaixo do dínamo. */
    private static WindmillBlockEntity windmill(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, SWBlocks.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        helper.setBlock(pos.south(), SWBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.NORTH));
        helper.setBlock(pos.south().below(), SWBlocks.CAPACITOR_LV.get());
        return helper.getBlockEntity(pos, WindmillBlockEntity.class);
    }

    /** Disco livre e vento livre: 57 casas × 7 de fundo = 399, e o dínamo enche o capacitor. */
    @GameTest(structure = ARENA, maxTicks = 200)
    public void windmillTurnsTheDynamo(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 5, 9);
        WindmillBlockEntity windmill = windmill(helper, pos);
        windmill.recompute();
        helper.assertTrue(windmill.turnSpeed() == 399.0F, "o vento livre deveria contar 399: " + windmill.turnSpeed());
        CapacitorBlockEntity capacitor = helper.getBlockEntity(pos.south().below(), CapacitorBlockEntity.class);
        helper.succeedWhen(() -> {
            if (capacitor.storedEnergy() <= 0) helper.fail("o capacitor ainda está vazio");
        });
    }

    /** Um bloco dentro do disco das pás para o moinho; um moinho na frente rouba quase todo o vento. */
    @GameTest(structure = ARENA, maxTicks = 20)
    public void blockedWindmillStandsStill(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 5, 9);
        WindmillBlockEntity windmill = windmill(helper, pos);
        helper.setBlock(pos.east(2), Blocks.STONE);
        windmill.recompute();
        helper.assertTrue(windmill.turnSpeed() == 0.0F, "com pedra no disco não deveria girar: " + windmill.turnSpeed());
        helper.setBlock(pos.east(2), Blocks.AIR);
        helper.setBlock(pos.north(3), SWBlocks.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        windmill.recompute();
        // 398 casas livres + o moinho da frente (−179) = 219
        helper.assertTrue(windmill.turnSpeed() == 219.0F, "um moinho à frente deveria deixar 219: " + windmill.turnSpeed());
        helper.succeed();
    }

    /** Velas põem-se com a mão, até oito; quebrado, o moinho cai com elas e volta com elas. */
    @GameTest(structure = ARENA, maxTicks = 20)
    public void sailsGoOnAndComeBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(8, 5, 9);
        WindmillBlockEntity windmill = windmill(helper, pos);
        windmill.recompute();
        double bare = windmill.getActualTurnSpeed();
        ServerPlayer player = player(helper);
        BlockPos abs = helper.absolutePos(pos);
        for (int i = 0; i < 10; i++) click(helper, player, new ItemStack(SWItems.WINDMILL_SAIL.get()), abs, Direction.NORTH);
        helper.assertTrue(windmill.sails() == WindmillBlockEntity.MAX_SAILS, "deveria parar em oito velas: " + windmill.sails());
        double sailed = windmill.getActualTurnSpeed();
        // 0,5 + 8 × 0,125 = 1,5: três vezes o giro sem velas
        helper.assertTrue(Math.abs(sailed / bare - 3.0) < 1e-6, "oito velas deveriam triplicar o giro: " + sailed / bare);
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.0),
                entity -> entity.getItem().is(SWBlocks.WINDMILL.get().asItem()));
        helper.assertTrue(drops.size() == 1, "deveria cair um moinho: " + drops.size());
        Integer sails = drops.getFirst().getItem().get(SWComponents.WINDMILL_SAILS.get());
        helper.assertTrue(sails != null && sails == 8, "o item deveria guardar as velas: " + sails);
        BlockPos floor = new BlockPos(3, 1, 3);
        helper.setBlock(floor, Blocks.STONE);
        click(helper, player, drops.getFirst().getItem(), helper.absolutePos(floor), Direction.UP);
        helper.assertTrue(level.getBlockEntity(helper.absolutePos(floor.above())) instanceof WindmillBlockEntity back && back.sails() == 8,
                "posto de novo, deveria voltar com as velas");
        helper.succeed();
    }

    private static int wheelBlocks(GameTestHelper helper, BlockPos center) {
        int count = 0;
        for (int hh = -2; hh <= 2; hh++) {
            for (int ww = -2; ww <= 2; ww++) {
                if (helper.getBlockState(WatermillBlock.part(center, Direction.SOUTH, ww, hh)).is(SWBlocks.WATERMILL.get())) count++;
            }
        }
        return count;
    }

    /** Posta pela lateral de um bloco, a roda ocupa as 21 casas; quebrada uma, sai inteira e dá um item só. */
    @GameTest(structure = ARENA, maxTicks = 20)
    public void watermillPlacesAndBreaksWhole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos support = new BlockPos(8, 6, 5);
        helper.setBlock(support, Blocks.STONE);
        click(helper, player(helper), new ItemStack(SWBlocks.WATERMILL.get()), helper.absolutePos(support), Direction.SOUTH);
        BlockPos center = support.south();
        BlockState state = helper.getBlockState(center);
        helper.assertTrue(state.is(SWBlocks.WATERMILL.get()) && WatermillBlock.isCenter(state), "o centro deveria estar no bloco clicado: " + state);
        helper.assertTrue(state.getValue(WatermillBlock.FACING) == Direction.SOUTH, "a frente deveria ser a face clicada");
        helper.assertTrue(wheelBlocks(helper, center) == 21, "a roda deveria ocupar 21 casas: " + wheelBlocks(helper, center));
        helper.assertTrue(helper.getBlockEntity(center, WatermillBlockEntity.class) != null, "o centro deveria ter a entidade");
        BlockPos edge = helper.absolutePos(WatermillBlock.part(center, Direction.SOUTH, 2, 1));
        level.destroyBlock(edge, true);
        helper.assertTrue(wheelBlocks(helper, center) == 0, "a roda deveria sair inteira: " + wheelBlocks(helper, center));
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(center)).inflate(4.0),
                entity -> entity.getItem().is(SWBlocks.WATERMILL.get().asItem()));
        int dropped = drops.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
        helper.assertTrue(dropped == 1, "deveria cair uma roda só: " + dropped);
        helper.succeed();
    }

    /**
     * Roda de peito: um canal de água corre para leste por baixo da roda; ela gira e o dínamo atrás enche o capacitor.
     * Uma pedra encostada no aro trava a roda.
     */
    @GameTest(structure = ARENA, maxTicks = 300)
    public void waterTurnsTheWheel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(8, 6, 8);
        BlockState state = SWBlocks.WATERMILL.get().defaultBlockState().setValue(WatermillBlock.FACING, Direction.NORTH);
        helper.setBlock(center, state);
        state.getBlock().setPlacedBy(level, helper.absolutePos(center), state, null, ItemStack.EMPTY);
        helper.setBlock(center.south(), SWBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.NORTH));
        helper.setBlock(center.south().below(), SWBlocks.CAPACITOR_LV.get());
        // canal: chão em y 2, paredes de vidro dos lados, a fonte na ponta oeste
        for (int x = 3; x <= 12; x++) {
            helper.setBlock(new BlockPos(x, 2, 8), Blocks.STONE);
            helper.setBlock(new BlockPos(x, 3, 7), Blocks.GLASS);
            helper.setBlock(new BlockPos(x, 3, 9), Blocks.GLASS);
        }
        helper.setBlock(new BlockPos(3, 3, 8), Blocks.GLASS);
        WatermillBlockEntity wheel = helper.getBlockEntity(center, WatermillBlockEntity.class);
        helper.assertTrue(!wheel.isBlocked(), "a roda livre não deveria estar travada");
        helper.setBlock(center.east(3), Blocks.STONE);
        helper.assertTrue(wheel.isBlocked(), "uma pedra no aro deveria travar a roda");
        helper.setBlock(center.east(3), Blocks.AIR);
        helper.setBlock(new BlockPos(4, 3, 8), Blocks.WATER);
        CapacitorBlockEntity capacitor = helper.getBlockEntity(center.south().below(), CapacitorBlockEntity.class);
        helper.succeedWhen(() -> {
            if (wheel.speed() <= 0.0) helper.fail("a roda ainda não gira para o lado da água: " + wheel.speed());
            if (capacitor.storedEnergy() <= 0) helper.fail("o capacitor ainda está vazio (força " + wheel.powerOut() + ")");
        });
    }
}
