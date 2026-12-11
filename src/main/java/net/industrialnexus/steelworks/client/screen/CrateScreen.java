package net.industrialnexus.steelworks.client.screen;

import java.util.Objects;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.menu.CrateMenu;
import net.industrialnexus.steelworks.network.CrateNamePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.Nullable;

/**
 * Tela do caixote ({@code CrateScreen} do IE): no lugar do título, uma caixa de texto sem borda com o nome, que vai ao
 * servidor a cada letra; o nome escrito aparece na mira depois.
 */
public class CrateScreen extends SWScreen<CrateMenu> {
    private static final int NAME_COLOR = 0xFFF78034;
    private @Nullable EditBox name;

    public CrateScreen(CrateMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "crate", 176, 168);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        EditBox box = new EditBox(this.font, this.leftPos + this.titleLabelX, this.topPos + this.titleLabelY, 162, 12,
                Component.translatable("container.repair"));
        box.setTextColor(NAME_COLOR);
        box.setBordered(false);
        box.setMaxLength(CrateNamePayload.MAX_LENGTH);
        box.setValue(this.title.getString());
        box.setResponder(text -> {
            if (!Objects.equals(text, this.title.getString())) ClientPlayNetworking.send(new CrateNamePayload(this.menu.containerId, text));
        });
        this.name = addRenderableWidget(box);
    }

    public @Nullable EditBox nameBox() {
        return this.name;
    }

    /** Só o título do inventário: o do caixote é a caixa de texto. */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY, NAME_COLOR, true);
    }

    /** Com o nome em edição, as teclas vão para ele (senão o E fecharia a tela); o Esc ainda fecha. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.name != null && this.name.isFocused() && event.key() != 256 && (this.name.keyPressed(event) || this.name.canConsumeInput())) return true;
        return super.keyPressed(event);
    }
}
