package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ArcFurnaceBlockEntity;
import net.industrialnexus.steelworks.menu.ArcFurnaceMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;

import java.util.List;

/**
 * Tela do forno a arco ({@code ArcFurnaceScreen} do IE): ao lado de cada entrada com processo, a barrinha do quanto ele
 * andou; o botão que espalha as pilhas pelas entradas vazias e a barra de energia. Desvio: no IE a dica do item da
 * entrada leva a porcentagem; no 26.4 a dica é do widget da casa, e ela ficou de fora.
 */
public class ArcFurnaceScreen extends SWScreen<ArcFurnaceMenu> {
    private static final Identifier PROGRESS = Steelworks.id("textures/gui/steelworks/sprites/arc_furnace/progress.png");
    private static final Identifier DISTRIBUTE = Steelworks.id("textures/gui/steelworks/sprites/arc_furnace/distribute.png");
    private static final Identifier DISTRIBUTE_HOVER = Steelworks.id("textures/gui/steelworks/sprites/arc_furnace/distribute_hover.png");
    private static final int BUTTON_X = 10, BUTTON_Y = 10, BUTTON_SIZE = 16;
    private static final int ENERGY_X = 158, ENERGY_Y = 22, ENERGY_W = 7, ENERGY_H = 46;
    private static final int CAPACITY = (int) (ArcFurnaceBlockEntity.CAPACITY / Voltages.energy(1));

    public ArcFurnaceScreen(ArcFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "arc_furnace", 176, 207);
        this.inventoryLabelY = 116;
    }

    private boolean buttonActive(double mouseX, double mouseY) {
        return this.menu.getCarried().isEmpty() && isHovering(BUTTON_X, BUTTON_Y, BUTTON_SIZE, BUTTON_SIZE, mouseX, mouseY);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        for (int slot = 0; slot < ArcFurnaceBlockEntity.IN_SLOT_COUNT; slot++) {
            int progress = this.menu.progress(slot);
            if (progress < 0) continue;
            int h = (int) Math.max(1.0F, progress / 1000.0F * 16.0F);
            blit(graphics, PROGRESS, 27 + slot % 3 * 21, 34 + slot / 3 * 18 + (16 - h), 0, 16 - h, 2, h, 3, 16);
        }
        boolean hover = buttonActive(mouseX, mouseY);
        blit(graphics, hover ? DISTRIBUTE_HOVER : DISTRIBUTE, BUTTON_X, BUTTON_Y, 0, 0, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE, BUTTON_SIZE);
        if (hover) {
            graphics.setComponentTooltipForNextFrame(this.font,
                    List.of(Component.translatable("gui.industrialnexus.steelworks.arc_furnace.distribute")), mouseX, mouseY);
        }
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && buttonActive(event.x(), event.y())) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            autoSplitStacks();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * {@code autoSplitStacks}: enquanto houver entrada vazia, pega metade da maior pilha (clique direito) e põe na
     * primeira vazia (clique esquerdo), como o jogador faria.
     */
    private void autoSplitStacks() {
        var player = this.minecraft.player;
        for (int j = 0; j < ArcFurnaceBlockEntity.IN_SLOT_COUNT; j++) {
            int emptySlot = -1, largestSlot = -1, largestCount = -1;
            for (int i = 0; i < ArcFurnaceBlockEntity.IN_SLOT_COUNT; i++) {
                if (this.menu.getSlot(i).hasItem()) {
                    int count = this.menu.getSlot(i).getItem().getCount();
                    if (count > 1 && count > largestCount) {
                        largestSlot = i;
                        largestCount = count;
                    }
                } else if (emptySlot < 0) {
                    emptySlot = i;
                }
            }
            if (emptySlot < 0 || largestSlot < 0) break;
            this.minecraft.gameMode.handleContainerInput(this.menu.containerId, largestSlot, 1, ContainerInput.PICKUP, player);
            this.minecraft.gameMode.handleContainerInput(this.menu.containerId, emptySlot, 0, ContainerInput.PICKUP, player);
        }
    }
}
