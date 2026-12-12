package net.industrialnexus.steelworks.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * A esteira com tampa na mão, no chão e na moldura: as caixas da tampa por cima do modelo do item, com a frente para o
 * norte e as duas paredes (no IE, o modelo do item é o da esteira sem vizinhos, com a tampa do componente).
 */
public final class ConveyorCoverItemRenderer implements SpecialModelRenderer<Block> {
    private final boolean vertical;

    private ConveyorCoverItemRenderer(boolean vertical) {
        this.vertical = vertical;
    }

    @Override
    public void submit(@Nullable Block cover, PoseStack pose, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        if (cover == null || cover == Blocks.AIR) return;
        ConveyorCoverDrawing.submit(pose, collector, cover, Direction.NORTH, 0,
                this.vertical ? ConveyorCoverDrawing.vertical(false, false, true, true) : ConveyorCoverDrawing.flat(true, true), light);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        output.accept(new Vector3f(0, 0, 0));
        output.accept(new Vector3f(1, 1, 1));
    }

    @Override
    public @Nullable Block extractArgument(ItemStack stack) {
        return stack.get(SWComponents.CONVEYOR_COVER.get());
    }

    public record Unbaked(boolean vertical) implements SpecialModelRenderer.Unbaked<Block> {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("vertical", false).forGetter(Unbaked::vertical)).apply(instance, Unbaked::new));

        @Override
        public SpecialModelRenderer<Block> bake(BakingContext context) {
            return new ConveyorCoverItemRenderer(this.vertical);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Block>> type() {
            return CODEC;
        }
    }
}
