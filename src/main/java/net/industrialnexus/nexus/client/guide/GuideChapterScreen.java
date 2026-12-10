package net.industrialnexus.nexus.client.guide;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.industrialnexus.nexus.GuideContents.Chapter;
import net.industrialnexus.nexus.GuideContents.Part;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.nexus.GuideStructures.Structure;
import net.industrialnexus.nexus.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Um capítulo do livro-guia aberto em páginas duplas de planta: primeiro o texto, depois as receitas da bancada
 * (duas por página) e por fim as estruturas, cada uma com a vista em 3D à esquerda (arrasta-se para girar e
 * escolhe-se até que camada mostrar) e a lista de materiais à direita.
 */
public class GuideChapterScreen extends Screen {
    static final int WIDTH = 300;
    static final int HEIGHT = 180;
    static final int TAB_HEIGHT = 14;
    private static final int PAGE_WIDTH = 138;
    private static final int PAGE_HEIGHT = HEIGHT - 12;
    private static final int TEXT_WIDTH = PAGE_WIDTH - 10;
    private static final int LINE = 9;
    private static final int CELL = 18;
    /** Giro sozinho da vista, em graus por batida, até alguém arrastar. */
    private static final float SPIN = 1.5F;

    private final Screen parent;
    private final Part part;
    private final Chapter chapter;
    private final List<Page> pages = new ArrayList<>();
    private int spread;
    private int left;
    private int top;
    private StructurePage dragging;

    sealed interface Page permits TextPage, RecipePage, StructurePage, MaterialsPage, BlankPage {}

    record TextPage(List<FormattedCharSequence> lines, boolean first) implements Page {}

    /** Uma receita pronta para mostrar: o tipo, a largura da forma, as opções de cada casa e o que sai. */
    record Shown(GuideRecipes.Kind kind, int width, List<List<ItemStack>> slots, ItemStack output) {}

    record RecipePage(List<Shown> recipes) implements Page {}

    record MaterialsPage(Structure structure, List<ItemStack> items, List<Integer> counts) implements Page {}

    record BlankPage() implements Page {}

    /** A vista de uma estrutura: os blocos lidos da legenda, os ângulos e quantas camadas aparecem. */
    static final class StructurePage implements Page {
        final Structure structure;
        final BlockState[][][] blocks;
        float yaw = 225.0F;
        float previousYaw = 225.0F;
        float pitch = 30.0F;
        int layers;
        boolean spinning = true;

        StructurePage(Structure structure) {
            this.structure = structure;
            this.blocks = new BlockState[structure.sizeY()][structure.sizeZ()][structure.sizeX()];
            for (int y = 0; y < structure.sizeY(); y++) {
                for (int z = 0; z < structure.sizeZ(); z++) {
                    for (int x = 0; x < structure.sizeX(); x++) {
                        String state = structure.at(x, y, z);
                        if (state != null) this.blocks[y][z][x] = parse(state);
                    }
                }
            }
            this.layers = structure.sizeY();
        }
    }

    public GuideChapterScreen(Screen parent, Part part, Chapter chapter) {
        super(Component.translatableWithFallback(key(part, chapter, "title"), chapter.key()));
        this.parent = parent;
        this.part = part;
        this.chapter = chapter;
    }

    static String key(Part part, Chapter chapter, String suffix) {
        return "guide.industrialnexus." + part.key() + "." + chapter.key() + "." + suffix;
    }

    public static ItemStack iconOf(Chapter chapter) {
        Identifier id = Identifier.tryParse(chapter.icon());
        return new ItemStack(id == null ? Items.BOOK : BuiltInRegistries.ITEM.getOptional(id).orElse(Items.BOOK));
    }

