package net.industrialnexus.storage.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.storage.disk.DiskContents;
import net.industrialnexus.storage.disk.FluidContents;
import net.industrialnexus.storage.menu.TerminalFluidPayload;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.industrialnexus.storage.menu.TerminalActionPayload;
import net.industrialnexus.storage.menu.TerminalMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Tela do terminal de armazenamento, desenhada por código: o título e a busca no cabeçalho (um {@code @} na frente
 * procura pelo mod), uma grade de 9 colunas com tudo o que a rede guarda, a barra de rolagem à direita, o inventário
 * do jogador embaixo e, do lado de fora à esquerda, os botões de ordem, de visão, de sentido e de foco da busca.
 */
public class TerminalScreen<M extends TerminalMenu> extends AbstractContainerScreen<M> {
    private static final int TEXT = 0xFF404040;
    private static final int BAR_X = 175;
    private static final int BAR_WIDTH = 7;
    private static final net.minecraft.resources.Identifier TERMINAL_SHEET =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("industrialnexus", "textures/gui/storage/terminal.png");

    /** A folha de textura desta tela. */
    protected net.minecraft.resources.Identifier sheet() {
        return TERMINAL_SHEET;
    }

    /** Altura do pé da folha (o inventário do jogador e o que mais houver embaixo da grade). */
    protected int footHeight() {
        return 99;
    }
    private static final int THUMB_HEIGHT = 15;

    /** Uma casa da grade: o item pronto para desenhar, a quantidade na rede e o nome já em minúsculas para a busca. */
    private record Shown(ItemVariant variant, ItemStack stack, long amount, String name, String namespace, boolean craftable,
                         @Nullable FluidVariant fluid) {}

    private static final int TOOL_SIZE = 16;
    private static final int TOOL_PITCH = 20;
    private static final int TOOLS = 4;
    private static final int SORT_NAME = 0, SORT_AMOUNT = 1, SORT_MOD = 2;
    private static final int VIEW_ALL = 0, VIEW_STORED = 1, VIEW_CRAFTABLE = 2;
    // as escolhas dos botões valem para todos os terminais, até fechar o jogo
    private static int sortBy = SORT_NAME;
    private static int view = VIEW_ALL;
    private static boolean ascending = true;
    private static boolean autoFocus;

    /** A aba de estado da fabricação, no canto de cima à direita, e o quadro que ela abre por cima da grade. */
    private static final int TAB_X = 171, TAB_Y = -17, TAB_SIZE = 20;
    private boolean statusOpen;

    private boolean overTab(double mouseX, double mouseY) {
        double x = mouseX - this.leftPos - TAB_X, y = mouseY - this.topPos - TAB_Y;
        return x >= 0 && x < TAB_SIZE && y >= 0 && y < TAB_SIZE;
    }

    /** O botão de cancelar do quadro de estado: embaixo, à direita. */
    private boolean overCancel(double mouseX, double mouseY) {
        double x = mouseX - this.leftPos - 108, y = mouseY - this.topPos - (TerminalMenu.GRID_Y + this.menu.rows() * 18 - 15);
        return this.statusOpen && x >= 0 && x < 60 && y >= 0 && y < 12;
    }

