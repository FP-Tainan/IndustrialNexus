package net.industrialnexus.steelworks.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.industrialnexus.steelworks.item.EarmuffsItem;
import net.industrialnexus.steelworks.item.FluorescentTubeItem;
import net.industrialnexus.steelworks.item.MiningDrillItem;
import net.industrialnexus.steelworks.menu.MaintenanceKitMenu;
import net.industrialnexus.steelworks.network.ToolConfigPayload;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Fatia 8m do Steelworks, segunda parte: o kit de manutenção. Ele abre com a ferramenta no espaço de cima e as casas
 * dela embaixo, como a prancheta; gasta um ao fechar quando uma ferramenta que se monta passou por ele, e só ajustar
 * o protetor ou a lâmpada não gasta nada.
 */
public class MaintenanceKitGameTest {
    /** Jogador de mentira que se gasta, com o kit na mão. */
    private static ServerPlayer holdingKit(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        player.getAbilities().invulnerable = false;
        player.getAbilities().instabuild = false;
        player.getInventory().clearContent();
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(1, 1, 1)));
        player.snapTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        player.getInventory().setSelectedSlot(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SWItems.MAINTENANCE_KIT.get()));
        return player;
    }

    /**
     * O espaço aceita o que se monta e o que se ajusta; a furadeira mostra as casas dela, a ponta entra pela casa, e o
     * kit gasta um ao fechar. A furadeira volta para o jogador; o kit na mão e a troca pela tecla ficam presos.
     */
    @GameTest(maxTicks = 20)
    public void theKitModifiesTheDrillAndWears(GameTestHelper helper) {
        ServerPlayer player = holdingKit(helper);
        MaintenanceKitMenu menu = new MaintenanceKitMenu(5, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(SWItems.MINING_DRILL.get())), "a furadeira entra no kit");
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(SWItems.EARMUFFS.get())), "o protetor entra no kit");
        helper.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(SWItems.FLUORESCENT_TUBE.get())), "a lâmpada entra no kit");
        helper.assertFalse(menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)), "pedra não entra");
        helper.assertFalse(menu.getSlot(menu.firstTool()).isActive(), "sem ferramenta, sem casas");

        menu.getSlot(0).set(new ItemStack(SWItems.MINING_DRILL.get()));
        helper.assertTrue(menu.toolMode(), "a furadeira abre as casas dela");
        helper.assertTrue(menu.getSlot(menu.firstTool()).isActive(), "a casa da ponta aparece");
        menu.getSlot(menu.firstTool()).set(new ItemStack(SWItems.DRILLHEAD_STEEL.get()));
        helper.assertTrue(MiningDrillItem.head(menu.getSlot(0).getItem()).is(SWItems.DRILLHEAD_STEEL.get()), "a ponta foi para a furadeira");

        // o kit na mão não sai do lugar, nem pela tecla da barra
        int kitSlot = menu.internalSlots() + 27;
        menu.clicked(kitSlot, 0, ContainerInput.PICKUP, player);
        helper.assertTrue(player.getMainHandItem().is(SWItems.MAINTENANCE_KIT.get()) && menu.getCarried().isEmpty(), "o kit fica na mão");
        menu.clicked(0, 0, ContainerInput.SWAP, player);
        helper.assertTrue(player.getMainHandItem().is(SWItems.MAINTENANCE_KIT.get()), "a tecla da barra não troca o kit");

        menu.removed(player);
        player.containerMenu = player.inventoryMenu;
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 1, "o kit gastou um");
        helper.assertValueEqual(player.getMainHandItem().getMaxDamage(), 50, "o kit tem 50 usos");
        ItemStack drill = player.getInventory().getItem(1);
        helper.assertTrue(drill.is(SWItems.MINING_DRILL.get()) && MiningDrillItem.head(drill).is(SWItems.DRILLHEAD_STEEL.get()),
                "a furadeira volta para o jogador com a ponta: " + drill);
        helper.succeed();
    }

    /** O protetor e a lâmpada se ajustam pela mensagem da tela, e o kit não gasta. */
    @GameTest(maxTicks = 20)
    public void configuringDoesNotWearTheKit(GameTestHelper helper) {
        ServerPlayer player = holdingKit(helper);
        MaintenanceKitMenu menu = new MaintenanceKitMenu(6, player.getInventory(), InteractionHand.MAIN_HAND);
        player.containerMenu = menu;
        menu.getSlot(0).set(new ItemStack(SWItems.EARMUFFS.get()));
        helper.assertFalse(menu.toolMode(), "o protetor não tem casas");
        new ToolConfigPayload(6, "block", false, 0.0F).apply(player);
        helper.assertFalse(EarmuffsItem.data(menu.getSlot(0).getItem()).affectedCategories().contains("block"), "blocos desmarcado pelo kit");

        ItemStack muffs = menu.getSlot(0).remove(1);
        helper.assertTrue(muffs.is(SWItems.EARMUFFS.get()), "o protetor sai do kit");
        menu.getSlot(0).set(new ItemStack(SWItems.FLUORESCENT_TUBE.get()));
        new ToolConfigPayload(6, "red", true, 0.25F).apply(player);
        new ToolConfigPayload(6, "blue", true, 0.0F).apply(player);
        FluorescentTubeItem.Colour colour = FluorescentTubeItem.colour(menu.getSlot(0).getItem());
        helper.assertTrue(Math.abs(colour.r() - 0.25F) < 1.0E-4F && colour.g() == 1.0F && colour.b() == 0.0F, "a cor da lâmpada: " + colour);

        menu.removed(player);
        player.containerMenu = player.inventoryMenu;
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), 0, "só ajustar não gasta o kit");
        helper.assertTrue(player.getInventory().contains(stack -> stack.is(SWItems.FLUORESCENT_TUBE.get())), "a lâmpada volta para o jogador");
        helper.succeed();
    }

    /** Sem o kit na mão (largado, trocado), a tela fecha. */
    @GameTest(maxTicks = 20)
    public void theKitMustStayInHand(GameTestHelper helper) {
        ServerPlayer player = holdingKit(helper);
        MaintenanceKitMenu menu = new MaintenanceKitMenu(7, player.getInventory(), InteractionHand.MAIN_HAND);
        helper.assertTrue(menu.stillValid(player), "com o kit na mão, a tela fica");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(menu.stillValid(player), "sem o kit, a tela fecha");
        helper.succeed();
    }
}
