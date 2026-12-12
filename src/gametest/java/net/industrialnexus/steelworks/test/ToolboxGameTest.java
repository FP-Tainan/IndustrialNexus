package net.industrialnexus.steelworks.test;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.registry.IC2Items;
import net.industrialnexus.steelworks.block.ToolboxBlock;
import net.industrialnexus.steelworks.block.entity.ToolboxBlockEntity;
import net.industrialnexus.steelworks.item.ToolboxItem;
import net.industrialnexus.steelworks.item.tool.ToolContents;
import net.industrialnexus.steelworks.menu.ToolboxMenu;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.BundleTooltip;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8n do Steelworks: a caixa de ferramentas do engenheiro. Cada grupo de casas aceita o seu (comida, ferramentas,
 * fiação, qualquer coisa); o botão direito com uma pilha em cima dela guarda no primeiro grupo que aceita; aberta da
 * mão, escreve no item e a casa dela fica travada; agachado, vira bloco e volta para a mão com tudo dentro; quebrada,
 * volta inteira; a explosão não espalha o conteúdo; e o funil não mexe nela.
 */
public class ToolboxGameTest {
    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** Jogador de mentira que gasta o que põe, com a caixa na mão e olhando para o sul. */
    private static ServerPlayer holding(GameTestHelper helper, ItemStack toolbox) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        player.getInventory().setSelectedSlot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, toolbox);
        return player;
    }

    private static List<ItemEntity> drops(GameTestHelper helper, Vec3 around, double radius) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(around, around).inflate(radius), ItemEntity::isAlive);
    }

    /** Uma caixa com 5 terras na primeira casa de qualquer coisa e um nome. */
    private static ItemStack filled() {
        ItemStack toolbox = new ItemStack(SWItems.TOOLBOX.get());
        ToolContents.set(toolbox, 16, new ItemStack(Items.DIRT, 5));
        toolbox.set(DataComponents.CUSTOM_NAME, Component.literal("Caixa do Zé"));
        return toolbox;
    }

    /** As casas de cada grupo: o que cabe e o que não cabe. */
    @GameTest(maxTicks = 20)
    public void eachGroupTakesItsOwn(GameTestHelper helper) {
        record Case(Item item, int slot, boolean fits) {}
        List<Case> cases = List.of(
                new Case(Items.BREAD, 0, true), new Case(Items.BREAD, 3, false), new Case(Items.GOLDEN_CARROT, 2, true),
                new Case(Items.IRON_PICKAXE, 3, true), new Case(Items.IRON_PICKAXE, 0, false), new Case(Items.WOODEN_HOE, 9, true),
                new Case(Items.SHEARS, 5, true), new Case(Items.DIAMOND_SWORD, 4, true), new Case(Items.BOW, 6, true),
                new Case(Items.SHIELD, 7, true), new Case(Items.SPYGLASS, 8, true), new Case(Items.BUCKET, 3, true),
                new Case(Items.WATER_BUCKET, 3, false), new Case(CEItems.HAMMER.get(), 9, true), new Case(IC2Items.GUIDE_BOOK.get(), 3, true),
                new Case(SWItems.RAILGUN.get(), 3, true), new Case(SWItems.MINING_DRILL.get(), 3, true),
                new Case(item("industrialnexus:wire_coil_copper"), 10, true), new Case(item("industrialnexus:connector_lv"), 15, true),
                new Case(item("industrialnexus:wire_coil_copper"), 3, false), new Case(Items.STONE, 10, false),
                new Case(Items.STONE, 16, true), new Case(Items.STONE, 3, false), new Case(Items.IRON_PICKAXE, 22, true),
                new Case(Items.SHULKER_BOX, 16, false), new Case(SWItems.TOOLBOX.get(), 16, false), new Case(SWItems.CRATE.get(), 16, false),
                new Case(SWItems.REINFORCED_CRATE.get(), 16, false), new Case(SWItems.MINECART_WOODEN_CRATE.get(), 16, false),
                new Case(SWItems.MINECART_WOODEN_BARREL.get(), 16, true));
        for (Case c : cases) {
            helper.assertValueEqual(ToolboxItem.canInsert(new ItemStack(c.item()), c.slot()), c.fits(),
                    BuiltInRegistries.ITEM.getKey(c.item()) + " na casa " + c.slot());
        }
        helper.assertValueEqual(ToolboxItem.Category.of(2), ToolboxItem.Category.FOOD, "a casa 2 é de comida");
        helper.assertValueEqual(ToolboxItem.Category.of(9), ToolboxItem.Category.TOOL, "a casa 9 é de ferramenta");
        helper.assertValueEqual(ToolboxItem.Category.of(15), ToolboxItem.Category.WIRING, "a casa 15 é de fiação");
        helper.assertValueEqual(ToolboxItem.Category.of(16), ToolboxItem.Category.ANY, "a casa 16 é de qualquer coisa");
        helper.succeed();
    }

    /**
     * O botão direito com uma pilha em cima da caixa guarda no primeiro grupo que aceita: a comida enche as três casas
     * dela e para (não passa para as de qualquer coisa); a picareta vai para as ferramentas; a pedra, para qualquer
     * coisa; o botão esquerdo não guarda nada.
     */
    @GameTest(maxTicks = 20)
    public void rightClickStoresInTheFirstGroup(GameTestHelper helper) {
        ItemStack toolbox = new ItemStack(SWItems.TOOLBOX.get());
        ServerPlayer player = holding(helper, ItemStack.EMPTY);
        player.getInventory().setItem(9, toolbox);
        Slot slot = player.inventoryMenu.getSlot(9);
        helper.assertTrue(slot.getItem() == toolbox, "a casa 9 do inventário é a da caixa");
        ItemStack[] carried = {ItemStack.EMPTY};
        SlotAccess access = SlotAccess.of(() -> carried[0], stack -> carried[0] = stack);

        ItemStack beef = new ItemStack(Items.COOKED_BEEF, 64);
        helper.assertFalse(toolbox.getItem().overrideOtherStackedOnMe(toolbox, beef, slot, ClickAction.PRIMARY, player, access),
                "o botão esquerdo não guarda");
        for (int i = 0; i < 3; i++) {
            beef = new ItemStack(Items.COOKED_BEEF, 64);
            helper.assertTrue(toolbox.getItem().overrideOtherStackedOnMe(toolbox, beef, slot, ClickAction.SECONDARY, player, access), "o direito guarda");
            helper.assertTrue(beef.isEmpty(), "a carne " + i + " entrou inteira: " + beef);
        }
        beef = new ItemStack(Items.COOKED_BEEF, 64);
        toolbox.getItem().overrideOtherStackedOnMe(toolbox, beef, slot, ClickAction.SECONDARY, player, access);
        helper.assertValueEqual(beef.getCount(), 64, "com a comida cheia, a quarta carne fica na mão");
        helper.assertTrue(ToolContents.get(toolbox, 16).isEmpty(), "a comida não vai para qualquer coisa");

        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        toolbox.getItem().overrideOtherStackedOnMe(toolbox, pick, slot, ClickAction.SECONDARY, player, access);
        helper.assertTrue(pick.isEmpty() && ToolContents.get(toolbox, 3).is(Items.IRON_PICKAXE), "a picareta vai para a primeira ferramenta");
        ItemStack stone = new ItemStack(Items.STONE, 40);
        toolbox.getItem().overrideOtherStackedOnMe(toolbox, stone, slot, ClickAction.SECONDARY, player, access);
        helper.assertTrue(stone.isEmpty() && ToolContents.get(toolbox, 16).getCount() == 40, "a pedra vai para qualquer coisa");
        ItemStack more = new ItemStack(Items.STONE, 40);
        toolbox.getItem().overrideOtherStackedOnMe(toolbox, more, slot, ClickAction.SECONDARY, player, access);
        helper.assertTrue(more.isEmpty() && ToolContents.get(toolbox, 16).getCount() == 64 && ToolContents.get(toolbox, 17).getCount() == 16,
                "a pedra completa a pilha e passa para a casa seguinte");
        ItemStack shulker = new ItemStack(Items.SHULKER_BOX);
        toolbox.getItem().overrideOtherStackedOnMe(toolbox, shulker, slot, ClickAction.SECONDARY, player, access);
        helper.assertValueEqual(shulker.getCount(), 1, "a caixa de shulker não entra");

        Optional<TooltipComponent> image = toolbox.getTooltipImage();
        helper.assertTrue(image.isPresent() && image.get() instanceof BundleTooltip bundle && bundle.contents().size() == 6,
                "a dica mostra as seis pilhas como numa bolsa: " + image);
        helper.assertTrue(new ItemStack(SWItems.TOOLBOX.get()).getTooltipImage().isEmpty(), "vazia, sem dica de bolsa");
        helper.succeed();
    }

    /**
     * Aberta da mão: as casas são as do item, o que entra vai para o item, o clique rápido acha o grupo, e a casa da
     * caixa na barra fica presa (nem pela tecla de número). Sem a caixa na mão, a tela fecha.
     */
    @GameTest(maxTicks = 20)
    public void theHandMenuWritesIntoTheItem(GameTestHelper helper) {
        ServerPlayer player = holding(helper, filled());
        ToolboxMenu menu = new ToolboxMenu(7, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        helper.assertTrue(menu.getSlot(16).getItem().is(Items.DIRT) && menu.getSlot(16).getItem().getCount() == 5, "a terra do item aparece na casa");

        player.getInventory().setItem(9, new ItemStack(Items.BREAD, 10));
        player.getInventory().setItem(10, new ItemStack(Items.IRON_AXE));
        menu.quickMoveStack(player, ToolboxItem.SLOT_COUNT);
        menu.quickMoveStack(player, ToolboxItem.SLOT_COUNT + 1);
        ItemStack hand = player.getMainHandItem();
        helper.assertTrue(ToolContents.get(hand, 0).is(Items.BREAD) && ToolContents.get(hand, 0).getCount() == 10, "o pão foi para a comida, no item");
        helper.assertTrue(ToolContents.get(hand, 3).is(Items.IRON_AXE), "o machado foi para as ferramentas, no item");
        menu.quickMoveStack(player, 16);
        helper.assertTrue(ToolContents.get(player.getMainHandItem(), 16).isEmpty(), "a terra saiu do item");
        helper.assertTrue(player.getInventory().contains(new ItemStack(Items.DIRT)), "a terra foi para o inventário");

        helper.assertValueEqual(menu.blockedSlot(), ToolboxItem.SLOT_COUNT + 27, "a casa presa é a da caixa na barra");
        menu.clicked(menu.blockedSlot(), 0, ContainerInput.PICKUP, player);
        helper.assertTrue(player.getMainHandItem().is(SWItems.TOOLBOX.get()) && menu.getCarried().isEmpty(), "a caixa fica na mão");
        menu.clicked(16, 0, ContainerInput.SWAP, player);
        helper.assertTrue(player.getMainHandItem().is(SWItems.TOOLBOX.get()), "a tecla da barra não troca a caixa");
        helper.assertTrue(menu.stillValid(player), "com a caixa na mão, a tela fica aberta");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        helper.assertFalse(menu.stillValid(player), "sem a caixa na mão, a tela fecha");
        helper.succeed();
    }

    /**
     * Agachado, num bloco: a caixa vira bloco em cima, de frente para o jogador, com o nome e o conteúdo, e sai da mão.
     * De mão vazia e agachado, ela volta aos pés dele inteira; o bloco do meio do mouse também é a caixa inteira.
     */
    @GameTest(maxTicks = 20)
    public void sneakingPlacesAndPicksUp(GameTestHelper helper) {
        BlockPos floor = new BlockPos(2, 1, 2), above = floor.above();
        helper.setBlock(floor, Blocks.STONE);
        ServerPlayer player = holding(helper, filled());
        player.setShiftKeyDown(true);
        BlockPos absFloor = helper.absolutePos(floor);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absFloor).add(0, 0.5, 0), Direction.UP, absFloor, false));
        helper.assertBlockPresent(SWBlocks.TOOLBOX_BLOCK.get(), above);
        BlockState state = helper.getBlockState(above);
        helper.assertValueEqual(state.getValue(ToolboxBlock.FACING), player.getDirection().getOpposite(), "a caixa olha para quem a pôs");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a caixa saiu da mão");
        ToolboxBlockEntity entity = helper.getBlockEntity(above, ToolboxBlockEntity.class);
        helper.assertTrue(entity.container().getItem(16).is(Items.DIRT) && entity.container().getItem(16).getCount() == 5, "a terra foi junto");
        helper.assertValueEqual(entity.getDisplayName().getString(), "Caixa do Zé", "o nome foi junto");

        BlockPos absAbove = helper.absolutePos(above);
        ItemStack picked = state.getCloneItemStack(helper.getLevel(), absAbove, false);
        helper.assertTrue(picked.is(SWItems.TOOLBOX.get()) && ToolContents.get(picked, 16).getCount() == 5, "o meio do mouse dá a caixa cheia: " + picked);

        player.gameMode.useItemOn(player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absAbove), Direction.UP, absAbove, false));
        helper.assertBlockNotPresent(SWBlocks.TOOLBOX_BLOCK.get(), above);
        List<ItemEntity> taken = drops(helper, player.position(), 0.5);
        helper.assertTrue(taken.size() == 1, "uma caixa aos pés do jogador: " + taken);
        ItemStack back = taken.getFirst().getItem();
        helper.assertTrue(back.is(SWItems.TOOLBOX.get()) && ToolContents.get(back, 16).getCount() == 5
                && "Caixa do Zé".equals(back.getHoverName().getString()), "a caixa voltou com a terra e o nome: " + back);
        helper.assertTrue(drops(helper, Vec3.atCenterOf(absAbove), 1.5).stream().noneMatch(e -> e.getItem().is(Items.DIRT)), "a terra não se espalhou");
        helper.succeed();
    }

    /** Quebrada, a caixa cai inteira (conteúdo, nome e encantamentos) e nada do que tinha dentro se espalha. */
    @GameTest(maxTicks = 20)
    public void breakingKeepsEverything(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, SWBlocks.TOOLBOX_BLOCK.get());
        ItemStack source = filled();
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 2);
        source.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
        helper.getBlockEntity(pos, ToolboxBlockEntity.class).placedFrom(source);
        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().destroyBlock(abs, true);
        List<ItemEntity> dropped = drops(helper, Vec3.atCenterOf(abs), 1.5);
        helper.assertTrue(dropped.size() == 1, "cai uma coisa só: " + dropped);
        ItemStack box = dropped.getFirst().getItem();
        helper.assertTrue(box.is(SWItems.TOOLBOX.get()), "cai a caixa: " + box);
        helper.assertTrue(ToolContents.get(box, 16).is(Items.DIRT) && ToolContents.get(box, 16).getCount() == 5, "com a terra dentro");
        helper.assertValueEqual(box.getHoverName().getString(), "Caixa do Zé", "com o nome");
        helper.assertValueEqual(box.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).size(), 1, "com o encantamento");
        helper.assertTrue(box.has(SWComponents.TOOL_CONTENTS.get()), "o conteúdo vai no componente da caixa");
        helper.succeed();
    }

    /**
     * A explosão que pega a caixa não espalha o conteúdo: ou a caixa cai inteira, ou some com tudo dentro ({@code tile_drop}
     * sem {@code drop_inv}, como no IE). A caixa aguenta quase toda explosão de TNT (resistência 15), então a prova
     * entrega o golpe direto ao bloco, como a explosão faz com os blocos que ela pega.
     */
    @GameTest(maxTicks = 20)
    public void explosionDoesNotSpill(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, SWBlocks.TOOLBOX_BLOCK.get());
        ItemStack source = new ItemStack(SWItems.TOOLBOX.get());
        ToolContents.set(source, 16, new ItemStack(Items.DIAMOND, 7));
        helper.getBlockEntity(pos, ToolboxBlockEntity.class).placedFrom(source);
        Vec3 center = helper.absoluteVec(new Vec3(2.5, 2.5, 2.5));
        BlockPos abs = helper.absolutePos(pos);
        net.minecraft.server.level.ServerLevel level = helper.getLevel();
        net.minecraft.world.level.ServerExplosion explosion = new net.minecraft.world.level.ServerExplosion(level, null, null, null, center, 3.0F, false,
                net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY);
        level.getBlockState(abs).onExplosionHit(level, abs, explosion, (stack, at) -> net.minecraft.world.level.block.Block.popResource(level, at, stack));
        helper.runAtTickTime(2, () -> {
            helper.assertBlockNotPresent(SWBlocks.TOOLBOX_BLOCK.get(), pos);
            List<ItemEntity> dropped = drops(helper, center, 3.0);
            helper.assertTrue(dropped.stream().noneMatch(e -> e.getItem().is(Items.DIAMOND)), "os diamantes não se espalham: " + dropped);
            helper.assertTrue(dropped.stream().filter(e -> e.getItem().is(SWItems.TOOLBOX.get()))
                    .allMatch(e -> ToolContents.get(e.getItem(), 16).getCount() == 7), "se a caixa caiu, caiu com os diamantes: " + dropped);
            helper.succeed();
        });
    }

    /**
     * Posta, a tela é a das casas do bloco, com os mesmos grupos, e fecha quando a caixa some. O funil em cima não põe
     * nada nela (o IE não a liga a funis).
     */
    @GameTest(maxTicks = 40)
    public void theBlockMenuAndNoHopper(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, SWBlocks.TOOLBOX_BLOCK.get());
        ToolboxBlockEntity entity = helper.getBlockEntity(pos, ToolboxBlockEntity.class);
        ServerPlayer player = holding(helper, ItemStack.EMPTY);
        Vec3 near = helper.absoluteVec(new Vec3(2.5, 2.0, 1.0));
        player.snapTo(near.x, near.y, near.z, 0.0F, 0.0F);
        ToolboxMenu menu = new ToolboxMenu(8, player.getInventory(), entity);
        player.getInventory().setItem(9, new ItemStack(Items.APPLE, 3));
        menu.quickMoveStack(player, ToolboxItem.SLOT_COUNT);
        helper.assertTrue(entity.container().getItem(0).is(Items.APPLE), "a maçã foi para a comida do bloco");
        helper.assertValueEqual(menu.blockedSlot(), -1, "no bloco nada fica preso");
        helper.assertTrue(menu.stillValid(player), "perto da caixa, a tela fica aberta");

        helper.setBlock(pos.above(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.DOWN));
        helper.getBlockEntity(pos.above(), HopperBlockEntity.class).setItem(0, new ItemStack(Items.STONE, 5));
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(entity.container().getItem(16).isEmpty() && entity.container().getItem(1).isEmpty(), "o funil não pôs nada na caixa");
            helper.assertValueEqual(helper.getBlockEntity(pos.above(), HopperBlockEntity.class).getItem(0).getCount(), 5, "a pedra ficou no funil");
            helper.setBlock(pos, Blocks.AIR);
            helper.assertFalse(menu.stillValid(player), "sem a caixa, a tela fecha");
            helper.succeed();
        });
    }
}
