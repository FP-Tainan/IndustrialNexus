package net.industrialnexus.steelworks.test;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.steelworks.block.deco.CatwalkBlock;
import net.industrialnexus.steelworks.block.entity.ShelfBlockEntity;
import net.industrialnexus.steelworks.menu.ShelfMenu;
import net.industrialnexus.steelworks.multiblock.SWMultiblocks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Fatia 7ae do Steelworks: a estante de caixotes, montada pela planta do livro com a frente para o sul da arena. */
public class ShelfGameTest {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);

    /** A planta do livro em {@code ORIGIN}, com os estados girados como a arena. */
    private static void build(GameTestHelper helper) {
        GuideStructures.Structure plan = GuideStructures.ALL.get("shelf");
        for (int y = 0; y < plan.sizeY(); y++) {
            for (int z = 0; z < plan.sizeZ(); z++) {
                for (int x = 0; x < plan.sizeX(); x++) {
                    String state = plan.at(x, y, z);
                    if (state == null) continue;
                    try {
                        BlockState parsed = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState();
                        helper.setBlock(ORIGIN.offset(x, y, z), parsed.rotate(helper.getTestRotation()));
                    } catch (CommandSyntaxException error) {
                        helper.fail("estado que não se lê na planta da estante: " + state);
                    }
                }
            }
        }
    }

    private static boolean form(GameTestHelper helper) {
        return SWMultiblocks.SHELF.tryForm(helper.getLevel(), helper.absolutePos(ORIGIN.offset(ShelfBlockEntity.TRIGGER)),
                helper.getAbsoluteDirection(Direction.SOUTH));
    }

    private static ShelfBlockEntity shelf(GameTestHelper helper) {
        build(helper);
        if (!form(helper)) helper.fail("a planta do livro deveria formar a estante");
        return helper.getBlockEntity(ORIGIN.offset(ShelfBlockEntity.MASTER), ShelfBlockEntity.class);
    }

    private static void click(GameTestHelper helper, ServerPlayer player, ItemStack stack, BlockPos local) {
        BlockPos abs = helper.absolutePos(ORIGIN.offset(local));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Direction front = helper.getAbsoluteDirection(Direction.SOUTH);
        player.gameMode.useItemOn(player, helper.getLevel(), stack, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), front, abs, false));
    }

    private static ItemStack crateWith(ItemStack inside) {
        ItemStack crate = new ItemStack(SWItems.CRATE.get());
        crate.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(inside)));
        return crate;
    }

    /** O martelo forma a planta; uma passarela pintada (o IE compara o estado inteiro) ou uma grade a mais não servem. */
    @GameTest(maxTicks = 20)
    public void formsOnlyFromThePlan(GameTestHelper helper) {
        build(helper);
        BlockPos painted = ORIGIN.offset(1, 2, 0);
        helper.setBlock(painted, helper.getBlockState(painted).setValue(CatwalkBlock.DYE, DyeColor.RED));
        helper.assertFalse(form(helper), "com uma passarela pintada não deveria formar");
        helper.setBlock(painted, helper.getBlockState(painted).setValue(CatwalkBlock.DYE, DyeColor.WHITE)
                .setValue(CatwalkBlock.RAILINGS.get(helper.getAbsoluteDirection(Direction.NORTH)), true));
        helper.assertFalse(form(helper), "com uma grade a mais não deveria formar");
        helper.setBlock(painted, helper.getBlockState(painted).setValue(CatwalkBlock.RAILINGS.get(helper.getAbsoluteDirection(Direction.NORTH)), false));
        helper.assertTrue(form(helper), "a planta do livro deveria formar a estante");
        helper.assertBlockPresent(SWBlocks.SHELF.get(), ORIGIN.offset(3, 3, 1));
        helper.assertBlockPresent(SWBlocks.SHELF.get(), ORIGIN);
        helper.assertBlockPresent(net.minecraft.world.level.block.Blocks.AIR, ORIGIN.offset(1, 0, 0));
        helper.succeed();
    }

    /** O caixote vai para a vaga com o conteúdo; o nome aparece na mira; agachado e de mão vazia ele volta inteiro. */
    @GameTest(maxTicks = 20)
    public void cratesGoInAndOut(GameTestHelper helper) {
        ShelfBlockEntity shelf = shelf(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos spot = new BlockPos(1, 2, 1);
        int index = ShelfBlockEntity.crateIndex(spot);
        ItemStack crate = crateWith(new ItemStack(Items.EMERALD, 5));
        crate.set(DataComponents.CUSTOM_NAME, Component.literal("Joias"));
        click(helper, player, crate, spot);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "o caixote deveria sair da mão");
        helper.assertTrue(shelf.crate(index).is(SWItems.CRATE.get()), "o caixote deveria estar na vaga " + index);
        helper.assertTrue(shelf.contents(index).getFirst().is(Items.EMERALD), "o conteúdo deveria ir junto");
        helper.assertTrue(shelf.overlay(spot).equals(List.of(Component.literal("Joias"))), "a mira deveria mostrar o nome: " + shelf.overlay(spot));
        helper.assertTrue(shelf.overlay(new BlockPos(0, 0, 0)).isEmpty(), "no chão não há nome");
        click(helper, player, new ItemStack(SWItems.REINFORCED_CRATE.get()), spot);
        helper.assertTrue(player.getMainHandItem().is(SWItems.REINFORCED_CRATE.get()), "vaga ocupada: o reforçado fica na mão");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
        click(helper, player, ItemStack.EMPTY, spot);
        ItemStack back = player.getMainHandItem();
        helper.assertTrue(back.is(SWItems.CRATE.get()), "agachado e de mão vazia o caixote deveria voltar");
        ItemContainerContents contents = back.get(DataComponents.CONTAINER);
        helper.assertTrue(contents != null && contents.nonEmptyItemCopyStream().anyMatch(s -> s.is(Items.EMERALD) && s.getCount() == 5),
                "o caixote deveria voltar com as esmeraldas");
        helper.assertTrue(shelf.crate(index).isEmpty(), "a vaga deveria ficar livre");
        helper.succeed();
    }

    /**
     * A tela do andar mostra as casas só dos caixotes que há, na fileira clicada; o botão troca para a de trás. Uma
     * caixa de shulker também entra.
     */
    @GameTest(maxTicks = 20)
    public void floorMenuShowsTheRow(GameTestHelper helper) {
        ShelfBlockEntity shelf = shelf(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        click(helper, player, crateWith(new ItemStack(Items.DIAMOND)), new BlockPos(1, 2, 1));
        click(helper, player, new ItemStack(Items.SHULKER_BOX), new BlockPos(1, 2, 0));
        helper.assertFalse(shelf.crate(ShelfBlockEntity.crateIndex(new BlockPos(1, 2, 0))).isEmpty(), "a caixa de shulker deveria entrar");
        click(helper, player, new ItemStack(Items.STICK), new BlockPos(1, 2, 1));
        if (!(player.containerMenu instanceof ShelfMenu menu)) {
            helper.fail("clicar com outra coisa deveria abrir a tela do andar");
            return;
        }
        // fileira de trás para a frente: vagas 9, 11, 13 e 15; o caixote em (1, 2, 1) é a segunda (casas 54 em diante)
        helper.assertTrue(menu.slots.get(54).isActive() && menu.slots.get(54).getItem().is(Items.DIAMOND), "a casa do caixote deveria mostrar o diamante");
        helper.assertFalse(menu.slots.get(0).isActive(), "a vaga sem caixote não tem casas");
        helper.assertFalse(menu.slots.get(55).isActive(), "a fileira de trás fica escondida");
        menu.clickMenuButton(player, ShelfMenu.SWAP_BUTTON);
        helper.assertFalse(menu.slots.get(54).isActive(), "trocando de lado, a da frente some");
        helper.assertTrue(menu.slots.get(55).isActive(), "e aparece a caixa de shulker de trás");
        helper.succeed();
    }

    /** Pela frente, os dois caixotes da fileira a partir do encostado; por cima, a coluna; pelo lado, a fileira de quatro. */
    @GameTest(maxTicks = 20)
    public void pipesFillTheLine(GameTestHelper helper) {
        ShelfBlockEntity shelf = shelf(helper);
        for (BlockPos spot : new BlockPos[]{new BlockPos(1, 1, 1), new BlockPos(1, 1, 0), new BlockPos(2, 1, 0), new BlockPos(3, 2, 1)}) {
            shelf.put(ShelfBlockEntity.crateIndex(spot), new ItemStack(SWItems.CRATE.get()));
        }
        insert(helper, new BlockPos(1, 1, 1), Direction.SOUTH, Items.COBBLESTONE);
        helper.assertTrue(shelf.contents(ShelfBlockEntity.crateIndex(new BlockPos(1, 1, 1))).getFirst().is(Items.COBBLESTONE),
                "pela frente, o caixote da frente primeiro");
        insert(helper, new BlockPos(2, 3, 0), Direction.UP, Items.DIRT);
        helper.assertTrue(shelf.contents(ShelfBlockEntity.crateIndex(new BlockPos(2, 1, 0))).getFirst().is(Items.DIRT),
                "por cima, desce até o único caixote da coluna");
        insert(helper, new BlockPos(0, 2, 1), Direction.WEST, Items.SAND);
        helper.assertTrue(shelf.contents(ShelfBlockEntity.crateIndex(new BlockPos(3, 2, 1))).getFirst().is(Items.SAND),
                "pelo lado, atravessa a fileira até o caixote que há");
        Storage<ItemVariant> middle = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ORIGIN.offset(1, 2, 1)),
                helper.getAbsoluteDirection(Direction.EAST));
        helper.assertTrue(middle == null, "no meio da fileira não há boca");
        helper.assertTrue(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ORIGIN.offset(1, 2, 0)), Direction.UP) == null,
                "por cima, só no último andar");
        helper.assertTrue(ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ORIGIN), helper.getAbsoluteDirection(Direction.WEST)) == null,
                "as pernas não têm boca");
        helper.succeed();
    }

    private static void insert(GameTestHelper helper, BlockPos local, Direction templateSide, net.minecraft.world.item.Item item) {
        Direction side = templateSide.getAxis().isVertical() ? templateSide : helper.getAbsoluteDirection(templateSide);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(ORIGIN.offset(local)), side);
        if (storage == null) {
            helper.fail("deveria haver boca em " + local + " pelo " + templateSide);
            return;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(item), 10, transaction);
            transaction.commit();
            helper.assertTrue(inserted == 10, "deveriam entrar 10, entraram " + inserted);
        }
    }

    /** Quebrar uma parte desmonta a estante: as passarelas voltam com a grade, e os caixotes caem com o conteúdo. */
    @GameTest(maxTicks = 20)
    public void breakingDropsCrates(GameTestHelper helper) {
        ShelfBlockEntity shelf = shelf(helper);
        shelf.put(ShelfBlockEntity.crateIndex(new BlockPos(2, 3, 1)), crateWith(new ItemStack(Items.GOLD_INGOT, 3)));
        helper.getLevel().destroyBlock(helper.absolutePos(ORIGIN.offset(1, 1, 1)), false);
        BlockState restored = helper.getBlockState(ORIGIN.offset(0, 2, 0));
        helper.assertTrue(restored.is(SWBlocks.STEEL_CATWALK.get()) && restored.getValue(CatwalkBlock.RAILINGS.get(helper.getAbsoluteDirection(Direction.WEST))),
                "a passarela da ponta deveria voltar com a grade para fora: " + restored);
        helper.assertBlockPresent(SWBlocks.STEEL_FENCE.get(), ORIGIN);
        AABB box = new AABB(helper.absolutePos(ORIGIN)).inflate(4);
        boolean dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream().map(ItemEntity::getItem)
                .anyMatch(stack -> stack.is(SWItems.CRATE.get()) && stack.get(DataComponents.CONTAINER) != null
                        && stack.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().anyMatch(s -> s.is(Items.GOLD_INGOT)));
        helper.assertTrue(dropped, "o caixote deveria cair com o ouro dentro");
        helper.succeed();
    }
}
