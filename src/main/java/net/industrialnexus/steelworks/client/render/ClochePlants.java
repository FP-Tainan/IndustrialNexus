package net.industrialnexus.steelworks.client.render;

import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChorusPlantBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Optional;

/**
 * Como a redoma desenha cada planta ({@code ClocheRenderFunctions} do IE): a escala do conjunto e os blocos, cada um com
 * a sua transformação, pelo crescimento de 0 a 1. Bloco que não existe, ou planta sem idade onde ela é pedida, não
 * desenha nada (no IE a receita nem carregaria).
 */
public final class ClochePlants {
    private ClochePlants() {
    }

    /** Um bloco do desenho e onde ele fica, nas coordenadas do espaço da planta. */
    public record Part(BlockState state, Matrix4f transform) {
    }

    /** {@code getScale}: o quanto o conjunto encolhe no meio da redoma. */
    public static float scale(SWRecipes.ClocheRenderJson render) {
        return switch (render.type()) {
            case "crop" -> 0.875F;
            case "doublecrop", "stacking" -> 0.6875F;
            case "stem" -> 1.0F;
            case "chorus" -> 0.5F;
            default -> 0.75F;
        };
    }

    /** {@code getBlocks}. */
    public static List<Part> parts(SWRecipes.ClocheRenderJson render, float growth) {
        return switch (render.type()) {
            case "crop" -> block(render.block()).map(block -> crop(block, growth)).orElse(List.of());
            case "doublecrop" -> block(render.block()).map(block -> doubleCrop(block, render.doublingAge(), growth)).orElse(List.of());
            case "stacking" -> block(render.block()).map(block -> List.of(
                    new Part(block.defaultBlockState(), new Matrix4f().translation(0, growth - 1, 0)),
                    new Part(block.defaultBlockState(), new Matrix4f().translation(0, growth, 0)))).orElse(List.of());
            case "generic" -> block(render.block()).map(block -> List.of(
                    new Part(block.defaultBlockState(), grown(0.5F - growth / 2, 0, growth)))).orElse(List.of());
            case "doubleflower" -> block(render.block()).filter(block -> block.defaultBlockState().hasProperty(DoublePlantBlock.HALF))
                    .map(block -> List.of(
                            new Part(block.defaultBlockState(), grown(0.5F - growth / 2, 0, growth)),
                            new Part(block.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER),
                                    grown(0.5F - growth / 2, growth, growth)))).orElse(List.of());
            case "stem" -> stem(render, growth);
            case "chorus" -> chorus(growth);
            default -> List.of();
        };
    }

    private static Optional<Block> block(Optional<Identifier> id) {
        return id.flatMap(BuiltInRegistries.BLOCK::getOptional).filter(block -> block != Blocks.AIR);
    }

    /** Posto em {@code (x, y, x)} e encolhido por {@code scale} (a transformação de {@code generic}). */
    private static Matrix4f grown(float x, float y, float scale) {
        return new Matrix4f().translation(x, y, x).scale(scale);
    }

    /** {@code getCropAge}: a idade do {@code CropBlock}, ou a propriedade "age" de qualquer outro. */
    private static Optional<IntegerProperty> age(Block block) {
        Property<?> property = block.getStateDefinition().getProperty("age");
        return property instanceof IntegerProperty age ? Optional.of(age) : Optional.empty();
    }

    private static int maxAge(IntegerProperty age) {
        return age.getPossibleValues().stream().max(Integer::compare).orElse(0);
    }

    private static List<Part> crop(Block block, float growth) {
        if (block instanceof CropBlock crop) {
            int age = Math.min(crop.getMaxAge(), Math.round(crop.getMaxAge() * growth));
            return List.of(new Part(crop.getStateForAge(age), new Matrix4f()));
        }
        return age(block).filter(age -> maxAge(age) > 0).map(age -> {
            int value = Math.min(maxAge(age), Math.round(maxAge(age) * growth));
            return List.of(new Part(block.defaultBlockState().setValue(age, value), new Matrix4f()));
        }).orElse(List.of());
    }

    private static List<Part> doubleCrop(Block block, int doublingAge, float growth) {
        return age(block).filter(age -> maxAge(age) > 0).map(age -> {
            int value = Math.min(maxAge(age), Math.round(maxAge(age) * growth));
            BlockState lower = block.defaultBlockState().setValue(age, value);
            if (value < doublingAge || !lower.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) return List.of(new Part(lower, new Matrix4f()));
            return List.of(new Part(lower, new Matrix4f()),
                    new Part(lower.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), new Matrix4f().translation(0, 1, 0)));
        }).orElse(List.of());
    }

    /** Talo crescendo até 3/8; depois o talo preso e o fruto inchando ao lado dele. */
    private static List<Part> stem(SWRecipes.ClocheRenderJson render, float growth) {
        Optional<Block> crop = block(render.crop()), stem = block(render.stem()), attached = block(render.attachedStem());
        if (crop.isEmpty() || stem.isEmpty() || attached.isEmpty()) return List.of();
        Matrix4f transform = new Matrix4f().translation(0, 0.0625F, 0.25F);
        if (growth < 0.375) {
            BlockState state = stem.get().defaultBlockState();
            if (state.hasProperty(StemBlock.AGE)) state = state.setValue(StemBlock.AGE, Math.round(7.0F * growth / 0.375F));
            return List.of(new Part(state, transform));
        }
        float scale = (growth - 0.375F) / 0.625F * 0.3125F;
        return List.of(new Part(attached.get().defaultBlockState(), transform),
                new Part(crop.get().defaultBlockState(), new Matrix4f().translation(0.5F - scale / 2, 0.5625F - scale, 0.25F - scale / 2).scale(scale)));
    }

    /** Dois troncos e a flor subindo juntos, com o dobro do crescimento. */
    private static List<Part> chorus(float growth) {
        growth *= 2.0F;
        BlockState stem = Blocks.CHORUS_PLANT.defaultBlockState().setValue(ChorusPlantBlock.DOWN, true).setValue(ChorusPlantBlock.UP, true);
        return List.of(new Part(stem, new Matrix4f().translation(0, growth - 2, 0)),
                new Part(stem, new Matrix4f().translation(0, growth - 1, 0)),
                new Part(Blocks.CHORUS_FLOWER.defaultBlockState(), new Matrix4f().translation(0, growth, 0)));
    }
}
