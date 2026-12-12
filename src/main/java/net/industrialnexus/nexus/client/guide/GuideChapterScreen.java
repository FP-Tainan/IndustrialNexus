package net.industrialnexus.nexus.client.guide;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.industrialnexus.nexus.GuideContents.Chapter;
import net.industrialnexus.nexus.GuideContents.Part;
import net.industrialnexus.nexus.GuideStructures;
import net.industrialnexus.nexus.GuideStructures.Structure;
import net.industrialnexus.nexus.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Um capítulo do livro-guia aberto em páginas duplas de planta. O texto, as receitas e as estruturas correm
 * de página em página sem buraco (a conta é do {@link PageFlow}): uma receita entra logo abaixo do fim do texto
 * se couber, e a lista de materiais aproveita o fim da página antes da vista em 3D, que se gira arrastando e
 * se mostra até a camada escolhida.
 */
public class GuideChapterScreen extends Screen {
    static final int WIDTH = 300;
    static final int HEIGHT = 184;
    static final int TAB_HEIGHT = 14;
    private static final int PAGE_WIDTH = 138;
    private static final int PAGE_HEIGHT = HEIGHT - 12;
    private static final int TEXT_WIDTH = PAGE_WIDTH - 10;
    private static final int CELL = 18;
    private static final int VIEW_WIDTH = PAGE_WIDTH - 8;
    /** Giro sozinho da vista, em graus por batida, até alguém arrastar. */
    private static final float SPIN = 1.5F;

    private final Screen parent;
    private final Part part;
    private final Chapter chapter;
    private final List<List<PageFlow.Placed<Piece>>> pages = new ArrayList<>();
    private final List<StructureView> views = new ArrayList<>();
    private int spread;
    private int left;
    private int top;
    private StructureView dragging;
    /** A vista debaixo do mouse no último quadro: ela para de girar sozinha para o nome do bloco poder ser lido. */
    private StructureView hovered;

    /** O que vai numa página: uma linha de texto, uma receita, uma lista de materiais ou uma vista. */
    sealed interface Piece permits Line, RecipePiece, MaterialsPiece, ViewPiece {}

    record Line(FormattedCharSequence text) implements Piece {}

    /** Uma receita pronta para mostrar: o tipo, a largura da forma, as opções de cada casa e o que sai. */
    record Shown(GuideRecipes.Kind kind, int width, List<List<ItemStack>> slots, ItemStack output) {}

    /** Uma receita, com o nome já quebrado em até duas linhas. */
    record RecipePiece(Shown recipe, List<FormattedCharSequence> name) implements Piece {}

    record MaterialsPiece(List<ItemStack> items, List<Integer> counts) implements Piece {}

    /** A vista de uma estrutura, com a altura da caixa que coube na página. */
    record ViewPiece(StructureView view, int box) implements Piece {}

    /** O estado de uma vista: os blocos lidos da legenda, os ângulos e quantas camadas aparecem. */
    static final class StructureView {
        final Structure structure;
        final BlockState[][][] blocks;
        /** As caixas de cada bloco, para a mira do mouse acertar o desenho e não o cubo inteiro (cabos). */
        final List<ViewPick.Box>[][][] boxes;
        float yaw = 225.0F;
        float previousYaw = 225.0F;
        float pitch = 30.0F;
        int layers;
        boolean spinning = true;

        @SuppressWarnings("unchecked")
        StructureView(Structure structure) {
            this.structure = structure;
            this.blocks = new BlockState[structure.sizeY()][structure.sizeZ()][structure.sizeX()];
            this.boxes = new List[structure.sizeY()][structure.sizeZ()][structure.sizeX()];
            for (int y = 0; y < structure.sizeY(); y++) {
                for (int z = 0; z < structure.sizeZ(); z++) {
                    for (int x = 0; x < structure.sizeX(); x++) {
                        String state = structure.at(x, y, z);
                        if (state == null) continue;
                        this.blocks[y][z][x] = parse(state);
                        if (this.blocks[y][z][x] != null) this.boxes[y][z][x] = boxesOf(this.blocks[y][z][x]);
                    }
                }
            }
            this.layers = structure.sizeY();
        }

        /** A forma do bloco em caixas; sem forma, ou se ela pedir o mundo, o cubo inteiro. */
        private static List<ViewPick.Box> boxesOf(BlockState state) {
            try {
                VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
                if (shape.isEmpty()) return List.of(ViewPick.Box.FULL);
                List<ViewPick.Box> boxes = new ArrayList<>();
                for (AABB box : shape.toAabbs()) {
                    boxes.add(new ViewPick.Box((float) box.minX, (float) box.minY, (float) box.minZ, (float) box.maxX, (float) box.maxY, (float) box.maxZ));
                }
                return boxes;
            } catch (RuntimeException error) {
                return List.of(ViewPick.Box.FULL);
            }
        }

