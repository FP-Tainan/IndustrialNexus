package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEComponents;
import net.industrialnexus.steelworks.block.CapacitorBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.block.entity.CapacitorBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7bg do Steelworks: o capacitor criativo ({@code CapacitorCreativeBlockEntity}) sai por todas as faces de fábrica,
 * nunca esvazia, engole o que entra pelas faces de entrada, marca 15 no comparador, troca a tensão pela mão e cai sem
 * energia no item.
 */
public class CreativeCapacitorGameTest {
    private static CapacitorBlockEntity creative(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, SWBlocks.CAPACITOR_CREATIVE.get());
        return helper.getBlockEntity(pos, CapacitorBlockEntity.class);
    }

    /** De fábrica, todas as faces são saída; enche um capacitor em cima e outro embaixo, e continua cheio. */
    @GameTest(maxTicks = 200)
    public void itFeedsEveryFaceAndNeverEmpties(GameTestHelper helper) {
        BlockPos middle = new BlockPos(2, 2, 2);
        CapacitorBlockEntity source = creative(helper, middle);
        for (Direction direction : Direction.values()) {
            helper.assertValueEqual(SideConfig.OUTPUT, CapacitorBlock.config(helper.getBlockState(middle), direction), "saída em " + direction);
        }
        helper.setBlock(middle.above(), SWBlocks.CAPACITOR_LV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.DOWN), SideConfig.INPUT));
        helper.setBlock(middle.below(), SWBlocks.CAPACITOR_LV.get());
        CapacitorBlockEntity above = helper.getBlockEntity(middle.above(), CapacitorBlockEntity.class);
        CapacitorBlockEntity below = helper.getBlockEntity(middle.below(), CapacitorBlockEntity.class);
        helper.succeedWhen(() -> {
            helper.assertTrue(above.storedEnergy() >= above.capacity() / 2 && below.storedEnergy() >= below.capacity() / 2,
                    "os dois enchem: " + above.storedEnergy() + " e " + below.storedEnergy());
            helper.assertValueEqual(source.capacity(), source.storedEnergy(), "o criativo continua cheio");
        });
    }

    /** Com uma face de entrada, engole a energia que chega sem nunca encher. */
    @GameTest(maxTicks = 200)
    public void itSwallowsWhatComesIn(GameTestHelper helper) {
        BlockPos middle = new BlockPos(2, 2, 2);
        helper.setBlock(middle, SWBlocks.CAPACITOR_CREATIVE.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), SideConfig.INPUT));
        CapacitorBlockEntity sink = helper.getBlockEntity(middle, CapacitorBlockEntity.class);
        helper.setBlock(middle.above(), SWBlocks.CAPACITOR_LV.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), SideConfig.NONE)
                .setValue(CapacitorBlock.SIDES.get(Direction.DOWN), SideConfig.OUTPUT));
        CapacitorBlockEntity full = helper.getBlockEntity(middle.above(), CapacitorBlockEntity.class);
        // um décimo da carga: a 25.600 CW por tique, esvazia em uns 40 tiques
        full.setStoredEnergy(full.capacity() / 10);
        helper.succeedWhen(() -> {
            helper.assertTrue(full.storedEnergy() == 0, "o de BT esvaziou no criativo: " + full.storedEnergy());
            helper.assertValueEqual(sink.capacity(), sink.storedEnergy(), "o criativo não muda");
        });
    }

    /** O comparador lê sempre 15 ({@code getEnergyStored} igual ao máximo). */
    @GameTest(maxTicks = 60)
    public void theComparatorReadsFull(GameTestHelper helper) {
        CapacitorBlockEntity capacitor = creative(helper, new BlockPos(2, 2, 2));
        helper.succeedWhen(() -> helper.assertValueEqual(15, capacitor.comparatorOutput(), "comparador"));
    }

    /** A mão vazia passa pelas tensões do motor criativo e volta à primeira. */
    @GameTest(maxTicks = 20)
    public void theHandCyclesTheVoltage(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        CapacitorBlockEntity capacitor = creative(helper, pos);
        helper.assertValueEqual(220, capacitor.voltage(), "de fábrica, 220");
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos abs = helper.absolutePos(pos);
        int[] expected = {1_000, 2_400, 13_800, 220};
        for (int voltage : expected) {
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
            helper.assertValueEqual(voltage, capacitor.voltage(), "tensão");
        }
        helper.succeed();
    }

    /** Quebrado, cai com as faces e sem energia no item (o criativo não guarda energia). */
    @GameTest(maxTicks = 20)
    public void brokenItKeepsTheSidesButNoEnergy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, SWBlocks.CAPACITOR_CREATIVE.get().defaultBlockState()
                .setValue(CapacitorBlock.SIDES.get(Direction.UP), SideConfig.NONE));
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        var items = helper.getEntities(EntityTypes.ITEM, pos, 2);
        helper.assertValueEqual(1, items.size(), "um item");
        ItemStack stack = items.getFirst().getItem();
        helper.assertTrue(stack.is(SWBlocks.CAPACITOR_CREATIVE.get().asItem()), "o capacitor criativo");
        helper.assertTrue(stack.get(CEComponents.STORED_ENERGY.get()) == null, "sem energia no item");
        helper.assertTrue(stack.get(net.minecraft.core.component.DataComponents.BLOCK_STATE) != null, "as faces vão no item");
        items.forEach(ItemEntity::discard);
        helper.succeed();
    }
}
