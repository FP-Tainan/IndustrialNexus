package net.industrialnexus.steelworks.block.conveyor;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A tampa das esteiras ({@code ConveyorBase.cover} do IE): um bloco de andaime ou de vidro posto por cima, que não deixa
 * pegar os itens que passam (eles ganham 10 tiques de espera) e que a calha aceita como destino. O que serve de tampa
 * ({@code validCoveyorCovers}): andaime de aço ou de alumínio, o de madeira tratada e qualquer vidro.
 */
public final class ConveyorCovers {
    public static final TagKey<Block> STEEL = TagKey.create(Registries.BLOCK, Steelworks.id("scaffoldings/steel"));
    public static final TagKey<Block> ALUMINUM = TagKey.create(Registries.BLOCK, Steelworks.id("scaffoldings/aluminum"));

    /** {@code ConveyorBase.topBox}: a laje de cima, por onde se anda. */
    private static final VoxelShape TOP = Shapes.box(0.0, 0.75, 0.0, 1.0, 1.0, 1.0);
    private static final Map<Direction, VoxelShape[]> SLOPED = new EnumMap<>(Direction.class);

    public static boolean isValid(Block block) {
        if (block == Blocks.AIR) return false;
        BlockState state = block.defaultBlockState();
        return state.is(STEEL) || state.is(ALUMINUM) || block == SWBlocks.TREATED_SCAFFOLD.get() || state.is(ConventionalBlockTags.GLASS_BLOCKS);
    }

    /** A colisão da esteira deitada coberta: a esteira e a laje de cima. */
    public static VoxelShape flatCollision(VoxelShape belt) {
        return Shapes.or(belt, TOP);
    }

    /**
     * {@code ConveyorBase.getBoxes} na rampa: duas caixas, metade cada, uma um bloco acima da outra. Para colidir, só
     * a fatia de cima de cada uma (onde se pisa); para mirar, a caixa inteira.
     */
    public static VoxelShape sloped(Direction facing, boolean up, boolean collision) {
        VoxelShape[] cached = SLOPED.computeIfAbsent(facing, f -> new VoxelShape[4]);
        int key = (up ? 1 : 0) | (collision ? 2 : 0);
        if (cached[key] == null) cached[key] = makeSloped(facing, up, collision);
        return cached[key];
    }

    /** Para colidir, junto com a esteira de 2 px (a colisão de base de toda esteira). */
    private static VoxelShape makeSloped(Direction facing, boolean up, boolean collision) {
        boolean w = facing == Direction.WEST, e = facing == Direction.EAST, n = facing == Direction.NORTH, s = facing == Direction.SOUTH;
        AABB high = new AABB(
                (!w || up) && (!e || !up) ? 0.0 : 0.5, collision ? 1.75 : 0.5, (!n || up) && (!s || !up) ? 0.0 : 0.5,
                (!w || !up) && (!e || up) ? 1.0 : 0.5, 2.0, (!n || !up) && (!s || up) ? 1.0 : 0.5);
        AABB low = new AABB(
                (!w || !up) && (!e || up) ? 0.0 : 0.5, collision ? 1.25 : 0.0, (!n || !up) && (!s || up) ? 0.0 : 0.5,
                (!w || up) && (!e || !up) ? 1.0 : 0.5, 1.5, (!n || up) && (!s || !up) ? 1.0 : 0.5);
        VoxelShape boxes = Shapes.or(Shapes.create(high), Shapes.create(low));
        return collision ? Shapes.or(Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0), boxes) : boxes;
    }

    private static final Map<Integer, VoxelShape> VERTICAL = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * {@code VerticalConveyor.COVERED_SHAPES}: a correia na frente, os lados e as costas (inteiros onde há parede, só
     * o quarto de cima onde outra esteira entra) e, se houver, o pedaço deitado embaixo. Mirar e colidir são o mesmo.
     */
    public static VoxelShape vertical(Direction facing, boolean bottom, boolean left, boolean right, boolean back) {
        int key = facing.get2DDataValue() | (bottom ? 4 : 0) | (left ? 8 : 0) | (right ? 16 : 0) | (back ? 32 : 0);
        return VERTICAL.computeIfAbsent(key, k -> {
            VoxelShape shape = Shapes.or(rotate(new AABB(0.0, 0.0, 0.0, 1.0, 1.0, 0.125), facing),
                    rotate(new AABB(0.0, left ? 0.0 : 0.75, 0.0, 0.0625, 1.0, 1.0), facing),
                    rotate(new AABB(0.9375, right ? 0.0 : 0.75, 0.0, 1.0, 1.0, 1.0), facing),
                    rotate(new AABB(0.0, back ? 0.0 : 0.75, 0.9375, 1.0, 1.0, 1.0), facing));
            return bottom ? Shapes.or(shape, Shapes.box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0)) : shape;
        });
    }

    /** Uma caixa desenhada com a frente para o norte, girada para a frente {@code facing}. */
    static VoxelShape rotate(AABB box, Direction facing) {
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        double ax = 0.5 + (box.minX - 0.5) * right.getStepX() + (box.minZ - 0.5) * back.getStepX();
        double az = 0.5 + (box.minX - 0.5) * right.getStepZ() + (box.minZ - 0.5) * back.getStepZ();
        double bx = 0.5 + (box.maxX - 0.5) * right.getStepX() + (box.maxZ - 0.5) * back.getStepX();
        double bz = 0.5 + (box.maxX - 0.5) * right.getStepZ() + (box.maxZ - 0.5) * back.getStepZ();
        return Shapes.box(Math.min(ax, bx), box.minY, Math.min(az, bz), Math.max(ax, bx), box.maxY, Math.max(az, bz));
    }

    /** {@code ConveyorBlock.makeCovered}: a esteira em item, já com a tampa. */
    public static net.minecraft.world.item.ItemStack covered(net.minecraft.world.level.ItemLike conveyor, Block cover) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(conveyor);
        stack.set(net.industrialnexus.steelworks.registry.SWComponents.CONVEYOR_COVER.get(), cover);
        return stack;
    }

    private ConveyorCovers() {}
}
