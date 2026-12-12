package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.TurretBlockEntity;
import net.industrialnexus.steelworks.block.entity.TurretChemBlockEntity;
import net.industrialnexus.steelworks.menu.TurretMenu;
import net.industrialnexus.steelworks.network.TurretConfigPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Tela das torretas ({@code TurretScreen} do IE): à esquerda, a lista de nomes ({@code GuiReactiveList}: clicar numa
 * linha tira o nome, a roda do mouse rola) e, embaixo, o campo para escrever um nome, que o botão ou o Enter põe na
 * lista; à direita da lista, as quatro caixas (poupar a lista, animais, jogadores, neutros); na beirada, a energia.
 */
public abstract class TurretScreen<M extends TurretMenu> extends SWScreen<M> {
    private static final Identifier BUTTON_ADD = sprite("turret/button_add");
    private static final Identifier CHECKBOX = sprite("hud/checkbox");
    private static final Identifier SCROLL_TOP = sprite("slider_vertical/top"), SCROLL_BOTTOM = sprite("slider_vertical/bottom"),
            SCROLL_CENTER = sprite("slider_vertical/center"), BUTTON_TOP = sprite("slider_vertical/button_top"),
            BUTTON_BOTTOM = sprite("slider_vertical/button_bottom"), BUTTON_CENTER = sprite("slider_vertical/button_center");
    private static final int LIST_X = 10, LIST_Y = 10, LIST_W = 60, LIST_H = 72, PAD_LEFT = 2, PAD_RIGHT = 2, LINE = 9;
    private static final int ADD_X = 74, ADD_Y = 84, ADD_W = 24, ADD_H = 16;
    private static final int CHECK_X = 74;
    private static final int ENERGY_X = 158, ENERGY_Y = 16, ENERGY_W = 7, ENERGY_H = 46;
    /** As cores do texto dos botões do IE: normal, sob o mouse e desligado. */
    protected static final int TEXT = 0xFFE0E0E0, TEXT_HOVERED = 0xFFF78034;

    private @Nullable EditBox nameField;
    private int offset;
    private int targetEntry = -1;
    private int hoverTimer;

