package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.ic2.registry.IC2Components;
import net.industrialnexus.steelworks.block.BarrelBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.FluidPipeBlock;
import net.industrialnexus.steelworks.block.FluidPipeBlock.Style;
import net.industrialnexus.steelworks.block.entity.BarrelBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 7h do Steelworks: barris de madeira e de metal e o cano de fluido. */
public class FluidPipeGameTest {
    private static final long BUCKET = FluidConstants.BUCKET;
    private static final FluidVariant WATER = FluidVariant.of(Fluids.WATER);

    private static BarrelBlockEntity barrel(GameTestHelper helper, BlockPos rel) {
        return (BarrelBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(rel));
    }

    private static Style style(GameTestHelper helper, BlockPos rel, Direction side) {
        return FluidPipeBlock.style(helper.getLevel().getBlockState(helper.absolutePos(rel)), side);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, BlockPos abs, Vec3 local, Direction face) {
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        player.gameMode.useItemOn(player, helper.getLevel(), hammer, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atLowerCornerOf(abs).add(local), face, abs, false));
    }

    /**
     * O barril de cima despeja pelo fundo no cano; o cano leva, 50 mB por vez, até o barril de baixo do outro lado, que
     * recebe por cima. Nada se perde no caminho, e o cano encostado no barril leva flange nos dois braços.
     */
    @GameTest(maxTicks = 120)
    public void pipeCarriesFromBarrelToBarrel(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 3, 1), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(new BlockPos(3, 1, 1), SWBlocks.WOODEN_BARREL.get());
        for (int x = 1; x <= 3; x++) helper.setBlock(new BlockPos(x, 2, 1), SWBlocks.FLUID_PIPE.get());
        barrel(helper, new BlockPos(1, 3, 1)).setFluid(WATER, 4 * BUCKET);
        helper.succeedWhen(() -> {
            BarrelBlockEntity from = barrel(helper, new BlockPos(1, 3, 1));
            BarrelBlockEntity to = barrel(helper, new BlockPos(3, 1, 1));
            helper.assertTrue(to.amount() >= BUCKET, "o barril de baixo deveria ter recebido um balde: " + to.amount());
            helper.assertTrue(from.amount() + to.amount() == 4 * BUCKET, "fluido perdido ou criado no cano: " + from.amount() + " + " + to.amount());
            helper.assertTrue(style(helper, new BlockPos(1, 2, 1), Direction.UP) == Style.FLANGE
                    && style(helper, new BlockPos(1, 2, 1), Direction.EAST) == Style.FLANGE
                    && style(helper, new BlockPos(1, 2, 1), Direction.NORTH) == Style.NONE, "o primeiro cano deveria ligar em cima e a leste");
            helper.assertTrue(style(helper, new BlockPos(3, 2, 1), Direction.DOWN) != Style.NONE, "o último cano deveria ligar no barril de baixo");
        });
    }

    /** Numa linha reta de canos, os do meio são lisos; o martelo no braço desliga o lado nos dois canos, e no miolo religa. */
    @GameTest(maxTicks = 40)
    public void hammerDisconnectsBothPipes(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) helper.setBlock(new BlockPos(x, 1, 1), SWBlocks.FLUID_PIPE.get());
        ServerLevel level = helper.getLevel();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(style(helper, new BlockPos(2, 1, 1), Direction.EAST) == Style.PLAIN
                    && style(helper, new BlockPos(2, 1, 1), Direction.WEST) == Style.PLAIN, "o cano do meio deveria ser liso");
            Direction east = helper.getAbsoluteDirection(Direction.EAST);
            BlockPos abs = helper.absolutePos(new BlockPos(2, 1, 1));
            Vec3 arm = new Vec3(0.5, 0.5, 0.5).add(Vec3.atLowerCornerOf(east.getUnitVec3i()).scale(0.4));
            ServerPlayer player = helper.makeMockServerPlayerInLevel();
            click(helper, player, abs, arm, Direction.UP);
            helper.assertTrue(FluidPipeBlock.style(level.getBlockState(abs), east) == Style.NONE, "o martelo no braço deveria desligar o lado");
            helper.assertTrue(FluidPipeBlock.style(level.getBlockState(abs.relative(east)), east.getOpposite()) == Style.NONE,
                    "o cano vizinho deveria desligar o mesmo lado");
            Vec3 face = new Vec3(0.5, 0.5, 0.5).add(Vec3.atLowerCornerOf(east.getUnitVec3i()).scale(0.25));
            click(helper, player, abs, face, east);
            helper.assertTrue(FluidPipeBlock.style(level.getBlockState(abs), east) != Style.NONE, "clicar o miolo deveria religar o lado");
            helper.assertTrue(FluidPipeBlock.style(level.getBlockState(abs.relative(east)), east.getOpposite()) != Style.NONE,
                    "o vizinho deveria religar também");
            helper.succeed();
        });
    }

    /** O de madeira não aguenta fluido quente; o de metal guarda qualquer um. */
    @GameTest(maxTicks = 20)
    public void woodenBarrelRefusesLava(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(new BlockPos(3, 1, 1), SWBlocks.METAL_BARREL.get());
        FluidVariant lava = FluidVariant.of(Fluids.LAVA);
        try (Transaction transaction = Transaction.openOuter()) {
            long wooden = barrel(helper, new BlockPos(1, 1, 1)).storage(null).insert(lava, BUCKET, transaction);
            long water = barrel(helper, new BlockPos(1, 1, 1)).storage(null).insert(WATER, BUCKET, transaction);
            long metal = barrel(helper, new BlockPos(3, 1, 1)).storage(null).insert(lava, BUCKET, transaction);
            helper.assertTrue(wooden == 0, "o barril de madeira não deveria aceitar lava: " + wooden);
            helper.assertTrue(water == BUCKET, "o barril de madeira deveria aceitar água: " + water);
            helper.assertTrue(metal == BUCKET, "o barril de metal deveria aceitar lava: " + metal);
        }
        helper.succeed();
    }

    /** Pela lateral não passa fluido; por cima só entra e por baixo só sai, até o martelo trocar. */
    @GameTest(maxTicks = 20)
    public void barrelSidesFollowTheHammer(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), SWBlocks.WOODEN_BARREL.get());
        BarrelBlockEntity barrel = barrel(helper, new BlockPos(1, 1, 1));
        helper.assertTrue(barrel.storage(Direction.NORTH) == null, "pela lateral não deveria passar nada");
        try (Transaction transaction = Transaction.openOuter()) {
            helper.assertTrue(barrel.storage(Direction.UP).insert(WATER, BUCKET, transaction) == BUCKET, "por cima deveria entrar");
            helper.assertTrue(barrel.storage(Direction.DOWN).insert(WATER, BUCKET, transaction) == 0, "por baixo não deveria entrar");
        }
        BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 1));
        click(helper, helper.makeMockServerPlayerInLevel(), abs, new Vec3(0.5, 1.0, 0.5), Direction.UP);
        helper.assertTrue(BarrelBlock.config(helper.getLevel().getBlockState(abs), Direction.UP) == SideConfig.OUTPUT,
                "o martelo deveria passar o topo de entrada para saída");
        helper.succeed();
    }

    /** O de metal para de despejar com sinal de redstone; tirado o sinal, volta. */
    @GameTest(maxTicks = 60)
    public void metalBarrelStopsWithRedstone(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), SWBlocks.WOODEN_BARREL.get());
        helper.setBlock(new BlockPos(1, 2, 1), SWBlocks.METAL_BARREL.get());
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.REDSTONE_BLOCK);
        barrel(helper, new BlockPos(1, 2, 1)).setFluid(WATER, 3 * BUCKET);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(barrel(helper, new BlockPos(1, 1, 1)).amount() == 0, "com redstone, o de metal não deveria despejar");
            helper.setBlock(new BlockPos(2, 2, 1), Blocks.AIR);
        });
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(barrel(helper, new BlockPos(1, 1, 1)).amount() == 3 * BUCKET,
                    "sem o sinal, deveria ter despejado tudo: " + barrel(helper, new BlockPos(1, 1, 1)).amount());
            helper.succeed();
        });
    }

    /** Meio barril dá 7 no comparador; quebrado, o fluido vai junto no item. */
    @GameTest(maxTicks = 20)
    public void barrelKeepsFluidWhenBroken(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), SWBlocks.METAL_BARREL.get());
        BarrelBlockEntity barrel = barrel(helper, new BlockPos(1, 1, 1));
        barrel.setFluid(WATER, 6 * BUCKET);
        helper.assertTrue(barrel.comparator() == 7, "meio barril deveria dar 7 no comparador: " + barrel.comparator());
        BlockPos abs = helper.absolutePos(new BlockPos(1, 1, 1));
        ServerLevel level = helper.getLevel();
        level.destroyBlock(abs, true);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.0),
                entity -> entity.getItem().is(SWBlocks.METAL_BARREL.get().asItem()));
        helper.assertTrue(drops.size() == 1, "deveria cair um barril: " + drops.size());
        StoredFluid stored = drops.getFirst().getItem().get(IC2Components.STORED_FLUID.get());
        helper.assertTrue(stored != null && stored.amount() == 6 * BUCKET && stored.variant().equals(WATER),
                "o item deveria guardar os seis baldes de água: " + stored);
        helper.succeed();
    }
}
