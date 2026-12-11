package net.industrialnexus.steelworks.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.menu.CircuitTableMenu;
import net.industrialnexus.steelworks.network.CircuitTablePayload;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.ChannelColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da bancada de circuitos ({@code CircuitTableScreen}): no quadro verde, a lista dos operadores ({@code
 * GuiSelectingList}), os botões das entradas em cima e o da saída embaixo ({@code GuiButtonLogicCircuitRegister}); ao lado
 * das casas, quanto de cada ingrediente o circuito pede; no painel de aço, o nome, a casa de editar, a saída e a energia.
 * Com o mouse sobre um botão, um número de 0 a 7 escolhe o registro e uma letra roda pelas cores que começam com ela.
 * Um circuito na mão clicado no quadro copia a instrução dele.
 */
public class CircuitTableScreen extends SWScreen<CircuitTableMenu> {
    private static final Identifier REGISTER_BUTTON = Steelworks.id("textures/gui/steelworks/sprites/circuit_table/register_button.png");
    private static final Identifier SCROLL_TOP = slider("top"), SCROLL_BOTTOM = slider("bottom"), SCROLL_CENTER = slider("center"),
            BUTTON_TOP = slider("button_top"), BUTTON_BOTTOM = slider("button_bottom"), BUTTON_CENTER = slider("button_center");
    private static final int WIDTH = 234, HEIGHT = 182;
    private static final int LIST_X = 58, LIST_Y = 16, LIST_W = 36, LIST_H = 56, PAD_TOP = 1, PAD_BOTTOM = 1, PAD_LEFT = 2, LINE = 9;
    private static final int TEXT_COLOR = 0xFFE0E0E0, TEXT_HOVERED = 0xFFF78034, SELECTED = 0x88F78034;
    private static final int ENERGY_X = 217, ENERGY_Y = 26, ENERGY_W = 7, ENERGY_H = 46;
    private static final int COPY_X = 52, COPY_Y = 7, COPY_W = 48, COPY_H = 63;
    private static final int CAPACITY = (int) (CircuitTableBlockEntity.CAPACITY / Voltages.energy(1));
    private static final LogicCircuit.Operator[] OPERATORS = LogicCircuit.Operator.values();
    private static final LogicCircuit.Register[] REGISTERS = LogicCircuit.Register.values();

    /** {@code GuiButtonLogicCircuitRegister}: 18×18, a cor do canal num quadrado ou o nome do registro. */
    private static final class RegisterButton {
        final int x, y;
        final Component name;
        int state;

        RegisterButton(int x, int y, Component name) {
            this.x = x;
            this.y = y;
            this.name = name;
        }

        LogicCircuit.Register register() {
            return REGISTERS[this.state];
        }
    }

    private final List<RegisterButton> inputButtons = new ArrayList<>(LogicCircuit.Operator.MAX_INPUTS);
    private @Nullable RegisterButton outputButton;
    private @Nullable EditBox name;
    private int offset;
    private int selected = -1;
    private boolean listActive = true;
    private int targetEntry = -1;
    private int hoverTimer;
    /** O circuito da casa de editar da última vez que se olhou: quando ele muda, os botões seguem. */
    private ItemStack lastEdit = ItemStack.EMPTY;

