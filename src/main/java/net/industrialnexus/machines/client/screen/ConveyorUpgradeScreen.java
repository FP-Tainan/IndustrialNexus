package net.industrialnexus.machines.client.screen;

import net.industrialnexus.machines.conveyor.ConveyorUpgrade;
import net.industrialnexus.machines.conveyor.ConveyorUpgradeType;
import net.industrialnexus.machines.conveyor.ConveyorUpgrades;
import net.industrialnexus.machines.menu.ConveyorUpgradeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** Tela dos upgrades de esteira, desenhada por código como a das máquinas. */
public class ConveyorUpgradeScreen extends AbstractContainerScreen<ConveyorUpgradeMenu> {
    private static final int TEXT = 0xFF404040;

    private final Map<Button, Supplier<Component>> labels = new LinkedHashMap<>();

    public ConveyorUpgradeScreen(ConveyorUpgradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ConveyorUpgradeMenu.WIDTH, ConveyorUpgradeMenu.HEIGHT);
    }

    private int value(int index) {
        return this.menu.value(index);
    }

    private void button(int id, int x, int y, int width, int height, Supplier<Component> label) {
        Button button = Button.builder(label.get(), pressed -> this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id))
                .bounds(this.leftPos + x, this.topPos + y, width, height).build();
        this.labels.put(button, label);
        addRenderableWidget(button);
    }

    @Override
    protected void init() {
        super.init();
        this.labels.clear();
        ConveyorUpgradeType type = this.menu.type();
        if (type.filterSize > 0) {
            button(ConveyorUpgrade.BUTTON_WHITELIST, 118, 20, 52, 14, () -> Component.translatable(value(0) != 0
                    ? "gui.industrialnexus.conveyor.whitelist" : "gui.industrialnexus.conveyor.blacklist"));
        }
        switch (type) {
            case INSERTION -> button(ConveyorUpgrades.BUTTON_FIRST, 118, 38, 52, 14, () -> Component.translatable(value(1) != 0
                    ? "gui.industrialnexus.conveyor.insert_all" : "gui.industrialnexus.conveyor.insert_near"));
            case DETECTION -> button(ConveyorUpgrades.BUTTON_FIRST, 118, 38, 52, 14, () -> Component.translatable(value(1) != 0
                    ? "gui.industrialnexus.conveyor.redstone_inverted" : "gui.industrialnexus.conveyor.redstone_normal"));
            case BOUNCING, BLINKING -> {
                button(ConveyorUpgrades.BUTTON_FIRST, 140, 58, 14, 12, () -> Component.literal("+"));
                button(ConveyorUpgrades.BUTTON_SECOND, 156, 58, 14, 12, () -> Component.literal("-"));
                button(ConveyorUpgrades.BUTTON_THIRD, 140, 72, 14, 12, () -> Component.literal("+"));
                button(ConveyorUpgrades.BUTTON_FOURTH, 156, 72, 14, 12, () -> Component.literal("-"));
            }
            case SPLITTING -> {
                button(ConveyorUpgrades.BUTTON_FIRST, 90, 24, 14, 12, () -> Component.literal("+"));
                button(ConveyorUpgrades.BUTTON_SECOND, 106, 24, 14, 12, () -> Component.literal("-"));
            }
            default -> {
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        for (Map.Entry<Button, Supplier<Component>> entry : this.labels.entrySet()) entry.getKey().setMessage(entry.getValue().get());
        super.extractRenderState(graphics);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);
        int x = this.leftPos;
        int y = this.topPos;
        panel(graphics, x, y, ConveyorUpgradeMenu.WIDTH, ConveyorUpgradeMenu.HEIGHT);
        int columns = this.menu.filterSlots() > 9 ? 5 : 3;
        for (int slot = 0; slot < this.menu.filterSlots(); slot++) {
            slot(graphics, x + ConveyorUpgradeMenu.FILTER_X - 1 + slot % columns * 18, y + ConveyorUpgradeMenu.FILTER_Y - 1 + slot / columns * 18);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) slot(graphics, x + 7 + col * 18, y + ConveyorUpgradeMenu.INVENTORY_Y - 1 + row * 18);
        }
        for (int col = 0; col < 9; col++) slot(graphics, x + 7 + col * 18, y + ConveyorUpgradeMenu.INVENTORY_Y + 57);

        switch (this.menu.type()) {
            case BOUNCING -> {
                text(graphics, x + 80, y + 60, Component.translatable("gui.industrialnexus.conveyor.horizontal", String.format(Locale.ROOT, "%.2f", value(1) / 100.0)));
                text(graphics, x + 80, y + 74, Component.translatable("gui.industrialnexus.conveyor.vertical", String.format(Locale.ROOT, "%.2f", value(2) / 100.0)));
            }
            case BLINKING -> {
                text(graphics, x + 80, y + 60, Component.translatable("gui.industrialnexus.conveyor.horizontal", value(1)));
                text(graphics, x + 80, y + 74, Component.translatable("gui.industrialnexus.conveyor.vertical", value(2)));
            }
            case SPLITTING -> text(graphics, x + 20, y + 26, Component.translatable("gui.industrialnexus.conveyor.ratio", value(1)));
            case EXTRACTION -> text(graphics, x + 118, y + 40, Component.translatable(value(1) != 0
                    ? "gui.industrialnexus.conveyor.fast" : "gui.industrialnexus.conveyor.normal"));
            default -> {
            }
        }
    }

    private void text(GuiGraphicsExtractor graphics, int x, int y, Component text) {
        graphics.text(this.font, text, x, y, TEXT, false);
    }

    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + width - 3, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + height - 3, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 1, 0xFF555555);
    }

    private static void slot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