    private void status(GuiGraphicsExtractor graphics, int x, int y) {
        int top = y + TerminalMenu.GRID_Y - 1, height = this.menu.rows() * 18;
        graphics.fill(x + 7, top, x + 7 + 9 * 18, top + height, 0xFF373737);
        graphics.fill(x + 8, top + 1, x + 6 + 9 * 18, top + height - 1, 0xFFAEB0C8);
        graphics.text(this.font, Component.translatable("gui.industrialnexus.terminal.status"), x + 11, top + 4, TEXT, false);
        List<DiskContents.Entry> queue = this.menu.queue();
        if (queue.isEmpty()) {
            graphics.text(this.font, Component.translatable("gui.industrialnexus.terminal.status.idle"), x + 11, top + 18, 0xFF5A5A6A, false);
        }
        int lines = Math.max(1, (height - 34) / 18);
        for (int i = 0; i < Math.min(queue.size(), lines * 2); i++) {
            int cellX = x + 11 + (i % 2) * 78, cellY = top + 16 + (i / 2) * 18;
            graphics.item(queue.get(i).variant().toStack(), cellX, cellY);
            graphics.text(this.font, "×" + String.format("%,d", queue.get(i).amount()), cellX + 20, cellY + 4, TEXT, false);
        }
        if (queue.size() > lines * 2) {
            graphics.text(this.font, "+" + (queue.size() - lines * 2), x + 11, top + height - 13, 0xFF5A5A6A, false);
        }
        boolean hover = overCancel(graphics.mouseX(), graphics.mouseY());
        int bx = x + 108, by = top + height - 14;
        graphics.fill(bx, by, bx + 60, by + 12, 0xFF000000);
        graphics.fill(bx + 1, by + 1, bx + 59, by + 11, queue.isEmpty() ? 0xFF8B8B8B : hover ? 0xFFE4E4F0 : 0xFFC6C6C6);
        Component label = Component.translatable("gui.industrialnexus.network.cancel");
        graphics.text(this.font, label, bx + (60 - this.font.width(label)) / 2, by + 2, TEXT, false);
    }

    private final List<Shown> shown = new ArrayList<>();
    private EditBox search;
    private String query = "";
    private int seenRevision = -1;
    private int scrollRow;