    private static BlockState parse(String state) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, state, false).blockState();
        } catch (CommandSyntaxException error) {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ páginas

    private void buildPages() {
        this.pages.clear();
        // o texto corre de uma página para a outra, com uma linha em branco entre os parágrafos
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (int i = 1; Language.getInstance().has(key(this.part, this.chapter, String.valueOf(i))); i++) {
            if (!lines.isEmpty()) lines.add(FormattedCharSequence.EMPTY);
            lines.addAll(this.font.split(Component.translatable(key(this.part, this.chapter, String.valueOf(i))), TEXT_WIDTH));
        }
        boolean first = true;
        int from = 0;
        do {
            int room = linesOn(first);
            while (from < lines.size() && lines.get(from) == FormattedCharSequence.EMPTY) from++;
            List<FormattedCharSequence> page = new ArrayList<>(lines.subList(from, Math.min(lines.size(), from + room)));
            this.pages.add(new TextPage(page, first));
            from += room;
            first = false;
        } while (from < lines.size());

        List<Shown> shown = new ArrayList<>();
        for (String id : this.chapter.recipes()) {
            List<GuideRecipes.Recipe> recipes = GuideRecipes.of(id);
            if (recipes.isEmpty()) continue;
            GuideRecipes.Recipe recipe = recipes.stream().filter(each -> each.kind() != GuideRecipes.Kind.SMELTING).findFirst().orElse(recipes.getFirst());
            shown.add(new Shown(recipe.kind(), recipe.width(), recipe.resolve(), recipe.output()));
        }
        for (int i = 0; i < shown.size(); i += 2) this.pages.add(new RecipePage(shown.subList(i, Math.min(shown.size(), i + 2))));

        for (String key : this.chapter.structures()) {
            Structure structure = GuideStructures.ALL.get(key);
            if (structure == null) continue;
            // a vista e a lista de materiais ficam lado a lado: a vista começa sempre numa página da esquerda
            if (this.pages.size() % 2 == 1) this.pages.add(new BlankPage());
            this.pages.add(new StructurePage(structure));
            List<ItemStack> items = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            for (Map.Entry<String, Integer> material : structure.materials().entrySet()) {
                items.add(GuideRecipes.stack(material.getKey(), 1));
                counts.add(material.getValue());
            }
            this.pages.add(new MaterialsPage(structure, items, counts));
        }
    }

    private static int linesOn(boolean first) {
        return (PAGE_HEIGHT - 14 - (first ? 28 : 6)) / LINE;
    }

    /** Vai direto a um par de páginas (as provas de tela usam para fotografar receitas e estruturas). */
    public void turnTo(int spread) {
        this.spread = Math.clamp(spread, 0, spreads() - 1);
        rebuildWidgets();
    }

    public int spreads() {
        return (this.pages.size() + 1) / 2;
    }

    // ------------------------------------------------------------------------------------------------ tela

    @Override
    protected void init() {
        this.left = (this.width - WIDTH) / 2;
        this.top = Math.max(TAB_HEIGHT + 4, (this.height - HEIGHT + TAB_HEIGHT) / 2);
        if (this.pages.isEmpty()) buildPages();
        this.spread = Math.clamp(this.spread, 0, spreads() - 1);

        Component back = Component.literal("◀ ").append(Component.translatableWithFallback(
                "gui.industrialnexus.guide.part." + this.part.key(), this.part.key()));
        addRenderableWidget(Button.builder(back, button -> onClose())
                .bounds(this.left, this.top - TAB_HEIGHT - 2, this.font.width(back) + 12, TAB_HEIGHT).build());
        Button previous = Button.builder(Component.literal("◀"), button -> turn(-1))
                .bounds(this.left + 8, this.top + HEIGHT - 18, 16, 12).build();
        Button next = Button.builder(Component.literal("▶"), button -> turn(1))
                .bounds(this.left + WIDTH - 24, this.top + HEIGHT - 18, 16, 12).build();
        previous.active = this.spread > 0;
        next.active = this.spread < spreads() - 1;
        addRenderableWidget(previous);
        addRenderableWidget(next);
    }

    private void turn(int direction) {
        this.spread = Math.clamp(this.spread + direction, 0, spreads() - 1);
        rebuildWidgets();
    }

    private int pageX(int side) {
        return this.left + 6 + side * (PAGE_WIDTH + 12);
    }

    private int pageY() {
        return this.top + 6;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreenAndShow(this.parent);
    }

    @Override
    public void tick() {
        for (Page page : this.pages) {
            if (page instanceof StructurePage view) {
                view.previousYaw = view.yaw;
                if (view.spinning) view.yaw += SPIN;
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
        Blueprint.sheet(graphics, this.left, this.top, this.left + WIDTH, this.top + HEIGHT);
        // a dobra entre as páginas, tracejada
        int fold = this.left + WIDTH / 2;
        for (int y = this.top + 6; y < this.top + HEIGHT - 6; y += 6) {
            graphics.fill(fold, y, fold + 1, y + 3, Blueprint.LINE_SOFT);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.pages.size()) break;
            int x = pageX(side);
            int y = pageY();
            switch (this.pages.get(index)) {
                case TextPage text -> drawText(graphics, text, x, y);
                case RecipePage recipes -> drawRecipes(graphics, recipes, x, y, mouseX, mouseY);
                case StructurePage view -> drawStructure(graphics, view, x, y, graphics.partialTicks());
                case MaterialsPage materials -> drawMaterials(graphics, materials, x, y, mouseX, mouseY);
                case BlankPage blank -> {
                }
            }
            Component number = Component.literal(String.valueOf(index + 1));
            graphics.text(this.font, number, x + (PAGE_WIDTH - this.font.width(number)) / 2, y + PAGE_HEIGHT - 10, Blueprint.TEXT_DIM, false);
        }
    }

    private void drawText(GuiGraphicsExtractor graphics, TextPage page, int x, int y) {
        int lineY = y + 6;
        if (page.first()) {
            graphics.item(iconOf(this.chapter), x + 4, y + 4);
            graphics.text(this.font, this.title, x + 24, y + 8, Blueprint.TEXT, false);
            Blueprint.hLine(graphics, x + 4, x + PAGE_WIDTH - 5, y + 23, Blueprint.LINE);
            lineY = y + 28;
        }
        for (FormattedCharSequence line : page.lines()) {
            graphics.text(this.font, line, x + 5, lineY, Blueprint.TEXT, false);
            lineY += LINE;
        }
    }

    private void drawRecipes(GuiGraphicsExtractor graphics, RecipePage page, int x, int y, int mouseX, int mouseY) {
        int blockY = y + 6;
        for (Shown recipe : page.recipes()) {
            Component name = recipe.output().getHoverName();
            graphics.text(this.font, this.font.plainSubstrByWidth(name.getString(), TEXT_WIDTH), x + 5, blockY, Blueprint.TEXT, false);
            int gridX = x + 8;
            int gridY = blockY + 12;
            if (recipe.kind() == GuideRecipes.Kind.SMELTING) {
                slot(graphics, recipe.slots().getFirst(), gridX + CELL, gridY + CELL, mouseX, mouseY);
            } else {
                for (int row = 0; row < 3; row++) {
                    for (int column = 0; column < 3; column++) {
                        int index = recipe.kind() == GuideRecipes.Kind.SHAPED ? row * recipe.width() + column : row * 3 + column;
                        boolean inside = recipe.kind() != GuideRecipes.Kind.SHAPED || column < recipe.width();
                        List<ItemStack> options = inside && index < recipe.slots().size() ? recipe.slots().get(index) : List.of();
                        slot(graphics, options, gridX + column * CELL, gridY + row * CELL, mouseX, mouseY);
                    }
                }
            }
            int middle = gridY + CELL + CELL / 2;
            Blueprint.arrow(graphics, gridX + 3 * CELL + 6, middle, 22, Blueprint.LINE);
            int outX = gridX + 3 * CELL + 34;
            int outY = middle - 11;
            boolean over = mouseX >= outX && mouseY >= outY && mouseX < outX + 22 && mouseY < outY + 22;
            Blueprint.cell(graphics, outX, outY, 22, over);
            graphics.item(recipe.output(), outX + 3, outY + 3);
            graphics.itemDecorations(this.font, recipe.output(), outX + 3, outY + 3);
            if (over) graphics.setTooltipForNextFrame(this.font, recipe.output(), mouseX, mouseY);
            Component kind = Component.translatable("gui.industrialnexus.guide.recipe." + recipe.kind().name().toLowerCase(java.util.Locale.ROOT));
            graphics.text(this.font, kind, outX + 11 - this.font.width(kind) / 2, outY + 26, Blueprint.TEXT_DIM, false);
            blockY += 76;
        }
    }

    /** Uma casa da receita: das várias opções que servem, uma por segundo. */
    private void slot(GuiGraphicsExtractor graphics, List<ItemStack> options, int x, int y, int mouseX, int mouseY) {
        boolean over = mouseX >= x && mouseY >= y && mouseX < x + CELL && mouseY < y + CELL;
        Blueprint.cell(graphics, x, y, CELL, over && !options.isEmpty());
        if (options.isEmpty()) return;
        ItemStack stack = options.get((int) (System.currentTimeMillis() / 1000L % options.size()));
        graphics.item(stack, x + 1, y + 1);
        if (over) graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
    }

    // ------------------------------------------------------------------------------------------------ estruturas

    private int viewX(int x) {
        return x + 4;
    }

    private int viewY(int y) {
        return y + 18;
    }

    private static final int VIEW_WIDTH = PAGE_WIDTH - 8;
    private static final int VIEW_HEIGHT = 108;

    private void drawStructure(GuiGraphicsExtractor graphics, StructurePage view, int x, int y, float partial) {
        Component name = Component.translatableWithFallback("gui.industrialnexus.guide.structure." + view.structure.key(), view.structure.key());
        graphics.text(this.font, name, x + 5, y + 6, Blueprint.TEXT, false);
        int x0 = viewX(x);
        int y0 = viewY(y);
        graphics.outline(x0, y0, VIEW_WIDTH, VIEW_HEIGHT, Blueprint.LINE_SOFT);
        Structure structure = view.structure;
        // o tamanho que cabe em qualquer giro: na largura, a diagonal do chão; na altura, a altura e o chão
        // inclinado pelos 30° da vista inicial (arrastar não muda o tamanho)
        float floor = (float) Math.sqrt(structure.sizeX() * structure.sizeX() + structure.sizeZ() * structure.sizeZ());
        float tall = structure.sizeY() * 0.87F + floor * 0.5F;
        float scale = Math.min(VIEW_WIDTH / Math.max(floor, 1.0F), VIEW_HEIGHT / Math.max(tall, 1.0F)) * 0.9F;
        float yaw = Mth.rotLerp(partial, view.previousYaw, view.yaw);
        ScreenRectangle area = new ScreenRectangle(x0 + 1, y0 + 1, VIEW_WIDTH - 2, VIEW_HEIGHT - 2);
        ((GuiGraphicsExtractorAccessor) graphics).industrialnexus$guiRenderState().addPicturesInPictureState(
                new StructureRenderState(view.blocks, view.layers, yaw, view.pitch, x0 + 1, y0 + 1, x0 + VIEW_WIDTH - 1, y0 + VIEW_HEIGHT - 1, scale, area));

        // as camadas: − e + dos lados e o que está à mostra no meio
        int controlsY = y0 + VIEW_HEIGHT + 5;
        Component layers = view.layers >= structure.sizeY()
                ? Component.translatable("gui.industrialnexus.guide.layers.all")
                : Component.translatable("gui.industrialnexus.guide.layers", view.layers, structure.sizeY());
        if (structure.sizeY() > 1) {
            Blueprint.cell(graphics, x0, controlsY, 11, false);
            graphics.text(this.font, "-", x0 + 3, controlsY + 2, Blueprint.TEXT, false);
            Blueprint.cell(graphics, x0 + VIEW_WIDTH - 11, controlsY, 11, false);
            graphics.text(this.font, "+", x0 + VIEW_WIDTH - 9, controlsY + 2, Blueprint.TEXT, false);
            graphics.centeredText(this.font, layers, x0 + VIEW_WIDTH / 2, controlsY + 2, Blueprint.TEXT);
        }
        graphics.centeredText(this.font, Component.translatable("gui.industrialnexus.guide.rotate"), x0 + VIEW_WIDTH / 2, controlsY + 15, Blueprint.TEXT_DIM);
    }

    private void drawMaterials(GuiGraphicsExtractor graphics, MaterialsPage page, int x, int y, int mouseX, int mouseY) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.guide.materials"), x + 5, y + 6, Blueprint.TEXT, false);
        Blueprint.hLine(graphics, x + 4, x + PAGE_WIDTH - 5, y + 17, Blueprint.LINE);
        int rowY = y + 22;
        for (int i = 0; i < page.items().size(); i++) {
            ItemStack stack = page.items().get(i);
            graphics.item(stack, x + 5, rowY);
            // a quantidade e o nome, em até duas linhas: um nome comprido não se corta no meio
            List<FormattedCharSequence> name = this.font.split(Component.literal(page.counts().get(i) + "× ").append(stack.getHoverName()), TEXT_WIDTH - 20);
            if (name.size() == 1) {
                graphics.text(this.font, name.getFirst(), x + 24, rowY + 4, Blueprint.TEXT, false);
            } else {
                graphics.text(this.font, name.get(0), x + 24, rowY - 1, Blueprint.TEXT, false);
                graphics.text(this.font, name.get(1), x + 24, rowY + 8, Blueprint.TEXT, false);
            }
            if (mouseX >= x + 5 && mouseY >= rowY && mouseX < x + 21 && mouseY < rowY + 16) {
                graphics.setTooltipForNextFrame(this.font, stack, mouseX, mouseY);
            }
            rowY += 18;
        }
    }

    // ------------------------------------------------------------------------------------------------ mouse

    /** A vista de estrutura que está debaixo do mouse, com o lado da página. */
    private StructurePage viewAt(double mouseX, double mouseY, boolean controls) {
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.pages.size() || !(this.pages.get(index) instanceof StructurePage view)) continue;
            int x0 = viewX(pageX(side));
            int y0 = viewY(pageY());
            int bottom = controls ? y0 + VIEW_HEIGHT + 16 : y0 + VIEW_HEIGHT;
            if (mouseX >= x0 && mouseX < x0 + VIEW_WIDTH && mouseY >= y0 && mouseY < bottom) return view;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        StructurePage view = viewAt(event.x(), event.y(), true);
        if (view == null) return false;
        int side = this.pages.indexOf(view) % 2;
        int x0 = viewX(pageX(side));
        int controlsY = viewY(pageY()) + VIEW_HEIGHT + 5;
        if (event.y() >= controlsY && event.y() < controlsY + 11) {
            if (event.x() < x0 + 11) view.layers = Math.max(1, view.layers - 1);
            else if (event.x() >= x0 + VIEW_WIDTH - 11) view.layers = Math.min(view.structure.sizeY(), view.layers + 1);
            return true;
        }
        if (event.y() < controlsY) {
            this.dragging = view;
            view.spinning = false;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging != null) {
            this.dragging.yaw += (float) dx * 2.0F;
            this.dragging.previousYaw = this.dragging.yaw;
            this.dragging.pitch = Math.clamp(this.dragging.pitch + (float) dy * 2.0F, -10.0F, 90.0F);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = null;
        return super.mouseReleased(event);
    }
}
