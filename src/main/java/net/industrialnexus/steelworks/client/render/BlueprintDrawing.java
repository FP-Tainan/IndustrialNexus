package net.industrialnexus.steelworks.client.render;

import com.google.common.collect.HashMultimap;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * O desenho de uma planta ({@code BlueprintRenderer} do IE): o contorno do item, achado pelas bordas de cor da
 * textura, e as áreas de cor parecida hachuradas, cada uma com um traço (vertical, horizontal, diagonal, e mais
 * traços a cada volta), das mais escuras para as mais claras. Tudo em quadradinhos brancos sobre o papel.
 *
 * <p>Duas diferenças do original: a textura vem do arquivo, e não do atlas (o 26.4 não dá os pixels do atlas), e só
 * a textura de partícula do modelo, que nos itens chapados é a única camada; o IE juntava as texturas de todas as
 * faces do modelo.
 */
public final class BlueprintDrawing {
    /** O branco das linhas: a textura {@code item/white} do IE. */
    public static final Identifier WHITE = Steelworks.id("textures/item/steelworks/white.png");
    private static final Map<Item, Optional<Lines>> CACHE = new HashMap<>();

    private BlueprintDrawing() {}

    /** Esquece os desenhos (as receitas mudaram, ou as texturas). */
    public static void clear() {
        CACHE.clear();
    }

