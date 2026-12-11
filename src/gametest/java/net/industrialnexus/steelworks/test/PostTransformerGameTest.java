package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.ic2.block.MachineBlock;
import net.industrialnexus.ic2.block.entity.MachineBlockEntity;
import net.industrialnexus.ic2.registry.IC2AutoBlocks;
import net.industrialnexus.steelworks.block.ConnectorBlock;
import net.industrialnexus.steelworks.block.PostTransformerBlock;
import net.industrialnexus.steelworks.block.TransformerBlock;
import net.industrialnexus.steelworks.block.deco.PostBlock;
import net.industrialnexus.steelworks.block.entity.TransformerBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.ConnectorKind;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bi do Steelworks: o transformador de MT clicado no lado de um poste fica pendurado nele ({@code
 * TransformerBlockItem} e {@code PostTransformerBlock}); na base do poste, é o de três blocos; sem o poste, cai como
 * transformador; a metade clicada escolhe o isolador, e a energia passa como no outro.
 */
public class PostTransformerGameTest {
    private static final int GENERATOR_FUEL_SLOT = 1;

    /** Um poste de aço de quatro partes com a base em {@code base}. */
    private static void post(GameTestHelper helper, BlockPos base) {
        for (int i = 0; i <= 3; i++) helper.setBlock(base.above(i), SWBlocks.STEEL_POST.get().defaultBlockState().setValue(PostBlock.POST_SLAVE, i));
    }

    /** A direção absoluta de um passo relativo (a arena pode estar girada). */
    private static Direction absolute(GameTestHelper helper, BlockPos from, BlockPos to) {
        BlockPos d = helper.absolutePos(to).subtract(helper.absolutePos(from));
        return Direction.getNearest(d.getX(), d.getY(), d.getZ(), Direction.NORTH);
    }

