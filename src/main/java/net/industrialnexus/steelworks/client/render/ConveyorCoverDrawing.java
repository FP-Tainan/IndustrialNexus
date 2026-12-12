package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.industrialnexus.steelworks.block.conveyor.ConveyorBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * O desenho da tampa das esteiras ({@code BasicConveyorRender.addCoverToQuads} e {@code VerticalConveyorRender.addCoverQuads}
 * do IE): caixas com as figuras do bloco da tampa, num quadro com a frente para o norte, giradas para a frente da
 * esteira. Na rampa, os cantos da frente (subindo) ou de trás (descendo) sobem um bloco. As figuras de cada face e as
 * coordenadas de textura são as do IE ({@code ModelUtils.createBakedBox}).
 */
public final class ConveyorCoverDrawing {
    /** Uma caixa do desenho: de onde a onde, se acompanha a rampa e se só tem as faces do lado (as paredes). */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1, boolean sloped, boolean sidesOnly) {}

    /** As figuras de cada face e a camada do bloco da tampa ({@code makeCoverTextureGetter}), do modelo de agora. */
    public record Sprites(Object model, Map<Direction, TextureAtlasSprite> faces, TextureAtlasSprite particle, boolean translucent) {
        TextureAtlasSprite get(Direction face) {
            return this.faces.getOrDefault(face, this.particle);
        }
    }

    private static final Map<Block, Sprites> SPRITES = new java.util.concurrent.ConcurrentHashMap<>();

    /** Guardadas por bloco; recarregados os recursos, o modelo muda e elas são lidas de novo. */
    public static Sprites sprites(Block cover) {
        BlockState state = cover.defaultBlockState();
        var models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        var model = models.get(state);
        Sprites cached = SPRITES.get(cover);
        if (cached != null && cached.model() == model) return cached;
        {
            List<BlockStateModelPart> parts = new ArrayList<>();
            model.collectParts(RandomSource.create(42L), parts);
            Map<Direction, TextureAtlasSprite> faces = new EnumMap<>(Direction.class);
            boolean translucent = false;
            for (BlockStateModelPart part : parts) {
                for (Direction face : Direction.values()) {
                    for (BakedQuad quad : part.getQuads(face)) {
                        faces.put(face, quad.materialInfo().sprite());
                        translucent |= "TRANSLUCENT".equals(quad.materialInfo().layer().name());
                    }
                }
                for (BakedQuad quad : part.getQuads(null)) {
                    faces.put(quad.direction(), quad.materialInfo().sprite());
                    translucent |= "TRANSLUCENT".equals(quad.materialInfo().layer().name());
                }
            }
            Sprites made = new Sprites(model, faces, models.getParticleMaterial(state).sprite(), translucent);
            SPRITES.put(cover, made);
            return made;
        }
    }

    /** As caixas da tampa da esteira deitada ou em rampa; {@code left}/{@code right}: se a parede daquele lado aparece. */
    public static List<Box> flat(boolean left, boolean right) {
        List<Box> boxes = new ArrayList<>();
        boxes.add(new Box(0, 0.75F, 0, 1, 1, 1, true, false));
        if (left) boxes.add(new Box(0, 0.1875F, 0, 0.0625F, 0.75F, 1, true, true));
        else {
            boxes.add(new Box(0, 0.1875F, 0, 0.0625F, 0.75F, 0.0625F, false, true));
            boxes.add(new Box(0, 0.1875F, 0.9375F, 0.0625F, 0.75F, 1, false, true));
        }
        if (right) boxes.add(new Box(0.9375F, 0.1875F, 0, 1, 0.75F, 1, true, true));
        else {
            boxes.add(new Box(0.9375F, 0.1875F, 0, 1, 0.75F, 0.0625F, false, true));
            boxes.add(new Box(0.9375F, 0.1875F, 0.9375F, 1, 0.75F, 1, false, true));
        }
        return boxes;
    }

    /**
     * As caixas da tampa da vertical: sem o pedaço deitado, as costas grossas e os dois lados; com ele, a borda de cima,
     * as costas (abertas embaixo se outra esteira entra por trás) e os lados, mais baixos do lado em que entra esteira.
     */
    public static List<Box> vertical(boolean bottom, boolean straightInput, boolean left, boolean right) {
        List<Box> boxes = new ArrayList<>();
        if (!bottom) {
            boxes.add(new Box(0, 0, 0.75F, 1, 1, 1, false, false));
            boxes.add(new Box(0, 0, 0.1875F, 0.0625F, 1, 0.75F, false, false));
            boxes.add(new Box(0.9375F, 0, 0.1875F, 1, 1, 0.75F, false, false));
            return boxes;
        }
        boxes.add(new Box(0.0625F, 0.9375F, 0.75F, 0.9375F, 1, 0.9375F, false, false));
        if (!straightInput) boxes.add(new Box(0, 0.1875F, 0.9375F, 1, 1, 1, false, false));
        else {
            boxes.add(new Box(0, 0.75F, 0.9375F, 1, 1, 1, false, false));
            boxes.add(new Box(0, 0.1875F, 0.9375F, 0.0625F, 0.75F, 1, false, false));
            boxes.add(new Box(0.9375F, 0.1875F, 0.9375F, 1, 0.75F, 1, false, false));
        }
        boxes.add(left ? new Box(0, 0.1875F, 0.1875F, 0.0625F, 1, 0.9375F, false, false)
                : new Box(0, 0.75F, 0.1875F, 0.0625F, 1, 0.9375F, false, false));
        boxes.add(right ? new Box(0.9375F, 0.1875F, 0.1875F, 1, 1, 0.9375F, false, false)
                : new Box(0.9375F, 0.75F, 0.1875F, 1, 1, 0.9375F, false, false));
        return boxes;
    }

    /**
     * Desenha as caixas. {@code slope}: 1 sobe (a frente, z = 0, ganha um bloco), -1 desce (as costas, z = 1), 0 deitada.
     * A pose já tem de estar no canto do bloco.
     */
    public static void submit(PoseStack pose, SubmitNodeCollector collector, Block cover, Direction facing, int slope, List<Box> boxes, int light) {
        Sprites sprites = sprites(cover);
        RenderType type = sprites.translucent() ? RenderTypes.entityTranslucent(sprites.particle().atlasLocation())
                : RenderTypes.entityCutout(sprites.particle().atlasLocation());
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        pose.rotate(new org.joml.Quaternionf().rotateY((float) Math.toRadians(yaw(facing))));
        pose.translate(-0.5F, -0.5F, -0.5F);
        collector.submitCustomGeometry(pose, type, (matrix, consumer) -> {
            for (Box box : boxes) drawBox(matrix, consumer, box, slope, sprites, light);
        });
        pose.popPose();
    }

    /** O giro de {@code Matrix4(facing)} do IE: norte sem giro, sul meia-volta, leste -90°, oeste +90° em Y. */
    private static float yaw(Direction facing) {
        return switch (facing) {
            case SOUTH -> 180F;
            case EAST -> -90F;
            case WEST -> 90F;
            default -> 0F;
        };
    }

    private static void drawBox(PoseStack.Pose matrix, VertexConsumer consumer, Box b, int slope, Sprites sprites, int light) {
        for (Direction face : Direction.values()) {
            if (b.sidesOnly() && face.getAxis() == Direction.Axis.Y) continue;
            TextureAtlasSprite sprite = sprites.get(face);
            float[][] corners = corners(b, face);
            for (float[] c : corners) {
                float u, v;
                switch (face) {
                    case DOWN -> { u = c[0] * 16; v = 16 - c[2] * 16; }
                    case UP -> { u = c[0] * 16; v = c[2] * 16; }
                    case NORTH -> { u = (b.x0() + b.x1() - c[0]) * 16; v = 16 - c[1] * 16; }
                    case SOUTH -> { u = c[0] * 16; v = 16 - c[1] * 16; }
                    case WEST -> { u = c[2] * 16; v = 16 - c[1] * 16; }
                    default -> { u = 16 - c[2] * 16; v = 16 - c[1] * 16; }
                }
                float y = c[1];
                if (b.sloped() && slope != 0 && c[2] == (slope > 0 ? 0F : 1F)) y += 1;
                consumer.addVertex(matrix, c[0], y, c[2]).setColor(-1)
                        .setUv(sprite.getU(u / 16F), sprite.getV(v / 16F))
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                        .setNormal(matrix, face.getStepX(), face.getStepY(), face.getStepZ());
            }
        }
    }

    /** Os quatro cantos de uma face, no sentido anti-horário visto de fora (como os do jogo). */
    private static float[][] corners(Box b, Direction face) {
        float x0 = b.x0(), y0 = b.y0(), z0 = b.z0(), x1 = b.x1(), y1 = b.y1(), z1 = b.z1();
        return switch (face) {
            case DOWN -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
            case UP -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
            case NORTH -> new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
            case SOUTH -> new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
            case WEST -> new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
            case EAST -> new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
        };
    }

    private ConveyorCoverDrawing() {}
}
