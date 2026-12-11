package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.SorterBlockEntity;
import net.industrialnexus.steelworks.block.entity.SorterBlockEntity.FilterConfig;
import net.industrialnexus.steelworks.menu.SorterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela do roteador de itens ({@code SorterScreen} do IE), de 176×244: os seis lados em duas linhas de três, cada um com
 * a letra no meio da cruz e, em cima, os três botões dos filtros (rótulo, desgaste e componentes). Com o filtro por
 * rótulo ligado, a dica de uma casa mostra os rótulos do item, e a rolagem do mouse escolhe um.
 */
public class SorterScreen extends SWScreen<SorterMenu> {
    private static final int HEIGHT = 244, BUTTON = 18;
    private static final int SIDE_LETTER_COLOR = 0xAACCCCCC;
    /** Os filtros na ordem dos botões ({@code FilterBit}). */
    private static final String[] BITS = {"tags", "damage", "components"};
    private static final Identifier[] ON = new Identifier[3], OFF = new Identifier[3];

    static {
        for (int bit = 0; bit < 3; bit++) {
            ON[bit] = Steelworks.id("textures/gui/steelworks/sprites/sorter/" + BITS[bit] + ".png");
            OFF[bit] = Steelworks.id("textures/gui/steelworks/sprites/sorter/no_" + BITS[bit] + ".png");
        }
    }

    public SorterScreen(SorterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "sorter", 176, HEIGHT);
        this.inventoryLabelY = HEIGHT - 91;
    }

    private static int buttonX(Direction side, int bit) {
        return 3 + side.get3DDataValue() / 2 * 58 + bit * 18;
    }

    private static int buttonY(Direction side) {
        return 3 + side.get3DDataValue() % 2 * 76;
    }

    private static boolean get(FilterConfig config, int bit) {
        return switch (bit) {
            case 0 -> config.allowTags();
            case 1 -> config.ignoreDamage();
            default -> config.considerComponents();
        };
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        for (Direction side : Direction.values()) {
            // a inicial do lado no meio da cruz ({@code drawContainerBackgroundPre})
            String letter = Component.translatable("gui.industrialnexus.steelworks.side." + side.getName()).getString().substring(0, 1);
            int x = this.leftPos + 30 + side.get3DDataValue() / 2 * 58;
            int y = this.topPos + 44 + side.get3DDataValue() % 2 * 76;
            graphics.text(this.font, letter, x - this.font.width(letter) / 2, y, SIDE_LETTER_COLOR, true);
            FilterConfig config = this.menu.config(side);
            for (int bit = 0; bit < 3; bit++) {
                boolean on = get(config, bit);
                blit(graphics, on ? ON[bit] : OFF[bit], buttonX(side, bit), buttonY(side), 0, 0, BUTTON, BUTTON, BUTTON, BUTTON);
                if (isHovering(buttonX(side, bit), buttonY(side), BUTTON, BUTTON, mouseX, mouseY)) {
                    graphics.setComponentTooltipForNextFrame(this.font, filterTooltip(BITS[bit]), mouseX, mouseY);
                }
            }
        }
    }

    /** A dica de um botão: o nome em branco e a explicação em cinza ({@code <br>} do IE vira uma linha por chave). */
    private static List<Component> filterTooltip(String bit) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.industrialnexus.steelworks.sorter.filter." + bit));
        lines.add(Component.translatable("gui.industrialnexus.steelworks.sorter.filter." + bit + ".desc").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Direction side : Direction.values()) {
                for (int bit = 0; bit < 3; bit++) {
                    if (isHovering(buttonX(side, bit), buttonY(side), BUTTON, BUTTON, event.x(), event.y())) {
                        return press(SorterMenu.toggleButton(side, bit));
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private boolean press(int button) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
        if (this.minecraft.gameMode != null) this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
        return true;
    }

    /** As casas de filtro ganham a dica dos rótulos e a rolagem; as do jogador ficam como no jogo. */
    @Override
    protected void updateSlotWidgets() {
        List<SlotWidget> widgets = new ArrayList<>();
        SlotWidget.TooltipProvider plain = SlotWidget.defaultTooltip(this.minecraft);
        SlotWidget.TooltipProvider tags = (slot, contents) -> {
            SorterMenu.FilterSlot filter = (SorterMenu.FilterSlot) slot;
            if (!this.menu.config(filter.side()).allowTags()) return plain.forFilledSlot(slot, contents);
            return Tooltip.createForItem(tagTooltip(filter.getContainerSlot(), contents), contents);
        };
        for (Slot slot : this.menu.slots) {
            if (slot instanceof SorterMenu.FilterSlot filter) {
                widgets.add(new SlotWidget(slot, this.minecraft, this.imageWidth, this.leftPos, this.topPos, tags) {
                    @Override
                    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
                        if (menu.getCarried().isEmpty() && filter.hasItem() && menu.config(filter.side()).allowTags() && scrollY != 0) {
                            if (minecraft.gameMode != null) {
                                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, SorterMenu.scrollButton(filter.getContainerSlot(), scrollY < 0));
                            }
                            return true;
                        }
                        return super.mouseScrolled(x, y, scrollX, scrollY);
                    }
                });
            } else {
                widgets.add(new SlotWidget(slot, this.minecraft, this.imageWidth, this.leftPos, this.topPos, plain));
            }
        }
        setSlotWidgets(widgets);
    }

    /** {@code renderTooltip}: o nome, o aviso da rolagem e a lista, com uma seta no escolhido. */
    private List<Component> tagTooltip(int slot, ItemStack item) {
        List<Component> lines = new ArrayList<>();
        lines.add(item.getStyledHoverName());
        List<Identifier> available = SorterBlockEntity.FilterTag.availableFor(item);
        lines.add(Component.translatable("gui.industrialnexus.steelworks.sorter.selected_scroll"));
        Identifier selected = this.menu.selectedTag(slot);
        for (Identifier location : available) {
            boolean isSelected = location.equals(selected);
            SorterBlockEntity.FilterTag tag = SorterBlockEntity.FilterTag.deserialize(item, location);
            MutableComponent line = Component.literal(isSelected ? " -> " : " > ")
                    .append(tag != null ? tag.component() : Component.literal("?"));
            lines.add(line.withStyle(isSelected ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
        return lines;
    }
}