        boolean layered() {
            return this.structure.sizeY() > 1;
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

/**
     * O texto com os códigos § já virados em estilo. O {@code font.split} do jogo, quando um trecho colorido quebra de
     * linha, recomeça a linha seguinte com a cor como base, e o §r dela volta à cor em vez do branco.
     */
    static Component styled(String text) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        StringBuilder run = new StringBuilder();
        net.minecraft.network.chat.Style[] current = { null };
        net.minecraft.util.StringDecomposer.iterateFormatted(text, net.minecraft.network.chat.Style.EMPTY, (index, style, codePoint) -> {
            if (current[0] != null && !style.equals(current[0])) {
                out.append(Component.literal(run.toString()).withStyle(current[0]));
                run.setLength(0);
            }
            current[0] = style;
            run.appendCodePoint(codePoint);
            return true;
        });
        if (!run.isEmpty()) out.append(Component.literal(run.toString()).withStyle(current[0]));
        return out;
    }

    private void buildPages() {
        this.pages.clear();
        this.views.clear();
        PageFlow<Piece> flow = new PageFlow<>();

        // o texto, com uma linha em branco entre os parágrafos
        for (int i = 1; Language.getInstance().has(key(this.part, this.chapter, String.valueOf(i))); i++) {
            if (i > 1) flow.line(new Line(FormattedCharSequence.EMPTY), true);
            String raw = Language.getInstance().getOrDefault(key(this.part, this.chapter, String.valueOf(i)));
            for (FormattedCharSequence line : this.font.split(styled(raw), TEXT_WIDTH)) {
                flow.line(new Line(line), false);
            }
        }

        for (String id : this.chapter.recipes()) {
            List<GuideRecipes.Recipe> found = GuideRecipes.of(id);
            if (found.isEmpty()) continue;
            // o item comum antes do que sai com componente (a esteira coberta sai da mesma esteira com andaime por cima)
            List<GuideRecipes.Recipe> plain = found.stream().filter(each -> each.output().getComponentsPatch().isEmpty()).toList();
            List<GuideRecipes.Recipe> recipes = plain.isEmpty() ? found : plain;
            // a de bancada antes da de fornalha; a que só desfaz a laje, por último (o clínquer sai do defumador)
            GuideRecipes.Recipe recipe = recipes.stream().filter(each -> !each.kind().single() && !each.undoesSlab()).findFirst()
                    .or(() -> recipes.stream().filter(each -> !each.undoesSlab()).findFirst()).orElse(recipes.getFirst());
            // nome comprido quebra em duas linhas, e a grade desce uma linha
            List<FormattedCharSequence> name = this.font.split(recipe.output().getHoverName(), TEXT_WIDTH);
            if (name.size() > 2) name = name.subList(0, 2);
            flow.block(new RecipePiece(new Shown(recipe.kind(), recipe.width(), recipe.resolve(), recipe.output()), name),
                    PageFlow.RECIPE + (name.size() - 1) * PageFlow.LINE);
        }

        for (String key : this.chapter.structures()) {
            Structure structure = GuideStructures.ALL.get(key);
            if (structure == null) continue;
            StructureView view = new StructureView(structure);
            this.views.add(view);
            List<ItemStack> items = new ArrayList<>();
            List<Integer> counts = new ArrayList<>();
            for (Map.Entry<String, Integer> material : structure.materials().entrySet()) {
                items.add(GuideRecipes.stack(material.getKey(), 1));
                counts.add(material.getValue());
            }
            flow.structure(new MaterialsPiece(items, counts), PageFlow.materialsHeight(items.size()), box -> new ViewPiece(view, box), view.layered());
        }
        this.pages.addAll(flow.pages());
    }

    /** Vai direto a um par de páginas (as provas de tela usam para fotografar receitas e estruturas). */
    public void turnTo(int spread) {
        this.spread = Math.clamp(spread, 0, spreads() - 1);
        rebuildWidgets();
    }

