package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.block.StripCurtainBlock;
import net.industrialnexus.steelworks.block.entity.StripCurtainBlockEntity;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Fatia 7ao do Steelworks: a cortina de tiras. */
public class StripCurtainGameTest {
    private static final BlockPos CURTAIN = new BlockPos(1, 2, 1);

    private static BlockPos wallCurtain(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CURTAIN);
        helper.getLevel().setBlock(pos.north(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        helper.getLevel().setBlock(pos, SWBlocks.STRIP_CURTAIN.get().defaultBlockState()
                .setValue(StripCurtainBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
        return pos;
    }

    private static StripCurtainBlockEntity curtain(GameTestHelper helper, BlockPos abs) {
        return (StripCurtainBlockEntity) helper.getLevel().getBlockEntity(abs);
    }

    private static void screwdriver(GameTestHelper helper, BlockPos abs) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ItemStack tool = new ItemStack(SWItems.SCREWDRIVER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.useItemOn(player, helper.getLevel(), tool, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.SOUTH, abs, false));
    }

    /**
     * Presa na parede norte, as tiras pendem no bloco de baixo, junto da parede: um suporte de armadura ali liga o sinal
     * (e o vizinho recebe); tirado o suporte, apaga.
     */
    @GameTest(maxTicks = 60)
    public void wallCurtainSignalsWhileSomethingIsThere(GameTestHelper helper) {
        BlockPos pos = wallCurtain(helper);
        ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(1.5, 1, 1.05));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(curtain(helper, pos).signal(), 15, "sinal com alguém nas tiras");
                    helper.assertTrue(helper.getLevel().hasNeighborSignal(pos.east()), "o vizinho do leste deveria receber o sinal");
                    helper.assertTrue(!helper.getLevel().hasNeighborSignal(pos.above()), "para cima não sai sinal");
                })
                .thenExecute(stand::discard)
                .thenWaitUntil(() -> helper.assertValueEqual(curtain(helper, pos).signal(), 0, "ninguém nas tiras, sem sinal"))
                .thenSucceed();
    }

    /** Longe da parede (no meio do bloco de baixo), as tiras da parede norte não veem ninguém. */
    @GameTest(maxTicks = 30)
    public void wallCurtainOnlySeesItsStrips(GameTestHelper helper) {
        BlockPos pos = wallCurtain(helper);
        helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(1.5, 1, 1.7));
        helper.runAfterDelay(20, () -> {
            helper.assertValueEqual(curtain(helper, pos).signal(), 0, "o suporte não está nas tiras");
            helper.succeed();
        });
    }

    /** A chave de fenda liga o sinal forte, que vai só para a parede onde a barra está presa. */
    @GameTest(maxTicks = 60)
    public void screwdriverMakesItStrong(GameTestHelper helper) {
        BlockPos pos = wallCurtain(helper);
        helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(1.5, 1, 1.05));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(curtain(helper, pos).signal(), 15, "sinal com alguém nas tiras"))
                .thenExecute(() -> {
                    helper.assertValueEqual(helper.getLevel().getDirectSignalTo(pos.north()), 0, "sem a chave de fenda, a parede não recebe sinal forte");
                    screwdriver(helper, pos);
                    helper.assertTrue(curtain(helper, pos).strong(), "a chave de fenda liga o sinal forte");
                    helper.assertValueEqual(helper.getLevel().getDirectSignalTo(pos.north()), 15, "sinal forte na parede");
                    helper.assertValueEqual(helper.getLevel().getDirectSignalTo(pos.east()), 0, "o sinal forte é só da parede");
                })
                .thenSucceed();
    }

    /** Presa no teto, quem encosta nas tiras liga o sinal na hora; e as tiras não barram ninguém. */
    @GameTest(maxTicks = 40)
    public void ceilingCurtainSignalsOnTouch(GameTestHelper helper) {
        // no chão, para a galinha (que não sobe) encostar nas tiras
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlock(pos.above(), Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockState state = SWBlocks.STRIP_CURTAIN.get().defaultBlockState().setValue(StripCurtainBlock.CEILING_ATTACHED, true);
        helper.getLevel().setBlock(pos, state, Block.UPDATE_ALL);
        helper.assertTrue(state.getCollisionShape(helper.getLevel(), pos).max(Direction.Axis.Y) > 0.8
                && state.getCollisionShape(helper.getLevel(), pos).min(Direction.Axis.Y) >= 0.8, "só a barra de cima é dura");
        helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, new BlockPos(1, 1, 1));
        helper.succeedWhen(() -> helper.assertValueEqual(curtain(helper, pos).signal(), 15, "sinal com alguém nas tiras"));
    }

    /**
     * Tinge-se como a armadura de couro; posta, a cortina guarda a cor do item, e quebrada devolve a cortina na mesma cor.
     * Clicando a face de baixo de um bloco, fica presa no teto.
     */
    @GameTest
    public void dyedCurtainKeepsItsColour(GameTestHelper helper) {
        ItemStack plain = new ItemStack(SWBlocks.STRIP_CURTAIN.get());
        CraftingInput input = CraftingInput.of(2, 1, List.of(plain, new ItemStack(Items.DYE.red())));
        ItemStack dyed = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
        DyedItemColor colour = dyed.get(DataComponents.DYED_COLOR);
        helper.assertTrue(dyed.is(SWBlocks.STRIP_CURTAIN.get().asItem()) && colour != null, "a cortina tingida de vermelho: " + dyed);
        int rgb = colour.rgb() & 0xFFFFFF;
        helper.assertTrue(rgb != StripCurtainBlockEntity.WHITE, "a tinta muda a cor");

        BlockPos stone = helper.absolutePos(new BlockPos(1, 3, 1));
        helper.getLevel().setBlock(stone, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, dyed.copy());
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone).relative(Direction.DOWN, 0.5), Direction.DOWN, stone, false));
        BlockPos pos = stone.below();
        BlockState state = helper.getLevel().getBlockState(pos);
        helper.assertTrue(state.is(SWBlocks.STRIP_CURTAIN.get()) && state.getValue(StripCurtainBlock.CEILING_ATTACHED), "presa no teto: " + state);
        helper.assertValueEqual(curtain(helper, pos).colour(), rgb, "a cortina posta guarda a cor do item");
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), pos, curtain(helper, pos), null, ItemStack.EMPTY);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().has(DataComponents.DYED_COLOR)
                && (drops.getFirst().get(DataComponents.DYED_COLOR).rgb() & 0xFFFFFF) == rgb, "quebrada, volta na mesma cor: " + drops);
        helper.succeed();
    }
}