    protected TurretScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "turret", 176, 190);
        this.inventoryLabelY = 99;
    }

    protected static Identifier sprite(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        EditBox box = new EditBox(this.font, this.leftPos + 11, this.topPos + 88, 58, 12, Component.empty());
        box.setTextColor(0xFFFFFFFF);
        box.setTextColorUneditable(0xFFFFFFFF);
        box.setBordered(false);
        box.setMaxLength(TurretMenu.MAX_NAME);
        this.nameField = addRenderableWidget(box);
    }

    public @Nullable EditBox nameField() {
        return this.nameField;
    }

    // ── desenho ──────────────────────────────────────────────────────────────────────────

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        drawList(graphics, mouseX, mouseY);
        // o botão de pôr o nome, com o texto no meio
        int x = this.leftPos + ADD_X, y = this.topPos + ADD_Y;
        boolean addHovered = isHovering(ADD_X, ADD_Y, ADD_W, ADD_H, mouseX, mouseY);
        graphics.blit(GuiPipeline.TEXTURED, BUTTON_ADD, x, y, 0, 0, ADD_W, ADD_H, ADD_W, ADD_H);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.turret.add"), x + ADD_W / 2, y + (ADD_H - 8) / 2,
                addHovered ? TEXT_HOVERED : TEXT);
        // GuiButtonCheckbox: a caixinha de 8, o ✔ e o nome à direita
        checkbox(graphics, 10, "blacklist", () -> !this.menu.whitelist(), mouseX, mouseY);
        checkbox(graphics, 26, "animals", this.menu::attackAnimals, mouseX, mouseY);
        checkbox(graphics, 42, "players", this.menu::attackPlayers, mouseX, mouseY);
        checkbox(graphics, 58, "neutrals", this.menu::attackNeutrals, mouseX, mouseY);
        // EnergyInfoArea
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / TurretBlockEntity.CAPACITY_FLUX, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(
                    Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), TurretBlockEntity.CAPACITY_FLUX)), mouseX, mouseY);
        }
        extractExtras(graphics, mouseX, mouseY);
    }

    /** O que cada torreta acrescenta (as casas e o botão de ejetar, o tanque e o botão do fogo). */
    protected abstract void extractExtras(GuiGraphicsExtractor graphics, int mouseX, int mouseY);

    private void checkbox(GuiGraphicsExtractor graphics, int y, String key, BooleanSupplier state, int mouseX, int mouseY) {
        int x = this.leftPos + CHECK_X, top = this.topPos + y;
        boolean hovered = isHovering(CHECK_X, y, 8, 8, mouseX, mouseY);
        int color = hovered ? TEXT_HOVERED : TEXT;
        graphics.blit(GuiPipeline.TEXTURED, CHECKBOX, x, top, 0, 0, 8, 8, 8, 8);
        if (state.getAsBoolean()) graphics.centeredText(this.font, "✔", x + 4, top - 2, color);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.steelworks.turret." + key), x + 9, top + 1, color, false);
    }

    private int perPage() {
        return LIST_H / LINE;
    }

    private int maxOffset() {
        return Math.max(0, this.menu.targets().size() - perPage());
    }

    /** {@code GuiReactiveList.renderWidget}: a barra de rolar quando não cabe, cada linha cortada na largura (a do mouse corre depois de um segundo). */
    private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<String> entries = this.menu.targets();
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
            int color = TEXT;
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
            String text = entries.get(j);
            if (text.length() > this.font.plainSubstrByWidth(text, strWidth).length()) {
                if (lineHovered && this.hoverTimer > 20) {
                    int textOffset = this.hoverTimer / 10 % text.length();
                    text = text.substring(textOffset) + " " + text.substring(0, textOffset);
                }
                text = this.font.plainSubstrByWidth(text, strWidth);
            }
            graphics.text(this.font, text, x + PAD_LEFT, y + LINE * i, color, true);
        }
        if (!hasTarget) {
            this.targetEntry = -1;
            this.hoverTimer = 0;
        }
    }

    protected static void stretch(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h, int texW, int texH) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, texW, texH, texW, texH);
    }

    /** {@code GuiHelper.drawDarkSlot}: a casa escura de 16×16 por baixo das casas próprias. */
    protected void darkSlot(GuiGraphicsExtractor graphics, int x, int y) {
        int left = this.leftPos + x, top = this.topPos + y;
        graphics.fill(left, top - 1, left + 16, top, 0x77222222);
        graphics.fill(left - 1, top - 1, left, top + 16, 0x77222222);
        graphics.fill(left, top, left + 16, top + 16, 0x77111111);
        graphics.fill(left, top + 16, left + 17, top + 17, 0x77999999);
        graphics.fill(left + 16, top, left + 17, top + 16, 0x77999999);
    }

    // ── entrada ────────────────────────────────────────────────────────────────────────

    /** {@code sendUpdateToServer}. */
    protected void send(String key, int value, String name) {
        ClientPlayNetworking.send(new TurretConfigPayload(this.menu.containerId, key, value, name));
    }

    protected static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        if (this.nameField != null) {
            // no 26.4 as casas formam um grupo que cobriria o campo e ficaria com o clique
            if (this.nameField.isMouseOver(mouseX, mouseY)) {
                this.nameField.mouseClicked(event, doubleClick);
                setFocused(this.nameField);
                return true;
            }
            if (this.nameField.isFocused()) setFocused(null);
        }
        if (event.button() == 0) {
            if (isHovering(LIST_X, LIST_Y, LIST_W, LIST_H, mouseX, mouseY)) {
                click();
                List<String> entries = this.menu.targets();
                double relativeY = mouseY - (this.topPos + LIST_Y);
                int selected = -1;
                for (int i = 0; i < Math.min(perPage(), entries.size()); i++) {
                    if (relativeY >= i * LINE && relativeY < (i + 1) * LINE) selected = this.offset + i;
                }
                if (selected >= 0 && !entries.isEmpty()) {
                    send("remove", selected, "");
                    if (this.offset - 1 >= 0) this.offset--;
                }
                return true;
            }
            if (isHovering(ADD_X, ADD_Y, ADD_W, ADD_H, mouseX, mouseY)) {
                click();
                addName();
                return true;
            }
            if (checkboxClicked(10, mouseX, mouseY)) {
                send("whitelist", this.menu.whitelist() ? 0 : 1, "");
                return true;
            }
            if (checkboxClicked(26, mouseX, mouseY)) {
                send("attackAnimals", this.menu.attackAnimals() ? 0 : 1, "");
                return true;
            }
            if (checkboxClicked(42, mouseX, mouseY)) {
                send("attackPlayers", this.menu.attackPlayers() ? 0 : 1, "");
                return true;
            }
            if (checkboxClicked(58, mouseX, mouseY)) {
                send("attackNeutrals", this.menu.attackNeutrals() ? 0 : 1, "");
                return true;
            }
            if (extraClicked(mouseX, mouseY)) return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** O botão próprio de cada torreta. */
    protected abstract boolean extraClicked(double mouseX, double mouseY);

    private boolean checkboxClicked(int y, double mouseX, double mouseY) {
        if (!isHovering(CHECK_X, y, 8, 8, mouseX, mouseY)) return false;
        click();
        return true;
    }

    /** {@code addName}: o nome escrito vai para a lista se ainda não estiver nela (vazio também, como no IE), e o campo limpa. */
    private void addName() {
        if (this.nameField == null) return;
        String name = this.nameField.getValue();
        if (!this.menu.targets().contains(name)) {
            send("add", 0, name);
            this.offset = maxOffset();
        }
        this.nameField.setValue("");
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

    /** Com o nome em edição, o Enter põe o nome e as teclas vão para o campo (o E não fecha a tela); o Esc ainda fecha. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.nameField != null && this.nameField.isFocused() && event.key() != 256) {
            if (event.key() == 257 || event.key() == 335) {
                addName();
                return true;
            }
            if (this.nameField.keyPressed(event) || this.nameField.canConsumeInput()) return true;
        }
        return super.keyPressed(event);
    }

    /**
     * {@code GunTurretScreen}: as duas casas escuras e, entre elas, o botão de ejetar ou guardar as cápsulas, com a dica
     * do que está valendo.
     */
    public static class Gun extends TurretScreen<TurretMenu.Gun> {
        private static final Identifier NO_EJECT = sprite("turret/no_eject");
        private static final Identifier EJECT = sprite("turret/eject");
        private static final int EJECT_X = 134, EJECT_Y = 31;

        public Gun(TurretMenu.Gun menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        @Override
        protected void extractExtras(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            darkSlot(graphics, 134, 13);
            darkSlot(graphics, 134, 49);
            boolean expel = this.menu.extraOption();
            graphics.blit(GuiPipeline.TEXTURED, expel ? EJECT : NO_EJECT, this.leftPos + EJECT_X, this.topPos + EJECT_Y, 0, 0, 16, 16, 16, 16);
            if (isHovering(EJECT_X, EJECT_Y, 16, 16, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable(
                        "gui.industrialnexus.steelworks.turret.expel_casings_" + (expel ? "on" : "off"))), mouseX, mouseY);
            }
        }

        @Override
        protected boolean extraClicked(double mouseX, double mouseY) {
            if (!isHovering(EJECT_X, EJECT_Y, 16, 16, mouseX, mouseY)) return false;
            click();
            send("extra", this.menu.extraOption() ? 0 : 1, "");
            return true;
        }
    }

    /**
     * {@code ChemTurretScreen}: a moldura do tanque (da própria textura, em 176,0), o fluido com a dica do nome e da
     * quantidade, a régua por cima, e o botão da chama piloto embaixo, com a dica.
     */
    public static class Chem extends TurretScreen<TurretMenu.Chem> {
        private static final Identifier TANK_OVERLAY = sprite("turret/tank_overlay");
        private static final Identifier NO_BURN = sprite("turret/no_burn");
        private static final Identifier BURN = sprite("turret/burn");
        private static final int TANK_X = 134, TANK_Y = 16, TANK_W = 16, TANK_H = 47;
        private static final int BURN_X = 135, BURN_Y = 68;

        public Chem(TurretMenu.Chem menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
        }

        private FluidVariant fluid() {
            int id = this.menu.fluid();
            if (id < 0) return FluidVariant.blank();
            Fluid fluid = BuiltInRegistries.FLUID.byId(id);
            return fluid == null ? FluidVariant.blank() : FluidVariant.of(fluid);
        }

        @Override
        protected void extractExtras(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            blit(graphics, this.texture, TANK_X - 2, TANK_Y - 2, 176, 0, 20, 51, 256, 256);
            FluidVariant fluid = fluid();
            drawFluid(graphics, fluid, TANK_X, TANK_Y, TANK_W, TANK_H, (double) this.menu.amount() / TurretChemBlockEntity.TANK_MB);
            blit(graphics, TANK_OVERLAY, TANK_X - 2, TANK_Y - 2, 0, 0, 20, 51, 20, 51);
            if (isHovering(TANK_X, TANK_Y, TANK_W, TANK_H, mouseX, mouseY)) {
                Component name = fluid.isBlank() ? Component.translatable("gui.industrialnexus.steelworks.empty") : FluidVariantAttributes.getName(fluid);
                graphics.setComponentTooltipForNextFrame(this.font, List.of(name, Component.translatable("gui.industrialnexus.steelworks.fluid_amount",
                        this.menu.amount(), TurretChemBlockEntity.TANK_MB)), mouseX, mouseY);
            }
            graphics.blit(GuiPipeline.TEXTURED, this.menu.extraOption() ? BURN : NO_BURN, this.leftPos + BURN_X, this.topPos + BURN_Y,
                    0, 0, 14, 14, 14, 14);
            if (isHovering(BURN_X, BURN_Y, 14, 14, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable("gui.industrialnexus.steelworks.turret.ignite_fluid")),
                        mouseX, mouseY);
            }
        }

        @Override
        protected boolean extraClicked(double mouseX, double mouseY) {
            if (!isHovering(BURN_X, BURN_Y, 14, 14, mouseX, mouseY)) return false;
            click();
            send("extra", this.menu.extraOption() ? 0 : 1, "");
            return true;
        }
    }
}