    /** Para as provas de tela: todas as vistas paradas num ângulo conhecido, para a mira cair num bloco sabido. */
    public void holdViews(float yaw, float pitch) {
        for (StructureView view : this.views) {
            view.yaw = yaw;
            view.previousYaw = yaw;
            view.pitch = pitch;
            view.spinning = false;
        }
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
        for (StructureView view : this.views) {
            view.previousYaw = view.yaw;
            if (view.spinning && view != this.hovered) view.yaw += SPIN;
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
        this.hovered = null;
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.pages.size()) break;
            int x = pageX(side);
            int y = pageY();
            if (index == 0) drawHeading(graphics, x, y);
            for (PageFlow.Placed<Piece> placed : this.pages.get(index)) {
                int pieceY = y + placed.y();
                switch (placed.item()) {
                    case Line line -> graphics.text(this.font, line.text(), x + 5, pieceY, Blueprint.TEXT, false);
                    case RecipePiece recipe -> drawRecipe(graphics, recipe, x, pieceY, mouseX, mouseY);
                    case MaterialsPiece materials -> drawMaterials(graphics, materials, x, pieceY, mouseX, mouseY);
                    case ViewPiece view -> drawStructure(graphics, view, x, pieceY, mouseX, mouseY, graphics.partialTicks());
                }
            }
            Component number = Component.literal(String.valueOf(index + 1));
            graphics.text(this.font, number, x + (PAGE_WIDTH - this.font.width(number)) / 2, y + PAGE_HEIGHT - 10, Blueprint.TEXT_DIM, false);
        }
    }

    /** O título do capítulo, com o ícone e uma linha embaixo, no alto da primeira página. */
    private void drawHeading(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.item(iconOf(this.chapter), x + 4, y + 4);
        graphics.text(this.font, this.title, x + 24, y + 8, Blueprint.TEXT, false);
        Blueprint.hLine(graphics, x + 4, x + PAGE_WIDTH - 5, y + 23, Blueprint.LINE);
    }

