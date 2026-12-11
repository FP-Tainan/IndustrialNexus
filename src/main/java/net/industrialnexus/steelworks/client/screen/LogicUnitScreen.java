package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.menu.LogicUnitMenu;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;

/** Tela da unidade lógica ({@code LogicUnitScreen}): só o número de cada casa, em cinza, sem títulos. */
public class LogicUnitScreen extends SWScreen<LogicUnitMenu> {
    public LogicUnitScreen(LogicUnitMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "logic_unit");
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < 10; i++) {
            graphics.centeredText(this.font, Component.literal(String.valueOf(i + 1)), 52 + i % 5 * 18, 23 + i / 5 * 18,
                    0xFF000000 | ChannelColors.text(DyeColor.GRAY));
        }
    }
}
