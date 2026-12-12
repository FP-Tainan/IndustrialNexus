package net.industrialnexus.steelworks.client.screen;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.item.tool.ConfigurableTool;
import net.industrialnexus.steelworks.network.ToolConfigPayload;
import net.industrialnexus.steelworks.menu.WorkbenchMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Tela da prancheta ({@code ModWorkbenchScreen}): o fundo do IE não tem os espaços desenhados, cada um é pintado por
 * cima; as saídas que ainda não dão para fazer aparecem apagadas, com as entradas na dica. Com uma ferramenta, as casas
 * dela no lugar das entradas.
 */
public class WorkbenchScreen extends SWScreen<WorkbenchMenu> {
    private static final Identifier PAGE_LEFT = Steelworks.id("textures/gui/steelworks/sprites/mod_workbench/page_left.png");
    private static final Identifier PAGE_RIGHT = Steelworks.id("textures/gui/steelworks/sprites/mod_workbench/page_right.png");
    /** Cores do espaço pintado ({@code GuiHelper.drawSlot}): borda escura, meio e borda clara. */
    private static final int SLOT_DARK = 0x77222222;
    private static final int SLOT_MAIN = 0x77444444;
    private static final int SLOT_LIGHT = 0x77999999;
    /** O véu sobre a saída que falta ({@code guiGhostRecipeOverlay}). */
    private static final int GHOST = 0xBB333333;