    private void drawRecipe(GuiGraphicsExtractor graphics, RecipePiece piece, int x, int y, int mouseX, int mouseY) {
        Shown recipe = piece.recipe();
        for (int i = 0; i < piece.name().size(); i++) {
            graphics.text(this.font, piece.name().get(i), x + 5, y + i * PageFlow.LINE, Blueprint.TEXT, false);
        }
        int gridX = x + 8;
        int gridY = y + 11 + (piece.name().size() - 1) * PageFlow.LINE;
        if (recipe.kind().single()) {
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
        Component kind = Component.translatable("gui.industrialnexus.guide.recipe." + recipe.kind().name().toLowerCase(Locale.ROOT));
        // centrado embaixo da saída; o nome comprido (o cortador de pedras) encosta na margem da página
        int kindX = Math.min(outX + 11 - this.font.width(kind) / 2, x + PAGE_WIDTH - 5 - this.font.width(kind));
        graphics.text(this.font, kind, kindX, outY + 26, Blueprint.TEXT_DIM, false);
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

    /** A lista de materiais: uma casa por bloco, com a quantidade no canto e o nome no balão. */
    private void drawMaterials(GuiGraphicsExtractor graphics, MaterialsPiece page, int x, int y, int mouseX, int mouseY) {
        graphics.text(this.font, Component.translatable("gui.industrialnexus.guide.materials"), x + 5, y, Blueprint.TEXT, false);
        Blueprint.hLine(graphics, x + 4, x + PAGE_WIDTH - 5, y + 11, Blueprint.LINE);
        for (int i = 0; i < page.items().size(); i++) {
            int cellX = x + 5 + (i % PageFlow.MATERIALS_PER_ROW) * PageFlow.MATERIALS_STEP;
            int cellY = y + 14 + (i / PageFlow.MATERIALS_PER_ROW) * PageFlow.MATERIALS_STEP;
            ItemStack stack = page.items().get(i);
            int count = page.counts().get(i);
            boolean over = mouseX >= cellX && mouseY >= cellY && mouseX < cellX + CELL && mouseY < cellY + CELL;
            Blueprint.cell(graphics, cellX, cellY, CELL, over);
            graphics.item(stack, cellX + 1, cellY + 1);
            graphics.itemDecorations(this.font, stack, cellX + 1, cellY + 1, count > 1 ? String.valueOf(count) : null);
            if (over) {
                graphics.setTooltipForNextFrame(this.font, Component.literal(count + "× ").append(stack.getHoverName()), mouseX, mouseY);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ estruturas

    private void drawStructure(GuiGraphicsExtractor graphics, ViewPiece piece, int x, int y, int mouseX, int mouseY, float partial) {
        StructureView view = piece.view();
        Structure structure = view.structure;
        Component name = Component.translatableWithFallback("gui.industrialnexus.guide.structure." + structure.key(), structure.key());
        graphics.text(this.font, name, x + 5, y, Blueprint.TEXT, false);
        int x0 = x + 4;
        int y0 = y + PageFlow.VIEW_TITLE;
        int box = piece.box();
        graphics.outline(x0, y0, VIEW_WIDTH, box, Blueprint.LINE_SOFT);
        // o tamanho que cabe em qualquer giro: na largura, a diagonal do chão; na altura, a altura e o chão
        // inclinado pelos 30° da vista inicial (arrastar não muda o tamanho)
        float floor = (float) Math.sqrt(structure.sizeX() * structure.sizeX() + structure.sizeZ() * structure.sizeZ());
        float tall = structure.sizeY() * 0.87F + floor * 0.5F;
        float scale = Math.min(VIEW_WIDTH / Math.max(floor, 1.0F), box / Math.max(tall, 1.0F)) * 0.9F;
        float yaw = Mth.rotLerp(partial, view.previousYaw, view.yaw);
        ScreenRectangle area = new ScreenRectangle(x0 + 1, y0 + 1, VIEW_WIDTH - 2, box - 2);
        ((GuiGraphicsExtractorAccessor) graphics).industrialnexus$guiRenderState().addPicturesInPictureState(
                new StructureRenderState(view.blocks, view.layers, yaw, view.pitch, x0 + 1, y0 + 1, x0 + VIEW_WIDTH - 1, y0 + box - 1, scale, area));
        // o mouse em cima: a vista para de girar, o balão diz que bloco é aquele e, até o primeiro arraste,
        // ensina a girar
        boolean over = mouseX >= x0 && mouseY >= y0 && mouseX < x0 + VIEW_WIDTH && mouseY < y0 + box;
        if (over && this.dragging == null) {
            this.hovered = view;
            List<Component> tooltip = new ArrayList<>();
            int[] hit = ViewPick.pick(structure.sizeX(), structure.sizeY(), structure.sizeZ(), view.layers,
                    ViewPick.rotation(yaw, view.pitch), scale, mouseX - (x0 + VIEW_WIDTH / 2.0F), mouseY - (y0 + box / 2.0F),
                    (bx, by, bz) -> view.boxes[by][bz][bx]);
            if (hit != null) tooltip.add(view.blocks[hit[1]][hit[2]][hit[0]].getBlock().getName());
            if (view.spinning) tooltip.add(Component.translatable("gui.industrialnexus.guide.rotate").withStyle(ChatFormatting.GRAY));
            if (!tooltip.isEmpty()) graphics.setTooltipForNextFrame(this.font, tooltip, Optional.empty(), mouseX, mouseY);
        }

        // as camadas: − e + dos lados e o que está à mostra no meio
        if (view.layered()) {
            int controlsY = y0 + box + 3;
            Component layers = view.layers >= structure.sizeY()
                    ? Component.translatable("gui.industrialnexus.guide.layers.all")
                    : Component.translatable("gui.industrialnexus.guide.layers", view.layers, structure.sizeY());
            Blueprint.cell(graphics, x0, controlsY, 11, false);
            graphics.text(this.font, "-", x0 + 3, controlsY + 2, Blueprint.TEXT, false);
            Blueprint.cell(graphics, x0 + VIEW_WIDTH - 11, controlsY, 11, false);
            graphics.text(this.font, "+", x0 + VIEW_WIDTH - 9, controlsY + 2, Blueprint.TEXT, false);
            graphics.centeredText(this.font, layers, x0 + VIEW_WIDTH / 2, controlsY + 2, Blueprint.TEXT);
        }
    }

    // ------------------------------------------------------------------------------------------------ mouse

    /** Uma vista à mostra, com a caixa dela na tela. */
    private record ViewArea(StructureView view, int x0, int y0, int box) {}

    private ViewArea viewAt(double mouseX, double mouseY) {
        for (int side = 0; side < 2; side++) {
            int index = this.spread * 2 + side;
            if (index >= this.pages.size()) break;
            for (PageFlow.Placed<Piece> placed : this.pages.get(index)) {
                if (!(placed.item() instanceof ViewPiece piece)) continue;
                int x0 = pageX(side) + 4;
                int y0 = pageY() + placed.y() + PageFlow.VIEW_TITLE;
                int bottom = y0 + piece.box() + (piece.view().layered() ? PageFlow.LAYER_ROW : 0);
                if (mouseX >= x0 && mouseX < x0 + VIEW_WIDTH && mouseY >= y0 && mouseY < bottom) {
                    return new ViewArea(piece.view(), x0, y0, piece.box());
                }
            }
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        ViewArea area = viewAt(event.x(), event.y());
        if (area == null) return false;
        StructureView view = area.view();
        int controlsY = area.y0() + area.box() + 3;
        if (event.y() >= controlsY) {
            if (event.y() >= controlsY + 11) return false;
            if (event.x() < area.x0() + 11) view.layers = Math.max(1, view.layers - 1);
            else if (event.x() >= area.x0() + VIEW_WIDTH - 11) view.layers = Math.min(view.structure.sizeY(), view.layers + 1);
            return true;
        }
        this.dragging = view;
        view.spinning = false;
        return true;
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
