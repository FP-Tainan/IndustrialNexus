package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.block.entity.SirenBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * Tela da sirene ({@code SirenScreen} do IE): os 16 canais à esquerda e, à direita, a caixa de escolha do som
 * ({@code GuiSelectBox}): fechada mostra o som atual; o clique abre a lista, e o segundo clique escolhe.
 */
public class SirenScreen extends RedstoneConfigScreen<SirenBlockEntity> {
    private static final Identifier SELECT_BUTTON = sprite("machine_interface/select_button");
    private static final int BOX_HEIGHT = 16, BOX_BUTTON = 10, TEXT = 0xFF555555, TEXT_HOVERED = 0xFFF78034;
    private boolean opened;
    private int boxWidth;

    public SirenScreen(SirenBlockEntity entity, Component title) {
        super(entity, title, 118, 120);
    }

    @Override
    protected void init() {
        super.init();
        addChannelGrid(4, 22, this.entity::channel, "redstoneChannel");
        // {@code recalculateOptionsAndSize}: 20 a mais que o maior texto, no mínimo 50
        int widest = 0;
        for (SirenBlockEntity.Sound sound : SirenBlockEntity.Sound.values()) widest = Math.max(widest, this.font.width(sound.label()));
        this.boxWidth = Math.max(20 + 50, 20 + widest);
    }

    /** Como no IE, a tela muda o bloco do cliente na hora e manda o mesmo ao servidor. */
    @Override
    protected void send(String key, int value) {
        this.entity.configure(key, value);
        super.send(key, value);
    }

    private int boxX() {
        return this.guiLeft + 64;
    }

    private int boxY() {
        return this.guiTop + 22;
    }

    private int boxHeight() {
        return this.opened ? BOX_HEIGHT + 9 * SirenBlockEntity.Sound.values().length : BOX_HEIGHT;
    }

    private boolean overBox(double mouseX, double mouseY) {
        return mouseX >= boxX() && mouseY >= boxY() && mouseX < boxX() + this.boxWidth && mouseY < boxY() + boxHeight();
    }

    /** {@code getHighlightedIndex}: a linha sob o mouse, se não estiver no botão da direita. */
    private int highlighted(double mouseX, double mouseY) {
        if (mouseX > boxX() + (this.boxWidth - BOX_BUTTON)) return -1;
        double offset = mouseY - boxY() - 8.0;
        int index = (int) (offset / 9.0);
        return offset >= 0 && index < SirenBlockEntity.Sound.values().length ? index : -1;
    }

    @Override
    protected void foreground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, List<Component> tooltip) {
        int x = boxX(), y = boxY();
        boolean hovered = overBox(mouseX, mouseY);
        MachineInterfaceScreen.sprite(graphics, SELECT_BUTTON, x + this.boxWidth - BOX_BUTTON, y, BOX_BUTTON, BOX_HEIGHT);
        SirenBlockEntity.Sound[] sounds = SirenBlockEntity.Sound.values();
        if (!this.opened) {
            MachineInterfaceScreen.nineSlice(graphics, x, y, this.boxWidth - BOX_BUTTON, BOX_HEIGHT);
            graphics.text(this.font, this.entity.sound().label(), x + 4, y + 8 - 9 / 2, hovered ? TEXT_HOVERED : TEXT, false);
        } else {
            MachineInterfaceScreen.nineSlice(graphics, x, y, this.boxWidth - BOX_BUTTON, 9 * sounds.length + 8 + 2);
            int highlighted = hovered ? highlighted(mouseX, mouseY) : -1;
            for (int j = 0; j < sounds.length; j++) {
                graphics.text(this.font, sounds[j].label(), x + 4, y + 8 + j * 9, j == highlighted ? TEXT_HOVERED : TEXT, false);
            }
        }
    }

    /** {@code GuiSelectBox.onClick}: fechada, abre; aberta, escolhe a linha clicada (se houver) e fecha. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && overBox(event.x(), event.y())) {
            playClick();
            if (!this.opened) {
                this.opened = true;
            } else {
                int selected = highlighted(event.x(), event.y());
                if (selected != -1) send("sound", selected);
                this.opened = false;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }
}