    public CircuitTableScreen(CircuitTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "circuit_table", WIDTH, HEIGHT);
    }

    private static Identifier slider(String name) {
        return Steelworks.id("textures/gui/steelworks/sprites/slider_vertical/" + name + ".png");
    }

    @Override
    protected void init() {
        super.init();
        this.outputButton = new RegisterButton(121, 56, Component.translatable("desc.industrialnexus.info.circuit_table.btn.output"));
        EditBox box = new EditBox(this.font, this.leftPos + 172, this.topPos + 10, 54, 12,
                Component.translatable("desc.industrialnexus.info.circuit_table.field.name"));
        box.setCanLoseFocus(true);
        box.setTextColor(0xFFFFFFFF);
        box.setTextColorUneditable(0xFFFFFFFF);
        box.setBordered(false);
        box.setMaxLength(50);
        box.setResponder(text -> updateInstruction());
        this.name = addRenderableWidget(box);
        updateButtons();
    }

    // ── a instrução ────────────────────────────────────────────────────────────────────

    private LogicCircuit.@Nullable Operator selectedOperator() {
        LogicCircuit.Instruction edit = this.menu.editInstruction();
        if (edit != null) return edit.operator();
        return this.selected >= 0 && this.selected < OPERATORS.length ? OPERATORS[this.selected] : null;
    }

    /** A instrução dos botões, se já há operador escolhido. */
    private Optional<LogicCircuit.Instruction> instruction() {
        LogicCircuit.Operator operator = selectedOperator();
        if (operator == null || this.outputButton == null || this.inputButtons.size() < operator.argumentCount()) return Optional.empty();
        List<LogicCircuit.Register> inputs = new ArrayList<>();
        for (int i = 0; i < operator.argumentCount(); i++) inputs.add(this.inputButtons.get(i).register());
        return Optional.of(new LogicCircuit.Instruction(operator, this.outputButton.register(), inputs));
    }

    /** {@code updateInstruction}: a escolha vai ao servidor, com o nome. */
    private void updateInstruction() {
        Optional<LogicCircuit.Instruction> instruction = instruction();
        String text = this.name == null ? "" : this.name.getValue();
        ClientPlayNetworking.send(new CircuitTablePayload(this.menu.containerId, instruction, text));
    }

    /**
     * {@code updateButtons}: os botões das entradas que o operador pede, centrados em 130; com um circuito na casa de
     * editar, a lista trava no operador dele e os botões mostram o que ele tem.
     */
    private void updateButtons() {
        LogicCircuit.Operator operator = selectedOperator();
        if (operator != null) {
            int count = operator.argumentCount();
            int start = 130 - (count * 10 - 1);
            this.inputButtons.clear();
            for (int i = 0; i < count; i++) {
                this.inputButtons.add(new RegisterButton(start + 20 * i, 18,
                        Component.translatable("desc.industrialnexus.info.circuit_table.btn.input_num", i + 1)));
            }
        }
        LogicCircuit.Instruction edit = this.menu.editInstruction();
        if (edit != null) {
            this.listActive = false;
            this.selected = edit.operator().ordinal();
            for (int i = 0; i < edit.inputs().size() && i < this.inputButtons.size(); i++) this.inputButtons.get(i).state = edit.inputs().get(i).ordinal();
            if (this.outputButton != null) this.outputButton.state = edit.output().ordinal();
        } else {
            this.listActive = true;
        }
    }

    /**
     * Um circuito entrou na casa de editar (ou saiu): os botões seguem, e o nome dele vai para o campo. No IE só a
     * entrada contava, e a lista ficava travada depois de tirar o circuito; aqui ela destrava.
     */
    @Override
    protected void containerTick() {
        super.containerTick();
        ItemStack edit = this.menu.slots.get(CircuitTableBlockEntity.EDIT_SLOT).getItem();
        if (!ItemStack.matches(edit, this.lastEdit)) {
            this.lastEdit = edit.copy();
            updateButtons();
            updateInstruction();
            Component custom = edit.get(DataComponents.CUSTOM_NAME);
            if (custom != null && this.name != null) this.name.setValue(custom.getString());
        }
    }

    // ── desenho ────────────────────────────────────────────────────────────────────────

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        // o painel de aço à direita passa da largura de sempre
        blit(graphics, this.texture, 176, 0, 176, 0, WIDTH - 176, this.imageHeight, 256, 256);
        int mouseX = graphics.mouseX(), mouseY = graphics.mouseY();
        drawList(graphics, mouseX, mouseY);
        for (RegisterButton button : this.inputButtons) drawButton(graphics, button, mouseX, mouseY);
        if (this.outputButton != null) drawButton(graphics, this.outputButton, mouseX, mouseY);
        int stored = (int) (ENERGY_H * Math.clamp((float) this.menu.energy() / CAPACITY, 0.0F, 1.0F));
        graphics.fillGradient(this.leftPos + ENERGY_X, this.topPos + ENERGY_Y + ENERGY_H - stored, this.leftPos + ENERGY_X + ENERGY_W,
                this.topPos + ENERGY_Y + ENERGY_H, 0xFFB51500, 0xFF600B00);
        tooltips(graphics, mouseX, mouseY);
    }

    /** {@code GuiSelectingList}: até seis operadores, a barra de rolar e o escolhido marcado por cima em laranja. */
    private void drawList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int perPage = perPage(), maxOffset = maxOffset();
        this.offset = Math.min(this.offset, maxOffset);
        boolean slider = maxOffset > 0;
        int x = this.leftPos + LIST_X, y = this.topPos + LIST_Y;
        int strWidth = LIST_W - PAD_LEFT - (slider ? 6 : 0);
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
        boolean hovered = this.listActive && mouseX >= x && mouseX < x + LIST_W && mouseY >= y && mouseY < y + LIST_H;
        int relativeY = mouseY - y;
        boolean hasTarget = false;
        for (int i = 0; i < Math.min(perPage, OPERATORS.length); i++) {
            int j = Math.min(this.offset + i, OPERATORS.length - 1);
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
            String text = OPERATORS[j].description().getString();
            if (text.length() > this.font.plainSubstrByWidth(text, strWidth).length()) {
                if (lineHovered && this.hoverTimer > 20) {
                    int textOffset = this.hoverTimer / 10 % text.length();
                    text = text.substring(textOffset) + " " + text.substring(0, textOffset);
                }
                text = this.font.plainSubstrByWidth(text, strWidth);
            }
            graphics.text(this.font, text, x + PAD_LEFT, y + PAD_TOP + LINE * i, color, true);
        }
        if (!hasTarget) {
            this.targetEntry = -1;
            this.hoverTimer = 0;
        }
        // no IE a marca não conta o recuo de cima da lista
        if (this.selected >= this.offset && this.selected - this.offset < perPage) {
            int yOff = (this.selected - this.offset) * LINE;
            graphics.fill(x, y + yOff, x + LIST_W, y + yOff + LINE, SELECTED);
        }
    }

    private int perPage() {
        return (LIST_H - PAD_TOP - PAD_BOTTOM) / LINE;
    }

    private int maxOffset() {
        return Math.max(0, OPERATORS.length - perPage());
    }

    private void drawButton(GuiGraphicsExtractor graphics, RegisterButton button, int mouseX, int mouseY) {
        int x = this.leftPos + button.x, y = this.topPos + button.y;
        boolean hovered = hovered(button, mouseX, mouseY);
        stretch(graphics, REGISTER_BUTTON, x, y, 18, 18, 18, 18);
        LogicCircuit.Register register = button.register();
        if (register.isColor()) {
            graphics.fill(x + 3, y + 3, x + 15, y + 15, 0xFF000000 | ChannelColors.diffuse(register.color()));
        } else {
            graphics.text(this.font, register.name(), x + 3, y + 5, hovered ? TEXT_HOVERED : TEXT_COLOR, false);
        }
    }

    private boolean hovered(RegisterButton button, double mouseX, double mouseY) {
        return isHovering(button.x, button.y, 18, 18, mouseX, mouseY);
    }

    private static void stretch(GuiGraphicsExtractor graphics, Identifier texture, int x, int y, int w, int h, int texW, int texH) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, 0, 0, w, h, texW, texH, texW, texH);
    }

    private void tooltips(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        for (RegisterButton button : this.inputButtons) {
            if (hovered(button, mouseX, mouseY)) lines.add(button.register().description());
        }
        if (this.outputButton != null && hovered(this.outputButton, mouseX, mouseY)) lines.add(this.outputButton.register().description());
        if (isHovering(ENERGY_X, ENERGY_Y, ENERGY_W, ENERGY_H, mouseX, mouseY)) {
            lines.add(Component.translatable("gui.industrialnexus.steelworks.flux", this.menu.energy(), CAPACITY));
        }
        if (isHovering(COPY_X, COPY_Y, COPY_W, COPY_H, mouseX, mouseY) && this.menu.getCarried().is(SWItems.LOGIC_CIRCUIT.get())) {
            lines.add(Component.translatable("desc.industrialnexus.info.circuit_table.copy").withStyle(ChatFormatting.GRAY));
        }
        // as casas vazias dizem o que vai nelas
        for (int i = 0; i <= CircuitTableBlockEntity.EDIT_SLOT; i++) {
            Slot slot = this.menu.slots.get(i);
            if (slot.hasItem() || !isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) continue;
            String key = i < CircuitTableBlockEntity.EDIT_SLOT ? CircuitTableBlockEntity.SLOT_TYPES[i] : "edit";
            lines.add(Component.translatable("desc.industrialnexus.info.circuit_table.slot." + key).withStyle(ChatFormatting.GRAY));
        }
        if (!lines.isEmpty()) graphics.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    /** {@code renderLabels}: os títulos do quadro e, ao lado das casas, quanto o circuito pede (verde se há, vermelho se falta). */
    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int light = 0xFF000000 | ChannelColors.text(DyeColor.LIGHT_GRAY);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.circuit_table.operator"), 76, 4, light);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.circuit_table.inputs"), 130, 8, light);
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.steelworks.circuit_table.outputs"), 130, 42, light);
        Optional<LogicCircuit.Instruction> instruction = instruction();
        boolean edit = this.menu.editInstruction() != null;
        for (int i = 0; i < CircuitTableBlockEntity.SLOT_TYPES.length; i++) {
            int amount = 0;
            DyeColor color = DyeColor.LIGHT_GRAY;
            if (instruction.isPresent() && !edit) {
                amount = instruction.get().ingredientAmount(i);
                color = this.menu.ingredient(i).getCount() >= amount ? DyeColor.GREEN : DyeColor.RED;
            }
            graphics.text(this.font, "x " + amount, 30, 18 + 20 * i, 0xFF000000 | ChannelColors.text(color));
        }
    }

    // ── entrada ────────────────────────────────────────────────────────────────────────

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x(), mouseY = event.y();
        if (this.name != null) {
            // no 26.4 as casas da bancada formam um grupo (SlotGroup) que cobre o campo e ficaria com o clique
            if (this.name.isMouseOver(mouseX, mouseY)) {
                this.name.mouseClicked(event, doubleClick);
                setFocused(this.name);
                return true;
            }
            if (this.name.isFocused()) setFocused(null);
        }
        // um circuito na mão, clicado no quadro, copia a instrução dele
        if (isHovering(COPY_X, COPY_Y, COPY_W, COPY_H, mouseX, mouseY) && this.menu.getCarried().is(SWItems.LOGIC_CIRCUIT.get())) {
            LogicCircuit.Instruction copied = this.menu.getCarried().get(SWComponents.CIRCUIT_INSTRUCTION.get());
            if (copied != null) {
                this.selected = copied.operator().ordinal();
                updateButtons();
                if (this.outputButton != null) this.outputButton.state = copied.output().ordinal();
                for (int i = 0; i < copied.inputs().size() && i < this.inputButtons.size(); i++) this.inputButtons.get(i).state = copied.inputs().get(i).ordinal();
                // no IE a cópia só chegava ao servidor no próximo clique
                updateInstruction();
                return true;
            }
        }
        if (event.button() == 0) {
            List<RegisterButton> buttons = new ArrayList<>(this.inputButtons);
            if (this.outputButton != null) buttons.add(this.outputButton);
            for (RegisterButton button : buttons) {
                if (!hovered(button, mouseX, mouseY)) continue;
                click();
                button.state = (button.state + 1) % REGISTERS.length;
                updateInstruction();
                return true;
            }
            if (this.listActive && isHovering(LIST_X, LIST_Y, LIST_W, LIST_H, mouseX, mouseY)) {
                double relativeY = mouseY - (this.topPos + LIST_Y);
                for (int i = 0; i < Math.min(perPage(), OPERATORS.length); i++) {
                    if (relativeY >= i * LINE && relativeY < (i + 1) * LINE) {
                        click();
                        this.selected = this.offset + i;
                        updateButtons();
                        updateInstruction();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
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

    /** Com o nome em edição, as teclas vão para ele (senão o E fecharia a tela); o Esc ainda fecha. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.name != null && this.name.isFocused() && event.key() != 256 && (this.name.keyPressed(event) || this.name.canConsumeInput())) return true;
        return super.keyPressed(event);
    }

    /** Sobre um botão: 0 a 7 é o registro; uma letra roda pelas cores cujo nome começa com ela. */
    @Override
    public boolean charTyped(CharacterEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        List<RegisterButton> buttons = new ArrayList<>(this.inputButtons);
        if (this.outputButton != null) buttons.add(this.outputButton);
        for (RegisterButton button : buttons) {
            if (hovered(button, mouseX, mouseY)) return typed(button, event.codepoint());
        }
        return super.charTyped(event);
    }

    private boolean typed(RegisterButton button, int codepoint) {
        int character = Character.toLowerCase(codepoint);
        if (Character.isDigit(character)) {
            int number = Character.digit(character, 10);
            if (number >= 0 && number < 8) {
                button.state = LogicCircuit.Register.COLORS + number;
                updateInstruction();
                return true;
            }
        } else if (Character.isAlphabetic(character)) {
            List<Integer> options = new ArrayList<>();
            for (DyeColor dye : DyeColor.values()) {
                String translated = Component.translatable("color.minecraft." + dye.getName()).getString().toLowerCase();
                if (!translated.isEmpty() && translated.codePointAt(0) == character) options.add(dye.getId());
            }
            if (!options.isEmpty()) {
                int next = (options.indexOf(button.state) + 1) % options.size();
                button.state = options.get(next);
                updateInstruction();
                return true;
            }
        }
        return false;
    }
}
