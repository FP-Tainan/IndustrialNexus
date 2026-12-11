package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity;
import net.industrialnexus.steelworks.block.entity.ItemBatcherBlockEntity.BatchMode;
import net.industrialnexus.steelworks.menu.ItemBatcherMenu;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

import java.util.List;

/**
 * Tela do loteador de itens ({@code ItemBatcherScreen} do IE), de 176×199: o título, «Filtro» e «Espera» em cima das duas
 * linhas, uma caixinha de cor debaixo de cada casa de espera e, embaixo à esquerda, o botão do modo.
 */
public class ItemBatcherScreen extends SWScreen<ItemBatcherMenu> {
    private static final int HEIGHT = 199;
    private static final int LABEL_COLOR = 0xFFF78034, TEXT_COLOR = 0xFFE0E0E0;
    private static final Identifier MODE_ALL = Steelworks.id("textures/gui/steelworks/sprites/item_batcher/mode_all.png");
    private static final Identifier MODE_SINGLE = Steelworks.id("textures/gui/steelworks/sprites/item_batcher/mode_single.png");
    private static final Identifier CHECKBOX = Steelworks.id("textures/gui/steelworks/sprites/hud/checkbox.png");
    private static final int MODE_X = 7, MODE_Y = 92, MODE_SIZE = 18;
    private static final int COLOR_Y = 77, COLOR_SIZE = 8;

    public ItemBatcherScreen(ItemBatcherMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "item_batcher", 176, HEIGHT);
    }

    private static int colorX(int slot) {
        return 12 + slot * 18;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        BatchMode mode = this.menu.batchMode();
        blit(graphics, mode == BatchMode.ALL ? MODE_ALL : MODE_SINGLE, MODE_X, MODE_Y, 0, 0, MODE_SIZE, MODE_SIZE, MODE_SIZE, MODE_SIZE);
        if (isHovering(MODE_X, MODE_Y, MODE_SIZE, MODE_SIZE, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.item_batcher.batchmode"),
                    Component.translatable("gui.industrialnexus.steelworks.item_batcher.batchmode." + mode.name().toLowerCase(java.util.Locale.ROOT))
                            .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        }
        for (int slot = 0; slot < ItemBatcherBlockEntity.NUM_SLOTS; slot++) {
            // {@code GuiButtonDyeColor}: a caixinha e a cor por dentro
            DyeColor color = this.menu.color(slot);
            int x = this.leftPos + colorX(slot), y = this.topPos + COLOR_Y;
            blit(graphics, CHECKBOX, colorX(slot), COLOR_Y, 0, 0, COLOR_SIZE, COLOR_SIZE, COLOR_SIZE, COLOR_SIZE);
            graphics.fill(x + 2, y + 2, x + COLOR_SIZE - 2, y + COLOR_SIZE - 2, 0xFF000000 | ChannelColors.diffuse(color));
            if (isHovering(colorX(slot), COLOR_Y, COLOR_SIZE, COLOR_SIZE, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, List.of(
                        Component.translatable("gui.industrialnexus.steelworks.redstone_color"),
                        Component.translatable("color.minecraft." + color.getName()).withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
        }
    }

    /** {@code renderLabels}: o nome, «Filtro» e «Espera»; o inventário fica sem título, como no IE. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.title, 8, 6, LABEL_COLOR, true);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.item_batcher.filter"), 8, 20, TEXT_COLOR, false);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.item_batcher.buffer"), 8, 49, TEXT_COLOR, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            if (isHovering(MODE_X, MODE_Y, MODE_SIZE, MODE_SIZE, event.x(), event.y())) return press(ItemBatcherMenu.BUTTON_MODE);
            for (int slot = 0; slot < ItemBatcherBlockEntity.NUM_SLOTS; slot++) {
                if (isHovering(colorX(slot), COLOR_Y, COLOR_SIZE, COLOR_SIZE, event.x(), event.y())) return press(ItemBatcherMenu.BUTTON_COLOR + slot);
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean press(int button) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        return true;
    }
}
