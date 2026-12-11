package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.logic.ShelfCrates;
import net.industrialnexus.steelworks.menu.ShelfMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Tela da estante ({@code ShelfScreen} do IE): até quatro caixotes, dois em cima e dois embaixo, cada um com o fundo
 * dele (o da caixa de shulker tingido da cor dela) e o nome; o inventário no meio de baixo e, ao lado, o botão de trocar
 * para a fileira de trás.
 */
public class ShelfScreen extends SWScreen<ShelfMenu> {
    private static final int LABEL_COLOR = 0xFFF78034;
    private static final Identifier SWAP = Steelworks.id("textures/gui/steelworks/sprites/shelf/swap.png");
    private static final int SWAP_X = ShelfMenu.INVENTORY_X + 176 + 2, SWAP_Y = ShelfMenu.INVENTORY_Y;

    public ShelfScreen(ShelfMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "shelf", 352, ShelfMenu.INVENTORY_Y + 94);
        this.titleLabelY = 3;
        this.inventoryLabelY = ShelfMenu.INVENTORY_Y + 3;
    }

    /** {@code drawBackgroundTexture}: o fundo de cada caixote presente e o do inventário. */
    @Override
    protected void extractTexture(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < 4; i++) {
            ItemStack crate = this.menu.shownCrate(i);
            ShelfCrates.Variant variant = crate.isEmpty() ? null : ShelfCrates.of(crate.getItem());
            if (variant == null) continue;
            int x = this.leftPos + i % 2 * ShelfMenu.CRATE_WIDTH, y = this.topPos + i / 2 * ShelfMenu.CRATE_HEIGHT;
            int v = 94 + variant.screenOffset();
            if (variant.color() != -1) {
                graphics.blit(GuiPipeline.TEXTURED, this.texture, x, y, 0, v, ShelfMenu.CRATE_WIDTH, ShelfMenu.CRATE_HEIGHT,
                        ShelfMenu.CRATE_WIDTH, ShelfMenu.CRATE_HEIGHT, 256, 256, 0xFF000000 | variant.color());
            } else {
                graphics.blit(GuiPipeline.TEXTURED, this.texture, x, y, 0, v, ShelfMenu.CRATE_WIDTH, ShelfMenu.CRATE_HEIGHT, 256, 256);
            }
        }
        blit(graphics, this.texture, ShelfMenu.INVENTORY_X, ShelfMenu.INVENTORY_Y, 0, 0, 176, 94, 256, 256);
        graphics.blit(GuiPipeline.TEXTURED, SWAP, this.leftPos + SWAP_X, this.topPos + SWAP_Y, 0, 0, 16, 16, 16, 16);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        if (overSwap(mouseX, mouseY) && this.menu.getCarried().isEmpty()) {
            graphics.setComponentTooltipForNextFrame(this.font, java.util.List.of(Component.translatable("gui.industrialnexus.steelworks.shelf.swap")),
                    mouseX, mouseY);
        }
    }

    /** Os nomes dos caixotes mostrados e o título do inventário, sem sombra, como no IE. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < 4; i++) {
            ItemStack crate = this.menu.shownCrate(i);
            if (crate.isEmpty()) continue;
            int x = i % 2 * ShelfMenu.CRATE_WIDTH, y = i / 2 * ShelfMenu.CRATE_HEIGHT;
            graphics.text(this.font, crate.getHoverName(), x + this.titleLabelX, y + this.titleLabelY, LABEL_COLOR, false);
        }
        graphics.text(this.font, this.playerInventoryTitle, ShelfMenu.INVENTORY_X + this.inventoryLabelX, this.inventoryLabelY, LABEL_COLOR, false);
    }

    private boolean overSwap(double mouseX, double mouseY) {
        int x = this.leftPos + SWAP_X, y = this.topPos + SWAP_Y;
        return mouseX >= x && mouseY >= y && mouseX < x + 16 && mouseY < y + 16;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overSwap(event.x(), event.y()) && this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            this.menu.toggleBackside();
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, ShelfMenu.SWAP_BUTTON);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
