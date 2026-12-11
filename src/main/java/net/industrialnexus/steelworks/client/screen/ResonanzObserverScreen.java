package net.industrialnexus.steelworks.client.screen;

import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.ResonanzObserverBlockEntity;
import net.industrialnexus.steelworks.menu.ResonanzObserverMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gameevent.BlockPositionSource;

import java.util.List;

/**
 * Tela do observador ressonante ({@code ChunkLoaderScreen} do IE): no rolo de papel, a lista do que ele mantém andando
 * ({@code GuiReactiveList}, rolando com a roda do mouse); clicar numa linha solta do sensor uma vibração até cada um
 * deles. Ao lado da casa do papel, o que resta da folha; à direita, a energia.
 */
public class ResonanzObserverScreen extends SWScreen<ResonanzObserverMenu> {
    private static final String TEXTURE_NAME = "chunk_loader";
    private static final Identifier TEXTURE = Steelworks.id("textures/gui/steelworks/" + TEXTURE_NAME + ".png");
    private static final Identifier SCROLL_TOP = slider("top"), SCROLL_BOTTOM = slider("bottom"), SCROLL_CENTER = slider("center"),
            BUTTON_TOP = slider("button_top"), BUTTON_BOTTOM = slider("button_bottom"), BUTTON_CENTER = slider("button_center");
    private static final int LIST_X = 6, LIST_Y = 52, LIST_W = 100, LIST_H = 86, PAD_LEFT = 6, PAD_RIGHT = 6, LINE = 9;
    private static final int TEXT_COLOR = 0xFF918D85, TEXT_HOVERED = 0xFFADA9A1;
    private static final int ENERGY_X = 157, ENERGY_Y = 96, ENERGY_W = 7, ENERGY_H = 46;
    private static final int REFRESH_X = 141, REFRESH_Y = 94, REFRESH_W = 2, REFRESH_H = 16;
    private static final int CAPACITY = (int) (ResonanzObserverBlockEntity.CAPACITY / Voltages.energy(1));

    private int offset;
    private int targetEntry = -1;
    private int hoverTimer;

