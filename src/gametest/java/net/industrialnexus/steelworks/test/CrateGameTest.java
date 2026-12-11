package net.industrialnexus.steelworks.test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.CrateBlockEntity;
import net.industrialnexus.steelworks.menu.CrateMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 7ab do Steelworks: os caixotes. Aberto, quebrado espalha o conteúdo; seis marteladas agachado (meio segundo
 * entre elas) o lacram, e lacrado ele não abre e vai inteiro no item, que devolve tudo ao ser posto. O nome vem da tela;
 * caixas de shulker não entram; o funil enche; o reforçado aguenta a explosão que desfaz o comum; e a receita do
 * reforçado, girada ou não, leva o conteúdo do caixote do meio.
 */
public class CrateGameTest {
    private static CrateBlockEntity crate(GameTestHelper helper, BlockPos pos, boolean reinforced) {
        helper.setBlock(pos, (reinforced ? SWBlocks.REINFORCED_CRATE : SWBlocks.CRATE).get());
        return helper.getBlockEntity(pos, CrateBlockEntity.class);
    }

    private static List<ItemStack> drops(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(1.5)).stream().map(ItemEntity::getItem).toList();
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** Aberto, o caixote quebrado solta o que tinha dentro e sai vazio. */
    @GameTest
    public void openCrateSpillsContents(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        CrateBlockEntity crate = crate(helper, pos, false);
        crate.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        crate.setItem(26, new ItemStack(Items.COBBLESTONE, 3));
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        List<ItemStack> drops = drops(helper, pos);
        helper.assertTrue(count(drops, Items.IRON_INGOT) == 5 && count(drops, Items.COBBLESTONE) == 3, "o conteúdo deveria cair no chão: " + drops);
        ItemStack item = drops.stream().filter(s -> s.is(SWItems.CRATE.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertFalse(item.isEmpty(), "o caixote deveria cair como item: " + drops);
        helper.assertFalse(item.has(DataComponents.CONTAINER), "aberto, o item não deveria levar o conteúdo");
        helper.succeed();
    }

    /**
     * Seis marteladas agachado lacram; a segunda logo em seguida não conta (meio segundo de espera). Lacrado, não abre;
     * quebrado, vai inteiro no item, e posto de novo devolve o conteúdo, aberto.
     */
    @GameTest(maxTicks = 120)
    public void hammerSealsAndKeepsContents(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        CrateBlockEntity crate = crate(helper, pos, false);
        crate.setItem(4, new ItemStack(Items.DIAMOND, 7));
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setShiftKeyDown(true);
        ItemStack hammer = new ItemStack(CEItems.HAMMER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        BlockPos abs = helper.absolutePos(pos);
        Runnable hit = () -> player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        hit.run();
        for (int t = 0; t < 5; t++) player.getCooldowns().tick();
        hit.run();
        helper.assertTrue(crate.sealingProgress() == 1, "a martelada logo depois da outra não deveria contar: " + crate.sealingProgress());
        // o jogador de mentira não tem a batida dele rodando: o relógio do martelo anda aqui, onze batidas por vez
        for (int i = 1; i < CrateBlockEntity.HITS_TO_SEAL; i++) {
            helper.runAtTickTime(11 * i, () -> {
                for (int t = 0; t < 11; t++) player.getCooldowns().tick();
                hit.run();
            });
        }
        helper.runAtTickTime(11 * CrateBlockEntity.HITS_TO_SEAL + 2, () -> {
            helper.assertTrue(crate.isSealed(), "seis marteladas deveriam lacrar: " + crate.sealingProgress());
            helper.assertFalse(crate.canOpen(player), "lacrado, o caixote não deveria abrir");
            helper.getLevel().destroyBlock(abs, true);
            List<ItemStack> drops = drops(helper, pos);
            helper.assertTrue(count(drops, Items.DIAMOND) == 0, "lacrado, nada deveria cair solto: " + drops);
            ItemStack item = drops.stream().filter(s -> s.is(SWItems.CRATE.get())).findFirst()
                    .orElseThrow(() -> helper.assertionException("o caixote lacrado deveria cair como item: " + drops));
            ItemContainerContents contents = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
            helper.assertTrue(contents.nonEmptyItemCopyStream().anyMatch(s -> s.is(Items.DIAMOND) && s.getCount() == 7),
                    "o item deveria levar os diamantes: " + contents);
            // posto de novo: o conteúdo volta, e o caixote volta aberto
            helper.setBlock(pos, SWBlocks.CRATE.get());
            CrateBlockEntity placed = helper.getBlockEntity(pos, CrateBlockEntity.class);
            placed.applyComponentsFromItemStack(item);
            helper.assertTrue(placed.getItem(4).is(Items.DIAMOND) && placed.getItem(4).getCount() == 7, "o conteúdo deveria voltar: " + placed.getItem(4));
            helper.assertFalse(placed.isSealed(), "posto de novo, o caixote deveria estar aberto");
            helper.succeed();
        });
    }

    /** O nome escrito na tela fica no caixote e no item; em branco, volta o nome do bloco. Caixas de shulker não entram. */
    @GameTest
    public void nameAndFilter(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        CrateBlockEntity crate = crate(helper, pos, true);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        CrateMenu menu = new CrateMenu(1, player.getInventory(), crate);
        menu.rename("Minérios");
        helper.assertTrue(crate.customName() != null && crate.customName().getString().equals("Minérios"), "o nome deveria ficar: " + crate.customName());
        helper.assertFalse(crate.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX)), "caixa de shulker não deveria entrar");
        helper.assertTrue(crate.canPlaceItem(0, new ItemStack(Items.CHEST)), "um baú deveria entrar");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.SHULKER_BOX)), "nem pela tela");
        helper.getLevel().destroyBlock(helper.absolutePos(pos), true);
        ItemStack item = drops(helper, pos).stream().filter(s -> s.is(SWItems.REINFORCED_CRATE.get())).findFirst()
                .orElseThrow(() -> helper.assertionException("o caixote reforçado deveria cair"));
        helper.assertTrue(item.getHoverName().getString().equals("Minérios"), "o item deveria levar o nome: " + item.getHoverName().getString());
        CrateBlockEntity other = crate(helper, new BlockPos(3, 1, 1), false);
        other.rename("x");
        other.rename("  ");
        helper.assertTrue(other.customName() == null, "em branco, o nome deveria sumir");
        helper.succeed();
    }

    /** O funil enche o caixote, e o comparador lê o quanto está cheio. */
    @GameTest(maxTicks = 40)
    public void hopperAndComparator(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        CrateBlockEntity crate = crate(helper, pos, false);
        helper.setBlock(pos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.getBlockEntity(pos.above(), net.minecraft.world.level.block.entity.HopperBlockEntity.class).setItem(0, new ItemStack(Items.IRON_INGOT, 2));
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(crate.getItem(0).is(Items.IRON_INGOT) && crate.getItem(0).getCount() == 2, "o funil deveria pôr o ferro: " + crate.getItem(0));
            for (int i = 0; i < 14; i++) crate.setItem(i, new ItemStack(Items.STONE, 64));
            Level level = helper.getLevel();
            int signal = level.getBlockState(helper.absolutePos(pos)).getAnalogOutputSignal(level, helper.absolutePos(pos), Direction.NORTH);
            helper.assertTrue(signal == 8, "14 de 27 pilhas cheias deveriam dar 8 no comparador: " + signal);
            helper.succeed();
        });
    }

    /** Uma explosão desfaz o caixote comum (o conteúdo cai) e não faz nada ao reforçado. */
    @GameTest(maxTicks = 20)
    public void reinforcedSurvivesExplosion(GameTestHelper helper) {
        BlockPos plain = new BlockPos(1, 1, 2), reinforced = new BlockPos(3, 1, 2);
        crate(helper, plain, false).setItem(0, new ItemStack(Items.GOLD_INGOT, 4));
        crate(helper, reinforced, true).setItem(0, new ItemStack(Items.EMERALD, 2));
        Vec3 center = helper.absoluteVec(new Vec3(2.5, 1.5, 2.5));
        helper.getLevel().explode(null, center.x, center.y, center.z, 3.0F, Level.ExplosionInteraction.TNT);
        helper.runAtTickTime(2, () -> {
            helper.assertBlockNotPresent(SWBlocks.CRATE.get(), plain);
            helper.assertBlockPresent(SWBlocks.REINFORCED_CRATE.get(), reinforced);
            helper.assertTrue(count(drops(helper, plain), Items.GOLD_INGOT) == 4, "o ouro do caixote comum deveria cair: " + drops(helper, plain));
            helper.assertTrue(helper.getBlockEntity(reinforced, CrateBlockEntity.class).getItem(0).is(Items.EMERALD), "o reforçado deveria guardar tudo");
            helper.succeed();
        });
    }

    private static Item first(String tag) {
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(tag)))) return holder.value();
        throw new IllegalStateException("etiqueta vazia: " + tag);
    }

    /** O caixote reforçado sai do caixote com chapas, varas e madeira tratada, girado ou não, e leva o conteúdo dele. */
    @GameTest
    public void reinforcedRecipeCopiesContents(GameTestHelper helper) {
        ItemStack sealed = new ItemStack(SWItems.CRATE.get());
        sealed.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.REDSTONE, 9))));
        Item wood = first("industrialnexus:treated_wood"), plate = first("c:plates/steel"), rod = first("c:rods/steel");
        for (boolean turned : new boolean[]{false, true}) {
            List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
            for (int i : new int[]{0, 2, 6, 8}) grid.set(i, new ItemStack(wood));
            for (int i : turned ? new int[]{3, 5} : new int[]{1, 7}) grid.set(i, new ItemStack(plate));
            for (int i : turned ? new int[]{1, 7} : new int[]{3, 5}) grid.set(i, new ItemStack(rod));
            grid.set(4, sealed.copy());
            CraftingInput input = CraftingInput.of(3, 3, grid);
            ItemStack result = helper.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                    .map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
            helper.assertTrue(result.is(SWItems.REINFORCED_CRATE.get()), (turned ? "girada, " : "") + "a receita deveria dar o caixote reforçado: " + result);
            helper.assertTrue(result.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemCopyStream()
                    .anyMatch(s -> s.is(Items.REDSTONE) && s.getCount() == 9), "o reforçado deveria levar o conteúdo do caixote");
            helper.assertTrue(result.getHoverName().getString().equals(new ItemStack(SWItems.REINFORCED_CRATE.get()).getHoverName().getString()),
                    "o reforçado deveria manter o próprio nome: " + result.getHoverName().getString());
        }
        helper.succeed();
    }
}