    public static @Nullable Lines of(ItemStack stack, @Nullable Level level, ItemModelResolver resolver) {
        if (stack.isEmpty()) return null;
        return CACHE.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(build(stack, level, resolver))).orElse(null);
    }

    private static @Nullable Lines build(ItemStack stack, @Nullable Level level, ItemModelResolver resolver) {
        ItemStackRenderState state = new ItemStackRenderState();
        resolver.updateForTopItem(state, stack, ItemDisplayContext.GUI, level, null, 0);
        Material.Baked particle = state.isEmpty() ? null : state.pickParticleMaterial(RandomSource.create(0L));
        if (particle == null) {
            Steelworks.LOGGER.warn("planta: {} não tem textura para desenhar", stack.getItem());
            return null;
        }
        Identifier name = particle.sprite().contents().name();
        Identifier file = name.withPath(path -> "textures/" + path + ".png");
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(file); NativeImage image = NativeImage.read(in)) {
            return trace(image);
        } catch (IOException | RuntimeException error) {
            Steelworks.LOGGER.warn("planta: não deu para ler {} para desenhar {}", file, stack.getItem(), error);
            return null;
        }
    }

    /**
     * O IE lê os pixels com {@code getPixelRGBA}, que devolve ABGR: o que ele chama de vermelho é o azul. Com as cores
     * trocadas do mesmo jeito, as áreas saem na mesma ordem de luminância e com as mesmas hachuras.
     */
    private static int pixel(NativeImage image, int x, int y) {
        int argb = image.getPixel(x, y);
        return argb & 0xFF00FF00 | argb >> 16 & 0xFF | (argb & 0xFF) << 16;
    }

    private static Lines trace(NativeImage image) {
        Set<Pair<TexturePoint>> lines = new HashSet<>();
        Set<TexturePoint> testSet = new HashSet<>();
        HashMultimap<Integer, TexturePoint> area = HashMultimap.create();
        int w = image.getWidth();
        int h = Math.min(image.getHeight(), w);
        int wMax = w;
        for (int hh = 0; hh < h; hh++) {
            for (int ww = 0; ww < w; ww++) {
                int argb = pixel(image, ww, hh);
                float r = (argb >> 16 & 0xFF) / 255.0F;
                float g = (argb >> 8 & 0xFF) / 255.0F;
                float b = (argb & 0xFF) / 255.0F;
                float intensity = (r + b + g) / 3.0F;
                int alpha = argb >> 24 & 0xFF;
                if (alpha <= 0) continue;
                TexturePoint tp = new TexturePoint(ww, hh, w);
                if (!testSet.contains(tp)) {
                    boolean added = false;
                    for (Integer key : area.keySet()) {
                        for (TexturePoint p : area.get(key)) {
                            float mod = (float) w / p.scale();
                            int colour = pixel(image, (int) (p.x() * mod), (int) (p.y() * mod));
                            float dR = r - (colour >> 16 & 0xFF) / 255.0F;
                            float dG = g - (colour >> 8 & 0xFF) / 255.0F;
                            float dB = b - (colour & 0xFF) / 255.0F;
                            if (Math.sqrt(dR * dR + dG * dG + dB * dB) < 0.25) {
                                area.put(key, tp);
                                added = true;
                                break;
                            }
                        }
                        if (added) break;
                    }
                    if (!added) area.put(argb, tp);
                    testSet.add(tp);
                }
                // as quatro bordas do pixel: vira linha onde o vizinho é transparente, fica fora ou muda bastante de cor
                for (int i = 0; i < 4; i++) {
                    int u = ww + (i == 0 ? -1 : i == 1 ? 1 : 0);
                    int v = hh + (i == 2 ? -1 : i == 3 ? 1 : 0);
                    float delta = 1.0F;
                    if (u >= 0 && u < w && v >= 0 && v < h) {
                        int neighbour = pixel(image, u, v);
                        if ((neighbour >> 24 & 0xFF) > 0) {
                            float neighbourIntensity = ((neighbour >> 16 & 0xFF) + (neighbour >> 8 & 0xFF) + (neighbour & 0xFF)) / 765.0F;
                            float intensityDelta = Math.clamp(Math.abs(intensity - neighbourIntensity), 0.0F, 1.0F);
                            float rDelta = Math.clamp(Math.abs(r - (neighbour >> 16 & 0xFF) / 255.0F), 0.0F, 1.0F);
                            float gDelta = Math.clamp(Math.abs(g - (neighbour >> 8 & 0xFF) / 255.0F), 0.0F, 1.0F);
                            float bDelta = Math.clamp(Math.abs(b - (neighbour & 0xFF) / 255.0F), 0.0F, 1.0F);
                            delta = Math.max(intensityDelta, Math.max(rDelta, Math.max(gDelta, bDelta)));
                            delta = delta < 0.25 ? 0.0F : delta > 0.4 ? 1.0F : delta;
                        }
                    }
                    if (delta > 0.0F) {
                        lines.add(new Pair<>(
                                new TexturePoint(ww + (i == 1 ? 1 : 0), hh + (i == 3 ? 1 : 0), w),
                                new TexturePoint(ww + (i == 0 ? 0 : 1), hh + (i == 2 ? 0 : 1), w)));
                    }
                }
            }
        }

        List<Integer> lumiSort = new ArrayList<>(area.keySet());
        lumiSort.sort(Comparator.comparingDouble(BlueprintDrawing::luminance));
        HashMultimap<ShadeStyle, Point> areas = HashMultimap.create();
        int lineNumber = 2;
        StripeDirection style = StripeDirection.VERTICAL;
        for (Integer colour : lumiSort) {
            Set<Point> slot = areas.get(new ShadeStyle(lineNumber, style));
            for (TexturePoint point : area.get(colour)) slot.add(new Point(point.x(), point.y()));
            style = style.next();
            if (style == StripeDirection.VERTICAL) lineNumber++;
        }

        Set<Pair<Point>> complete = new HashSet<>();
        for (Pair<TexturePoint> line : lines) {
            TexturePoint p1 = line.first(), p2 = line.second();
            complete.add(new Pair<>(
                    new Point((int) ((float) p1.x() / p1.scale() * wMax), (int) ((float) p1.y() / p1.scale() * wMax)),
                    new Point((int) ((float) p2.x() / p2.scale() * wMax), (int) ((float) p2.y() / p2.scale() * wMax))));
        }
        return new Lines(wMax, complete, areas);
    }

    private static double luminance(int rgb) {
        return Math.sqrt(0.241 * (rgb >> 16 & 0xFF) + 0.691 * (rgb >> 8 & 0xFF) + 0.068 * (rgb & 0xFF));
    }

    /** O desenho pronto, em pixels da textura ({@code textureScale} de largura). */
    public record Lines(int textureScale, Set<Pair<Point>> lines, HashMultimap<ShadeStyle, Point> areas) {
        public void draw(PoseStack.Pose pose, VertexConsumer consumer, int light) {
            Painter painter = painter(pose, consumer, light);
            for (Pair<Point> line : this.lines) {
                painter.line(line.first().x(), line.first().y(), line.second().x(), line.second().y(), 0.2F);
            }
            for (ShadeStyle style : this.areas.keySet()) {
                for (Point pixel : this.areas.get(style)) style.shade(pixel, painter);
            }
        }
    }

    private interface Painter {
        void line(float x0, float y0, float x1, float y1, float width);
    }

    /**
     * Cada linha é um quadradinho. Como no IE, a direção é multiplicada pelo comprimento (divide pelo inverso da raiz):
     * nas bordas de pixel o comprimento é 1 e nada muda; nas diagonais da hachura o traço sai um pouco mais grosso.
     */
    private static Painter painter(PoseStack.Pose pose, VertexConsumer out, int light) {
        return (x0, y0, x1, y1, width) -> {
            float deltaX = x1 - x0, deltaY = y1 - y0;
            double distance = Mth.invSqrt(deltaY * deltaY + deltaX * deltaX);
            deltaX = (float) (deltaX / distance);
            deltaY = (float) (deltaY / distance);
            float offsetX = -deltaY * width, offsetY = deltaX * width;
            vertex(pose, out, x0 + offsetX, y0 + offsetY, light);
            vertex(pose, out, x1 + offsetX, y1 + offsetY, light);
            vertex(pose, out, x1 - offsetX, y1 - offsetY, light);
            vertex(pose, out, x0 - offsetX, y0 - offsetY, light);
        };
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, float x, float y, int light) {
        out.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    public record Pair<T>(T first, T second) {}

    public record Point(int x, int y) {}

    private record TexturePoint(int x, int y, int scale) {}

    public record ShadeStyle(int stripeAmount, StripeDirection direction) {
        void shade(Point pixel, Painter painter) {
            float step = 1.0F / this.stripeAmount;
            float offset = step / 2.0F;
            if (this.direction == StripeDirection.DIAGONAL) {
                int perSide = this.stripeAmount / 2 + this.stripeAmount % 2;
                step = 1.0F / perSide;
                offset = this.stripeAmount % 2 == 0 ? step / 2.0F : step;
            }
            float width = 0.1F;
            for (int i = 0; i < this.stripeAmount; i++) {
                switch (this.direction) {
                    case VERTICAL -> painter.line(pixel.x() + offset + step * i, pixel.y(), pixel.x() + offset + step * i, pixel.y() + 1, width);
                    case HORIZONTAL -> painter.line(pixel.x(), pixel.y() + offset + step * i, pixel.x() + 1, pixel.y() + offset + step * i, width);
                    case DIAGONAL -> {
                        if (i == this.stripeAmount - 1 && this.stripeAmount % 2 == 1) {
                            painter.line(pixel.x(), pixel.y() + 1, pixel.x() + 1, pixel.y(), width);
                        } else if (i % 2 == 0) {
                            painter.line(pixel.x(), pixel.y() + offset + step * (i / 2), pixel.x() + offset + step * (i / 2), pixel.y(), width);
                        } else {
                            painter.line(pixel.x() + 1 - offset - step * (i / 2), pixel.y() + 1,
                                    pixel.x() + 1, pixel.y() + 1 - offset - step * (i / 2), width);
                        }
                    }
                }
            }
        }
    }

    public enum StripeDirection {
        VERTICAL, HORIZONTAL, DIAGONAL;

        StripeDirection next() {
            return switch (this) {
                case VERTICAL -> HORIZONTAL;
                case HORIZONTAL -> DIAGONAL;
                case DIAGONAL -> VERTICAL;
            };
        }
    }
}