    /** Clica com {@code stack} na face {@code face} (absoluta) do bloco {@code abs}, na altura {@code y} dentro dele. */
    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos abs, Direction face, double y) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 hit = new Vec3(abs.getX() + 0.5 + face.getStepX() * 0.5, abs.getY() + y, abs.getZ() + 0.5 + face.getStepZ() * 0.5);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, abs, false));
    }

    /** No lado de uma parte de cima do poste, o transformador fica pendurado, virado para o poste. */
    @GameTest(maxTicks = 20)
    public void onThePostItHangs(GameTestHelper helper) {
        BlockPos base = new BlockPos(2, 1, 2);
        post(helper, base);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Direction east = absolute(helper, base, base.east());
        click(helper, player, new ItemStack(SWBlocks.TRANSFORMER.get().asItem()), helper.absolutePos(base.above(2)), east, 0.5);
        BlockPos hung = base.above(2).east();
        helper.assertBlockPresent(SWBlocks.POST_TRANSFORMER.get(), hung);
        helper.assertValueEqual(east.getOpposite(), helper.getBlockState(hung).getValue(PostTransformerBlock.FACING), "virado para o poste");
        helper.assertTrue(helper.getBlockEntity(hung, TransformerBlockEntity.class).post(), "o bloco-entidade sabe que está no poste");
        helper.assertTrue(new ItemStack(SWBlocks.POST_TRANSFORMER.get()).is(SWBlocks.TRANSFORMER.get().asItem()), "o item é o do transformador");
        helper.succeed();
    }

    /** Na base do poste, não: sai o transformador de três blocos. */
    @GameTest(maxTicks = 20)
    public void onThePostBaseItStandsTall(GameTestHelper helper) {
        BlockPos base = new BlockPos(2, 1, 2);
        post(helper, base);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Direction east = absolute(helper, base, base.east());
        click(helper, player, new ItemStack(SWBlocks.TRANSFORMER.get().asItem()), helper.absolutePos(base), east, 0.5);
        helper.assertBlockPresent(SWBlocks.TRANSFORMER.get(), base.east());
        helper.assertValueEqual(0, helper.getBlockState(base.east()).getValue(TransformerBlock.PART), "a parte de baixo");
        helper.assertBlockPresent(SWBlocks.TRANSFORMER.get(), base.east().above(2));
        helper.succeed();
    }

    /** Tirando o poste, o transformador cai como item de transformador. */
    @GameTest(maxTicks = 40)
    public void withoutThePostItDrops(GameTestHelper helper) {
        BlockPos base = new BlockPos(2, 1, 2);
        post(helper, base);
        BlockPos hung = base.above(2).east();
        Direction toPost = absolute(helper, hung, base.above(2));
        helper.setBlock(hung, SWBlocks.POST_TRANSFORMER.get().defaultBlockState().setValue(PostTransformerBlock.FACING, toPost));
        for (int i = 3; i >= 0; i--) helper.setBlock(base.above(i), Blocks.AIR);
        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(SWBlocks.POST_TRANSFORMER.get(), hung);
            var items = helper.getEntities(EntityTypes.ITEM, hung, 2);
            helper.assertTrue(items.stream().anyMatch(item -> item.getItem().is(SWBlocks.TRANSFORMER.get().asItem())), "caiu o transformador: " + items);
            items.forEach(ItemEntity::discard);
        });
    }

    /** A metade de cima pega o isolador alto (0), a de baixo o baixo (1); os pontos ficam no próprio bloco. */
    @GameTest(maxTicks = 20)
    public void theHalfClickedPicksTheInsulator(GameTestHelper helper) {
        BlockPos base = new BlockPos(2, 1, 2);
        post(helper, base);
        BlockPos hung = base.above(2).east();
        Direction toPost = absolute(helper, hung, base.above(2));
        helper.setBlock(hung, SWBlocks.POST_TRANSFORMER.get().defaultBlockState().setValue(PostTransformerBlock.FACING, toPost));
        TransformerBlockEntity transformer = helper.getBlockEntity(hung, TransformerBlockEntity.class);
        BlockPos abs = helper.absolutePos(hung);
        helper.assertValueEqual(0, transformer.targetPoint(abs, new Vec3(0.5, 0.75, 0.5), WireType.COPPER).index(), "metade de cima");
        helper.assertValueEqual(1, transformer.targetPoint(abs, new Vec3(0.5, 0.25, 0.5), WireType.COPPER).index(), "metade de baixo");
        helper.assertValueEqual(abs, transformer.wireNodePos(new ConnectionPoint(abs, 1)), "os dois pontos no mesmo bloco");
        Vec3 high = transformer.connectionOffset(new ConnectionPoint(abs, 0), new ConnectionPoint(abs, 1), WireType.ELECTRUM);
        Vec3 low = transformer.connectionOffset(new ConnectionPoint(abs, 1), new ConnectionPoint(abs, 0), WireType.COPPER);
        helper.assertTrue(high.y == 1.4375 && low.y == 0.25, "o isolador alto e o baixo: " + high + " e " + low);
        // o alto vai 0,4375 para o lado do poste, o baixo 0,0625 para o outro ({@code getConnectionOffset})
        helper.assertTrue(Math.abs(high.x - 0.5 - 0.4375 * toPost.getStepX()) < 1.0E-6 && Math.abs(high.z - 0.5 - 0.4375 * toPost.getStepZ()) < 1.0E-6,
                "o alto para o lado do poste: " + high);
        helper.assertTrue(Math.abs(low.x - 0.5 + 0.0625 * toPost.getStepX()) < 1.0E-6 && Math.abs(low.z - 0.5 + 0.0625 * toPost.getStepZ()) < 1.0E-6,
                "o baixo para o outro lado: " + low);
        helper.succeed();
    }

    /** Gerador de BT → cobre → transformador do poste → eletro → MFE: a energia sobe de tensão como no de três blocos. */
    @GameTest(maxTicks = 300)
    public void itStepsUpLikeTheTallOne(GameTestHelper helper) {
        BlockPos generator = new BlockPos(1, 1, 1);
        BlockPos mfePos = new BlockPos(5, 1, 1);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(mfePos, IC2AutoBlocks.MFE.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(generator.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        helper.setBlock(mfePos.above(), SWBlocks.CONNECTORS.get(ConnectorKind.MV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        BlockPos base = new BlockPos(3, 1, 4);
        post(helper, base);
        BlockPos hung = base.above(2).east();
        helper.setBlock(hung, SWBlocks.POST_TRANSFORMER.get().defaultBlockState().setValue(PostTransformerBlock.FACING, absolute(helper, hung, base.above(2))));
        BlockPos abs = helper.absolutePos(hung);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack copper = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        click(helper, player, copper, helper.absolutePos(generator.above()), Direction.UP, 0.5);
        click(helper, player, copper, abs, Direction.UP, 0.25);
        ItemStack electrum = new ItemStack(SWItems.WIRE_COILS.get(WireType.ELECTRUM).get(), 4);
        click(helper, player, electrum, helper.absolutePos(mfePos.above()), Direction.UP, 0.5);
        click(helper, player, electrum, abs, Direction.UP, 0.75);
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        helper.assertTrue(wires.at(new ConnectionPoint(abs, 1)).stream().anyMatch(c -> c.type() == WireType.COPPER), "o cobre no isolador baixo");
        helper.assertTrue(wires.at(new ConnectionPoint(abs, 0)).stream().anyMatch(c -> c.type() == WireType.ELECTRUM), "o eletro no alto");
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity mfe = helper.getBlockEntity(mfePos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (mfe.getStoredEnergy() <= 0) helper.fail("a MFE ainda está vazia");
        });
    }

    /**
     * Gerador → cobre → poste A → eletro → poste B → cobre → BatBox: a linha de MT do meio só tem os dois transformadores
     * e o fio, nenhum nó de face; a rede dela nasce das sementes soltas dos transformadores.
     */
    @GameTest(maxTicks = 300)
    public void twoOnPostsCarryPowerAcrossMediumVoltage(GameTestHelper helper) {
        BlockPos generator = new BlockPos(5, 1, 2);
        BlockPos batboxPos = new BlockPos(5, 1, 6);
        helper.setBlock(generator, IC2AutoBlocks.GENERATOR.get());
        helper.setBlock(batboxPos, IC2AutoBlocks.BATBOX.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        helper.setBlock(generator.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        helper.setBlock(batboxPos.above(), SWBlocks.CONNECTORS.get(ConnectorKind.LV).get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.DOWN));
        BlockPos[] hung = new BlockPos[2];
        for (int i = 0; i < 2; i++) {
            BlockPos base = new BlockPos(2, 1, 2 + 4 * i);
            post(helper, base);
            hung[i] = base.above(2).east();
            helper.setBlock(hung[i], SWBlocks.POST_TRANSFORMER.get().defaultBlockState()
                    .setValue(PostTransformerBlock.FACING, absolute(helper, hung[i], base.above(2))));
        }
        BlockPos a = helper.absolutePos(hung[0]), b = helper.absolutePos(hung[1]);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack copper = new ItemStack(SWItems.WIRE_COILS.get(WireType.COPPER).get(), 4);
        click(helper, player, copper, helper.absolutePos(generator.above()), Direction.UP, 0.5);
        click(helper, player, copper, a, Direction.UP, 0.25);
        ItemStack electrum = new ItemStack(SWItems.WIRE_COILS.get(WireType.ELECTRUM).get(), 4);
        click(helper, player, electrum, a, Direction.UP, 0.75);
        click(helper, player, electrum, b, Direction.UP, 0.75);
        click(helper, player, copper, b, Direction.UP, 0.25);
        click(helper, player, copper, helper.absolutePos(batboxPos.above()), Direction.UP, 0.5);
        WireNetwork wires = WireNetwork.get(helper.getLevel());
        for (BlockPos end : new BlockPos[]{a, b}) {
            helper.assertTrue(wires.at(new ConnectionPoint(end, 0)).size() == 1 && wires.at(new ConnectionPoint(end, 1)).size() == 1,
                    "um fio em cada isolador de " + end);
        }
        helper.getBlockEntity(generator, MachineBlockEntity.class).getInventory().setItem(GENERATOR_FUEL_SLOT, new ItemStack(Items.COAL));
        MachineBlockEntity batbox = helper.getBlockEntity(batboxPos, MachineBlockEntity.class);
        helper.succeedWhen(() -> {
            if (batbox.getStoredEnergy() <= 0) helper.fail("a BatBox ainda está vazia");
        });
    }
}