    public WorkbenchScreen(WorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "workbench", 176, 168);
        // o IE calcula a linha do inventário antes de crescer a tela (166 - 91)
        this.inventoryLabelY = 75;
    }

    /** A disposição das casas da ferramenta que os quadros da tela conhecem. */
    private int toolLayout = -1;

    /**
     * Na 26.4 a tela guarda um quadro ({@code SlotWidget}) por casa, feito na abertura; as casas da ferramenta são
     * trocadas quando a ferramenta muda (e a sincronização só chega depois de a tela abrir), então os quadros são refeitos.
     */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (this.toolLayout != this.menu.toolLayout()) {
            this.toolLayout = this.menu.toolLayout();
            updateSlotWidgets();
        }
        Item tool = this.menu.getSlot(0).getItem().getItem();
        if (tool != this.configItem) rebuildConfig();
    }

    @Override
    protected void init() {
        super.init();
        this.toolLayout = this.menu.toolLayout();
        this.sliders.clear();
        rebuildConfig();
    }

    // ── ajuste da ferramenta ({@code ToolModificationScreen}) ───────────────────────────────────

    /** O item cujas opções estão na tela (refeitas quando é outro). */
    private Item configItem;
    private final List<RedstoneConfigScreen.ConfigSlider> sliders = new ArrayList<>();
    /** O último recado mandado ({@code lastMessage}): a barra arrastada não repete o mesmo valor. */
    private ToolConfigPayload lastMessage;

    /** As caixinhas leem a pilha a cada quadro; as barras são refeitas quando a ferramenta muda. */
    private void rebuildConfig() {
        for (RedstoneConfigScreen.ConfigSlider slider : this.sliders) removeWidget(slider);
        this.sliders.clear();
        ItemStack stack = this.menu.getSlot(0).getItem();
        this.configItem = stack.getItem();
        if (!(stack.getItem() instanceof ConfigurableTool tool)) return;
        for (ConfigurableTool.FloatOption option : tool.floatOptions(stack)) {
            Component name = tool.optionName(stack, option.name(), true);
            int min = Math.round(option.min() * 100), max = Math.round(option.max() * 100);
            RedstoneConfigScreen.ConfigSlider slider = new RedstoneConfigScreen.ConfigSlider(this.leftPos + option.x(), this.topPos + option.y(), 80,
                    min, max, Math.round(option.value() * 100), value -> Component.empty().append(name).append(" " + value + "%"),
                    value -> sendChange(option.name(), true, value / 100.0F));
            this.sliders.add(slider);
            addRenderableWidget(slider);
        }
    }

    /** {@code sendChange}: muda a pilha da tela na hora e manda o mesmo ao servidor. */
    private void sendChange(String key, boolean isFloat, float value) {
        ItemStack stack = this.menu.getSlot(0).getItem();
        if (!(stack.getItem() instanceof ConfigurableTool tool)) return;
        tool.applyOption(stack, key, isFloat ? (Object) value : (Object) (value != 0.0F));
        ToolConfigPayload message = new ToolConfigPayload(this.menu.containerId, key, isFloat, value);
        if (!message.equals(this.lastMessage)) ClientPlayNetworking.send(message);
        this.lastMessage = message;
    }

    /** {@code GuiButtonCheckbox}: a caixinha de 8 com o ✔ e o nome à direita. */
    private void drawCheckboxes(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        ItemStack stack = this.menu.getSlot(0).getItem();
        if (!(stack.getItem() instanceof ConfigurableTool tool)) return;
        for (ConfigurableTool.BooleanOption option : tool.booleanOptions(stack)) {
            int x = this.leftPos + option.x(), y = this.topPos + option.y();
            boolean hovered = mouseX >= x && mouseY >= y && mouseX < x + 8 && mouseY < y + 8;
            int color = hovered ? 0xFFF78034 : 0xFFE0E0E0;
            graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, CHECKBOX, x, y, 0, 0, 8, 8, 8, 8);
            if (option.value()) graphics.centeredText(this.font, "✔", x + 4, y - 2, color);
            graphics.text(this.font, tool.optionName(stack, option.name(), false), x + 9, y + 1, color, false);
        }
    }

    private static final Identifier CHECKBOX = RedstoneConfigScreen.sprite("hud/checkbox");

    private boolean paged() {
        return this.menu.recipes().size() > WorkbenchMenu.PER_PAGE;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int count = this.menu.recipes().size();
        for (int i = 0; i < WorkbenchMenu.OWN_SLOTS; i++) {
            Slot slot = this.menu.getSlot(i);
            if (slot instanceof WorkbenchMenu.OutputSlot output && (output.index() >= count || !this.menu.onPage(output.index()))) continue;
            // com uma ferramenta, só as casas dela ({@code AlwaysEmptySlot} não se desenha)
            if (slot instanceof WorkbenchMenu.ToolSlot && !slot.isActive()) continue;
            if (i >= WorkbenchMenu.FIRST_INPUT && i < WorkbenchMenu.FIRST_OUTPUT && this.menu.inputsHidden()) continue;
            drawSlot(graphics, this.leftPos + slot.x, this.topPos + slot.y);
        }
        drawCheckboxes(graphics, graphics.mouseX(), graphics.mouseY());
        if (paged()) {
            blit(graphics, PAGE_LEFT, 118, 9, 0, 0, 18, 12, 18, 12);
            blit(graphics, PAGE_RIGHT, 154, 9, 0, 0, 18, 12, 18, 12);
        }
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        for (int i = WorkbenchMenu.FIRST_OUTPUT; i < WorkbenchMenu.FIRST_TOOL; i++) {
            WorkbenchMenu.OutputSlot slot = (WorkbenchMenu.OutputSlot) this.menu.getSlot(i);
            SWRecipes.Blueprint recipe = this.menu.recipe(slot.index());
            if (recipe == null || !this.menu.onPage(slot.index()) || slot.hasItem()) continue;
            int x = this.leftPos + slot.x, y = this.topPos + slot.y;
            graphics.fakeItem(recipe.output(), x, y);
            graphics.fill(x, y, x + 16, y + 16, GHOST);
            if (isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(this.font, ghostTooltip(recipe), mouseX, mouseY);
            }
        }
    }

    /** {@code GuiHelper.drawSlot} de 16×16: borda escura em cima e à esquerda, clara embaixo e à direita. */
    private static void drawSlot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y - 1, x + 16, y, SLOT_DARK);
        graphics.fill(x - 1, y - 1, x, y + 16, SLOT_DARK);
        graphics.fill(x, y, x + 16, y + 16, SLOT_MAIN);
        graphics.fill(x, y + 16, x + 17, y + 17, SLOT_LIGHT);
        graphics.fill(x + 16, y, x + 17, y + 16, SLOT_LIGHT);
    }

    /** {@code BlueprintOutputArea}: o nome do resultado e, em cinza, quanto de cada entrada; etiqueta mostra um item por vez. */
    private List<Component> ghostTooltip(SWRecipes.Blueprint recipe) {
        List<Component> lines = new ArrayList<>();
        ItemStack output = recipe.output();
        lines.add(output.getHoverName().copy().withStyle(output.getRarity().color()));
        int tick = this.minecraft.player == null ? 0 : this.minecraft.player.tickCount;
        for (SWRecipes.SizedInput input : recipe.inputs()) {
            List<ItemStack> examples = input.examples();
            if (examples.isEmpty()) continue;
            ItemStack example = examples.get(tick / 20 % examples.size());
            lines.add(Component.literal(input.count() + "x ").append(example.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        ItemStack stack = this.menu.getSlot(0).getItem();
        if (event.button() == 0 && stack.getItem() instanceof ConfigurableTool tool) {
            for (ConfigurableTool.BooleanOption option : tool.booleanOptions(stack)) {
                int x = this.leftPos + option.x(), y = this.topPos + option.y();
                if (event.x() >= x && event.y() >= y && event.x() < x + 8 && event.y() < y + 8) {
                    this.minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK));
                    sendChange(option.name(), false, option.value() ? 0.0F : 1.0F);
                    return true;
                }
            }
        }
        if (paged() && event.button() == 0) {
            int button = isHovering(118, 9, 18, 12, event.x(), event.y()) ? WorkbenchMenu.BUTTON_PREVIOUS
                    : isHovering(154, 9, 18, 12, event.x(), event.y()) ? WorkbenchMenu.BUTTON_NEXT : 0;
            if (button != 0) {
                this.menu.clickMenuButton(this.minecraft.player, button);
                this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, button);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