    public ResonanzObserverScreen(ResonanzObserverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TEXTURE_NAME, 176, 241);
        this.inventoryLabelY = this.imageHeight - 91;
    }

    private static Identifier slider(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/slider_vertical/" + name + ".png");
    }

    private int perPage() {
        return LIST_H / LINE;
    }

    private int maxOffset() {
        return Math.max(0, this.menu.nearby().size() - perPage());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        drawList(graphics, mouseX, mouseY);
        // RefreshInfoArea: a barrinha de 2×16 que desce conforme a folha acaba
        int left = Math.clamp(this.menu.refreshTimer(), 0, ResonanzObserverBlockEntity.PAPER_TICKS);
        int stored = (int) (REFRESH_H * (left / (float) ResonanzObserverBlockEntity.PAPER_TICKS));
        if (stored > 0) {
            blit(graphics, TEXTURE, REFRESH_X, REFRESH_Y + REFRESH_H - stored, 176, 75 + REFRESH_H - stored, REFRESH_W, stored, 256, 256);
        }
        int energy = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - energy, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY)), mouseX, mouseY);
        }
        // a casa vazia diz o que vai nela
        Slot paper = this.menu.slots.getFirst();
        if (!paper.hasItem() && mouseX > this.leftPos + paper.x && mouseX < this.leftPos + paper.x + 16
                && mouseY > this.topPos + paper.y && mouseY < this.topPos + paper.y + 16) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(new ItemStack(Items.PAPER).getHoverName()), mouseX, mouseY);
        }
    }

    /** {@code GuiReactiveList.renderWidget}: a barra de rolar quando não cabe, e cada linha cortada na largura (a que está sob o mouse corre depois de um segundo). */
    private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<ResonanzObserverBlockEntity.Nearby> entries = this.menu.nearby();
        int perPage = perPage(), maxOffset = maxOffset();
        this.offset = Math.min(this.offset, maxOffset);
        boolean slider = maxOffset > 0;
        int x = this.leftPos + LIST_X, y = this.topPos + LIST_Y;
        int strWidth = LIST_W - PAD_LEFT - PAD_RIGHT - (slider ? 6 : 0);
        if (slider) {
            stretch(graphics, SCROLL_TOP, x + LIST_W - 6, y, 6, 4, 6, 4);
            stretch(graphics, SCROLL_BOTTOM, x + LIST_W - 6, y + LIST_H - 4, 6, 4, 6, 4);
            for (int i = 0; i < LIST_H - 8; i += 2) stretch(graphics, SCROLL_CENTER, x + LIST_W - 6, y + 4 + i, 6, 2, 6, 2);
            int sliderSize = Math.max(6, LIST_H - maxOffset * LINE);
            float shift = (float) (LIST_H - sliderSize) / maxOffset * this.offset;
            stretch(graphics, BUTTON_TOP, x + LIST_W - 5, (int) (y + shift + 1.0F), 4, 2, 4, 2);
            stretch(graphics, BUTTON_BOTTOM, x + LIST_W - 5, (int) (y + shift + sliderSize - 4.0F), 4, 3, 4, 2);
            for (int i = 0; i < sliderSize - 7; i++) stretch(graphics, BUTTON_CENTER, x + LIST_W - 5, (int) (y + shift + 3.0F + i), 4, 1, 4, 2);
        }
        boolean hovered = mouseX >= x && mouseX < x + LIST_W && mouseY >= y && mouseY < y + LIST_H;
        int relativeY = mouseY - y;
        boolean hasTarget = false;
        for (int i = 0; i < Math.min(perPage, entries.size()); i++) {
            int j = Math.min(this.offset + i, entries.size() - 1);
            int color = TEXT_COLOR;
            boolean lineHovered = hovered && relativeY >= i * LINE && relativeY < (i + 1) * LINE;
            if (lineHovered) {
                hasTarget = true;
                if (this.targetEntry != j) {
                    this.targetEntry = j;
                    this.hoverTimer = 0;
                } else {
                    this.hoverTimer++;
                }
                color = TEXT_HOVERED;
            }
            String text = entries.get(j).display();
            if (text.length() > this.font.plainSubstrByWidth(text, strWidth).length()) {
                if (lineHovered && this.hoverTimer > 20) {
                    int textOffset = this.hoverTimer / 10 % text.length();
                    text = text.substring(textOffset) + " " + text.substring(0, textOffset);
                }
                text = this.font.plainSubstrByWidth(text, strWidth);
            }
            graphics.text(this.font, text, x + PAD_LEFT, y + LINE * i, color, false);
        }
        if (!hasTarget) {
            this.targetEntry = -1;
            this.hoverTimer = 0;
        }
    }

    private static void stretch(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h, int texW, int texH) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, texW, texH, texW, texH);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0 && maxOffset() > 0 && isHovering(LIST_X, LIST_Y, LIST_W, LIST_H, mouseX, mouseY)) {
            if (scrollY < 0.0 && this.offset < maxOffset()) this.offset++;
            if (scrollY > 0.0 && this.offset > 0) this.offset--;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** Clique na lista: o som do botão e, numa linha, uma vibração do sensor até cada bloco dela, chegando em 3 segundos. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && isHovering(LIST_X, LIST_Y, LIST_W, LIST_H, event.x(), event.y())) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            List<ResonanzObserverBlockEntity.Nearby> entries = this.menu.nearby();
            double relativeY = event.y() - (this.topPos + LIST_Y);
            int selected = -1;
            for (int i = 0; i < Math.min(perPage(), entries.size()); i++) {
                if (relativeY >= i * LINE && relativeY < (i + 1) * LINE) selected = this.offset + i;
            }
            ClientLevel level = Minecraft.getInstance().level;
            if (selected >= 0 && selected < entries.size() && level != null
                    && level.getBlockEntity(this.menu.pos()) instanceof ResonanzObserverBlockEntity observer) {
                BlockPos crystal = observer.world(ResonanzObserverBlockEntity.CRYSTAL);
                for (BlockPos pos : entries.get(selected).positions()) {
                    level.addParticle(new VibrationParticleOption(new BlockPositionSource(pos), 60),
                            crystal.getX() + 0.5, crystal.getY() + 0.5, crystal.getZ() + 0.5, 0.0, 0.0, 0.0);
                }
            }
            return selected >= 0 || super.mouseClicked(event, doubleClick);
        }
        return super.mouseClicked(event, doubleClick);
    }
}