    public TerminalScreen(M menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TerminalMenu.WIDTH, menu.inventoryY() + 82);
    }

    @Override
    protected void init() {
        super.init();
        this.search = new EditBox(this.font, this.leftPos + 81, this.topPos + 5, 87, 10,
                Component.translatable("gui.industrialnexus.terminal.search"));
        this.search.setHint(Component.translatable("gui.industrialnexus.terminal.search").withStyle(ChatFormatting.DARK_GRAY));
        this.search.setMaxLength(40);
        this.search.setValue(this.query);
        this.search.setResponder(value -> {
            this.query = value.toLowerCase(Locale.ROOT).trim();
            this.seenRevision = -1;
            this.scrollRow = 0;
        });
        addRenderableWidget(this.search);
        if (autoFocus) {
            setFocused(this.search);
            this.search.setFocused(true);
        }
    }

    private int toolX() {
        return this.leftPos - TOOL_SIZE - 2;
    }

    private int toolY(int index) {
        return this.topPos + 20 + index * TOOL_PITCH;
    }

    /** O botão da esquerda debaixo do ponto, de 0 a 3, ou -1. */
    private int toolAt(double mouseX, double mouseY) {
        if (mouseX < toolX() || mouseX >= toolX() + TOOL_SIZE) return -1;
        for (int index = 0; index < TOOLS; index++) {
            if (mouseY >= toolY(index) && mouseY < toolY(index) + TOOL_SIZE) return index;
        }
        return -1;
    }

    private void pressTool(int index) {
        switch (index) {
            case 0 -> sortBy = (sortBy + 1) % 3;
            case 1 -> view = (view + 1) % 3;
            case 2 -> ascending = !ascending;
            default -> autoFocus = !autoFocus;
        }
        this.seenRevision = -1;
        this.scrollRow = 0;
    }

    private List<Component> toolTooltip(int index) {
        String title = switch (index) {
            case 0 -> "sort";
            case 1 -> "view";
            case 2 -> "direction";
            default -> "focus";
        };
        String value = switch (index) {
            case 0 -> sortBy == SORT_NAME ? "sort.name" : sortBy == SORT_AMOUNT ? "sort.amount" : "sort.mod";
            case 1 -> view == VIEW_ALL ? "view.all" : view == VIEW_STORED ? "view.stored" : "view.craftable";
            case 2 -> ascending ? "direction.up" : "direction.down";
            default -> autoFocus ? "focus.auto" : "focus.manual";
        };
        return List.of(Component.translatable("gui.industrialnexus.terminal." + title),
                Component.translatable("gui.industrialnexus.terminal." + value).withStyle(ChatFormatting.GRAY));
    }

    /** Um botão da esquerda: uma chapa pequena com um desenho que muda conforme a escolha. */
    private void tool(GuiGraphicsExtractor graphics, int index, boolean hovered) {
        int x = toolX();
        int y = toolY(index);
        graphics.fill(x, y, x + TOOL_SIZE, y + TOOL_SIZE, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + TOOL_SIZE - 1, y + TOOL_SIZE - 1, hovered ? 0xFFE4E4F0 : 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + TOOL_SIZE - 2, y + 2, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 2, y + TOOL_SIZE - 2, 0xFFFFFFFF);
        graphics.fill(x + 2, y + TOOL_SIZE - 2, x + TOOL_SIZE - 1, y + TOOL_SIZE - 1, 0xFF555555);
        graphics.fill(x + TOOL_SIZE - 2, y + 2, x + TOOL_SIZE - 1, y + TOOL_SIZE - 1, 0xFF555555);
        int ink = 0xFF303030;
        switch (index) {
            case 0 -> {
                String glyph = sortBy == SORT_NAME ? "Az" : sortBy == SORT_AMOUNT ? "#" : "@";
                graphics.text(this.font, glyph, x + (TOOL_SIZE - this.font.width(glyph)) / 2 + 1, y + 4, ink, false);
            }
            case 1 -> {
                // uma caixa (guardados) e um martelo (fabricáveis); cada um apaga quando está de fora
                int box = view == VIEW_CRAFTABLE ? 0xFF9A9A9A : ink;
                int hammer = view == VIEW_STORED ? 0xFF9A9A9A : 0xFF1B6F7D;
                graphics.fill(x + 3, y + 8, x + 9, y + 13, box);
                graphics.fill(x + 4, y + 9, x + 8, y + 12, 0xFFC6C6C6);
                graphics.fill(x + 3, y + 6, x + 9, y + 8, box);
                graphics.fill(x + 9, y + 3, x + 13, y + 6, hammer);
                graphics.fill(x + 10, y + 6, x + 12, y + 12, hammer);
            }
            case 2 -> {
                // uma seta para cima ou para baixo
                graphics.fill(x + 7, y + 4, x + 9, y + 12, ink);
                for (int step = 0; step < 3; step++) {
                    int row = ascending ? y + 3 + step : y + 12 - step;
                    graphics.fill(x + 7 - step, row, x + 9 + step, row + 1, ink);
                }
            }
            default -> {
                // uma lupa; com o foco automático, um traço de cursor ao lado
                graphics.fill(x + 4, y + 3, x + 9, y + 4, ink);
                graphics.fill(x + 4, y + 8, x + 9, y + 9, ink);
                graphics.fill(x + 3, y + 4, x + 4, y + 8, ink);
                graphics.fill(x + 9, y + 4, x + 10, y + 8, ink);
                for (int step = 0; step < 3; step++) graphics.fill(x + 9 + step, y + 9 + step, x + 11 + step, y + 10 + step, ink);
                if (autoFocus) graphics.fill(x + 12, y + 3, x + 13, y + 8, 0xFF1B6F7D);
            }
        }
    }

    /** Refaz a lista mostrada quando o servidor mandou outra ou a busca mudou. */
    private void refresh() {
        if (this.seenRevision == this.menu.revision()) return;
        this.seenRevision = this.menu.revision();
        this.shown.clear();
        boolean byMod = this.query.startsWith("@");
        String wanted = byMod ? this.query.substring(1) : this.query;
        List<DiskContents.Entry> entries = new ArrayList<>(this.menu.entries());
        // o que a rede sabe fabricar e não tem aparece com quantidade zero
        for (ItemVariant variant : this.menu.craftable()) {
            if (entries.stream().noneMatch(entry -> entry.variant().equals(variant))) entries.add(new DiskContents.Entry(variant, 0));
        }
        for (DiskContents.Entry entry : entries) {
            ItemStack stack = entry.variant().toStack();
            String name = stack.getHoverName().getString().toLowerCase(Locale.ROOT);
            String namespace = BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
            if (!wanted.isEmpty() && !(byMod ? namespace : name).contains(wanted)) continue;
            boolean craftable = this.menu.craftable().contains(entry.variant());
            if (view == VIEW_STORED && entry.amount() <= 0 || view == VIEW_CRAFTABLE && !craftable) continue;
            this.shown.add(new Shown(entry.variant(), stack, entry.amount(), name, namespace, craftable, null));
        }
        // fluidos entram na mesma grade, com o balde deles de figura e a quantidade em baldes
        for (FluidContents.Entry entry : view == VIEW_CRAFTABLE ? List.<FluidContents.Entry>of() : this.menu.fluids()) {
            String name = FluidVariantAttributes.getName(entry.variant()).getString().toLowerCase(Locale.ROOT);
            String namespace = BuiltInRegistries.FLUID.getKey(entry.variant().getFluid()).getNamespace();
            if (!wanted.isEmpty() && !(byMod ? namespace : name).contains(wanted)) continue;
            Item bucket = BuiltInRegistries.ITEM.getOptional(entry.variant().getFluid().getBucket()).orElse(Items.AIR);
            this.shown.add(new Shown(ItemVariant.blank(), new ItemStack(bucket == Items.AIR ? Items.BUCKET : bucket),
                    entry.amount(), name, namespace, false, entry.variant()));
        }
        Comparator<Shown> order = switch (sortBy) {
            case SORT_AMOUNT -> Comparator.comparingLong(Shown::amount).thenComparing(Shown::name);
            case SORT_MOD -> Comparator.comparing(Shown::namespace).thenComparing(Shown::name);
            default -> Comparator.comparing(Shown::name).thenComparing(Shown::namespace);
        };
        this.shown.sort(ascending ? order : order.reversed());
        this.scrollRow = Math.clamp(this.scrollRow, 0, maxScroll());
    }

    private int barHeight() {
        return this.menu.rows() * 18;
    }

    private int maxScroll() {
        return Math.max(0, (this.shown.size() + TerminalMenu.COLUMNS - 1) / TerminalMenu.COLUMNS - this.menu.rows());
    }

    /** A casa da grade debaixo do ponto, de 0 a 53, ou -1 fora da grade. */
    private int cellAt(double mouseX, double mouseY) {
        double x = mouseX - this.leftPos - TerminalMenu.GRID_X;
        double y = mouseY - this.topPos - TerminalMenu.GRID_Y;
        if (x < 0 || y < 0 || x >= TerminalMenu.COLUMNS * 18 || y >= this.menu.rows() * 18) return -1;
        return (int) (y / 18) * TerminalMenu.COLUMNS + (int) (x / 18);
    }

    private @Nullable Shown shownAt(int cell) {
        int index = cell < 0 ? -1 : this.scrollRow * TerminalMenu.COLUMNS + cell;
        return index >= 0 && index < this.shown.size() ? this.shown.get(index) : null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        refresh();
        super.extractRenderState(graphics);
        Shown hovered = this.statusOpen ? null : shownAt(cellAt(graphics.mouseX(), graphics.mouseY()));
        int tool = toolAt(graphics.mouseX(), graphics.mouseY());
        if (overTab(graphics.mouseX(), graphics.mouseY())) {
            graphics.setComponentTooltipForNextFrame(this.font, List.of(Component.translatable("gui.industrialnexus.terminal.status"),
                    Component.translatable("gui.industrialnexus.network.queue", this.menu.queue().stream().mapToLong(DiskContents.Entry::amount).sum())
                            .withStyle(ChatFormatting.GRAY)), graphics.mouseX(), graphics.mouseY());
        } else if (tool >= 0) {
            graphics.setComponentTooltipForNextFrame(this.font, toolTooltip(tool), graphics.mouseX(), graphics.mouseY());
        } else if (hovered != null && hovered.fluid() != null) {
            List<Component> lines = new ArrayList<>();
            lines.add(FluidVariantAttributes.getName(hovered.fluid()));
            lines.add(Component.translatable("gui.industrialnexus.terminal.stored_fluid",
                    String.format("%,d", hovered.amount() / 81)).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.industrialnexus.terminal.fluid_hint").withStyle(ChatFormatting.AQUA));
            graphics.setComponentTooltipForNextFrame(this.font, lines, graphics.mouseX(), graphics.mouseY());
        } else if (hovered != null && this.menu.getCarried().isEmpty()) {
            List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(this.minecraft, hovered.stack()));
            lines.add(Component.translatable("gui.industrialnexus.terminal.stored", String.format("%,d", hovered.amount()))
                    .withStyle(ChatFormatting.GRAY));
            if (hovered.craftable()) lines.add(Component.translatable("gui.industrialnexus.terminal.craft_hint").withStyle(ChatFormatting.AQUA));
            graphics.setComponentTooltipForNextFrame(this.font, lines, graphics.mouseX(), graphics.mouseY());
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        int x = this.leftPos;
        int y = this.topPos;
        boolean sheet = textured();
        if (this.menu.viewSlots() > 0) {
            // o painel dos Discos de Visão, ao lado direito da tela
            panel(graphics, x + TerminalMenu.WIDTH + 1, y + TerminalMenu.VIEW_Y - 5, 24, this.menu.viewSlots() * 18 + 10);
            for (int i = 0; i < this.menu.viewSlots(); i++) slot(graphics, x + TerminalMenu.VIEW_X - 1, y + TerminalMenu.VIEW_Y - 1 + i * 18);
        }
        if (sheet) {
            // cabeçalho, uma fatia por linha da grade e o pé com o inventário, como a folha do original manda
            var pipeline = net.minecraft.client.gui.GuiPipeline.TEXTURED;
            net.minecraft.resources.Identifier SHEET = sheet();
            graphics.blit(pipeline, SHEET, x, y, 0, 0, 195, 17, 256, 256);
            for (int row = 0; row < this.menu.rows(); row++) {
                int v = row == 0 ? 17 : row == this.menu.rows() - 1 ? 53 : 35;
                graphics.blit(pipeline, SHEET, x, y + 17 + row * 18, 0, v, 195, 18, 256, 256);
            }
            graphics.blit(pipeline, SHEET, x, y + 17 + this.menu.rows() * 18, 0, 71, 195, footHeight(), 256, 256);
        } else {
            panel(graphics, x, y, TerminalMenu.WIDTH, this.imageHeight);
        }
        int hoveredTool = toolAt(graphics.mouseX(), graphics.mouseY());
        for (int index = 0; index < TOOLS; index++) tool(graphics, index, index == hoveredTool);

        int hoveredCell = cellAt(graphics.mouseX(), graphics.mouseY());
        for (int cell = 0; cell < TerminalMenu.COLUMNS * this.menu.rows(); cell++) {
            int cellX = x + TerminalMenu.GRID_X + (cell % TerminalMenu.COLUMNS) * 18;
            int cellY = y + TerminalMenu.GRID_Y + (cell / TerminalMenu.COLUMNS) * 18;
            if (!sheet) slot(graphics, cellX - 1, cellY - 1);
            Shown entry = shownAt(cell);
            if (entry != null) {
                graphics.item(entry.stack(), cellX, cellY);
                if (entry.fluid() == null) {
                    amount(graphics, entry.amount(), cellX, cellY);
                } else {
                    // uma gota azul no canto marca que é fluido, e a quantidade vai em baldes
                    graphics.fill(cellX, cellY + 12, cellX + 4, cellY + 16, 0xFF1B4FA8);
                    graphics.fill(cellX + 1, cellY + 13, cellX + 3, cellY + 15, 0xFF3F8CFF);
                    small(graphics, buckets(entry.amount()), cellX, cellY);
                }
                // um canto azul marca o que a rede sabe fabricar
                if (entry.craftable()) {
                    graphics.fill(cellX, cellY, cellX + 4, cellY + 1, 0xFF27C4D8);
                    graphics.fill(cellX, cellY, cellX + 1, cellY + 4, 0xFF27C4D8);
                }
            }
            if (cell == hoveredCell && this.menu.online()) graphics.fill(cellX, cellY, cellX + 16, cellY + 16, 0x80FFFFFF);
        }
        if (!this.menu.online()) {
            int gridX = x + TerminalMenu.GRID_X - 1;
            int gridY = y + TerminalMenu.GRID_Y - 1;
            graphics.fill(gridX, gridY, gridX + TerminalMenu.COLUMNS * 18, gridY + this.menu.rows() * 18, 0xC0101010);
            graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.terminal.offline"),
                    gridX + TerminalMenu.COLUMNS * 9, gridY + this.menu.rows() * 9 - 4, 0xFFFF6060);
        }

        // barra de rolagem: trilho escuro e um cursor que anda conforme a linha de cima
        int barX = x + BAR_X;
        int barY = y + TerminalMenu.GRID_Y - 1;
        if (!sheet) {
            graphics.fill(barX, barY, barX + BAR_WIDTH, barY + barHeight(), 0xFF373737);
            graphics.fill(barX + 1, barY + 1, barX + BAR_WIDTH - 1, barY + barHeight() - 1, 0xFF8B8B8B);
        }
        int max = maxScroll();
        int thumbY = barY + 1 + (max == 0 ? 0 : (barHeight() - 2 - THUMB_HEIGHT) * this.scrollRow / max);
        int thumb = max == 0 ? 0xFF6E6E6E : 0xFFC6C6C6;
        graphics.fill(barX + 1, thumbY, barX + BAR_WIDTH - 1, thumbY + THUMB_HEIGHT, 0xFF000000);
        graphics.fill(barX + 2, thumbY + 1, barX + BAR_WIDTH - 2, thumbY + THUMB_HEIGHT - 1, thumb);

        for (int row = 0; row < 3 && !sheet; row++) {
            for (int col = 0; col < 9; col++) slot(graphics, x + 7 + col * 18, y + this.menu.inventoryY() - 1 + row * 18);
        }
        for (int col = 0; col < 9 && !sheet; col++) slot(graphics, x + 7 + col * 18, y + this.menu.inventoryY() + 57);
        // a aba: uma chapa com um martelo; acesa quando há fila
        boolean busy = !this.menu.queue().isEmpty();
        int tx = x + TAB_X, ty = y + TAB_Y;
        panel(graphics, tx, ty, TAB_SIZE, TAB_SIZE);
        int ink = this.statusOpen ? 0xFF1B6F7D : 0xFF303030;
        graphics.fill(tx + 5, ty + 5, tx + 13, ty + 9, ink);
        graphics.fill(tx + 8, ty + 9, tx + 10, ty + 15, ink);
        if (busy) graphics.fill(tx + 14, ty + 4, tx + 17, ty + 7, 0xFF2FBF4F);
        if (this.statusOpen) status(graphics, x, y);
        extractExtras(graphics, x, y);
    }

    /** O fundo vem da folha de textura? O terminal de fabricação, que tem outra arrumação, ainda desenha o seu. */
    protected boolean textured() {
        return true;
    }

    /** O que cada terminal desenha a mais no fundo (a bancada do terminal de fabricação). */
    protected void extractExtras(GuiGraphicsExtractor graphics, int x, int y) {
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        graphics.text(this.font, shortTitle(), 8, 7, TEXT, false);
        // o aviso do servidor aparece por cima do painel, para não disputar lugar com a busca
        Component notice = this.menu.notice();
        if (!notice.getString().isEmpty()) graphics.text(this.font, notice, 2, -11, 0xFF8AF0FF, true);
        graphics.text(this.font, this.playerInventoryTitle, 8, this.menu.inventoryY() - 11, TEXT, false);
    }

    /** O título curto do cabeçalho, que divide a linha com a busca. */
    protected Component shortTitle() {
        return Component.translatable("gui.industrialnexus.terminal.title");
    }

    /** Quantidade no canto da casa: até 999 no tamanho do jogo; acima disso abreviada e em letra pequena. */
    private void amount(GuiGraphicsExtractor graphics, long amount, int x, int y) {
        if (amount <= 1) return;
        String text = abbreviate(amount);
        if (amount <= 999) {
            graphics.text(this.font, text, x + 17 - this.font.width(text), y + 9, 0xFFFFFFFF, true);
            return;
        }
        small(graphics, text, x, y);
    }

    /** Texto em letra pequena no canto de baixo, à direita, da casa. */
    private void small(GuiGraphicsExtractor graphics, String text, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + 16 - this.font.width(text) * 0.5F, y + 12);
        graphics.pose().scale(0.5F, 0.5F);
        graphics.text(this.font, text, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popMatrix();
    }

    /** Gotas em baldes: 40.500 → 0.5B, 810.000 → 10B, e daí para cima abreviado. */
    static String buckets(long droplets) {
        if (droplets < 81_000) return String.format(Locale.ROOT, "%.1fB", Math.floor(droplets / 8_100.0) / 10);
        return abbreviate(droplets / 81_000) + "B";
    }

    /** 1.234 → 1.2k, 56.789 → 56k, 1.234.567 → 1.2M, e assim até B. */
    static String abbreviate(long amount) {
        if (amount < 1_000) return Long.toString(amount);
        String[] units = {"k", "M", "B", "T"};
        double value = amount;
        int unit = -1;
        while (value >= 1_000 && unit < units.length - 1) {
            value /= 1_000;
            unit++;
        }
        return value < 10 ? String.format(Locale.ROOT, "%.1f%s", Math.floor(value * 10) / 10, units[unit])
                : String.format(Locale.ROOT, "%d%s", (long) value, units[unit]);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int tool = toolAt(event.x(), event.y());
        if (tool >= 0) {
            pressTool(tool);
            return true;
        }
        if (overTab(event.x(), event.y())) {
            this.statusOpen = !this.statusOpen;
            return true;
        }
        if (overCancel(event.x(), event.y())) {
            ClientPlayNetworking.send(new TerminalActionPayload(this.menu.containerId, TerminalActionPayload.CANCEL_QUEUE, Optional.empty()));
            return true;
        }
        int cell = this.statusOpen ? -1 : cellAt(event.x(), event.y());
        if (cell >= 0 && (event.isLeftMouse() || event.isRightMouse())) {
            setFocused(null);
            Shown entry = shownAt(cell);
            boolean carrying = !this.menu.getCarried().isEmpty();
            if (entry != null && entry.fluid() != null) {
                ClientPlayNetworking.send(new TerminalFluidPayload(this.menu.containerId, entry.fluid()));
                return true;
            }
            if (entry == null && !carrying) return true;
            // Ctrl + clique, ou clique simples no que a rede não tem: pede a fabricação
            boolean craft = entry != null && entry.craftable() && !carrying && (event.hasControlDown() || entry.amount() == 0);
            int action = craft ? (event.isRightMouse() ? TerminalActionPayload.CRAFT_STACK : TerminalActionPayload.CRAFT_ONE)
                    : event.hasShiftDown() && !carrying ? TerminalActionPayload.SHIFT
                    : event.isRightMouse() ? TerminalActionPayload.RIGHT : TerminalActionPayload.LEFT;
            ClientPlayNetworking.send(new TerminalActionPayload(this.menu.containerId, action,
                    Optional.ofNullable(entry == null ? null : entry.variant())));
            return true;
        }
        // clique no trilho: leva a rolagem para aquela altura
        double barX = event.x() - this.leftPos - BAR_X;
        double barY = event.y() - this.topPos - (TerminalMenu.GRID_Y - 1);
        if (barX >= 0 && barX < BAR_WIDTH && barY >= 0 && barY < barHeight()) {
            this.scrollRow = Math.clamp(Math.round(barY / barHeight() * maxScroll()), 0, maxScroll());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) this.scrollRow = Math.clamp(this.scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    /** Painel no estilo das telas do Minecraft: borda preta, luz em cima e à esquerda, sombra embaixo e à direita. */
    protected static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + width - 3, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + height - 3, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 1, 0xFF555555);
    }

    /** Moldura de espaço 18×18. */
    protected static void slot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
