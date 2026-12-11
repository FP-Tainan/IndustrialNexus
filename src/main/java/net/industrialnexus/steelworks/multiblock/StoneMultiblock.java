package net.industrialnexus.steelworks.multiblock;

import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

/**
 * Estrutura de pedra do IE ({@code StoneMultiblock}/{@code TemplateMultiblock}): uma caixa de tijolos que o martelo
 * transforma nas partes de um bloco só. Cada parte guarda a direção da frente e o próprio índice; o bloco-mestre
 * (o único com block entity) sai dessas duas coisas.
 *
 * <p>Coordenadas locais: {@code x} da esquerda para a direita de quem olha a frente, {@code y} para cima e {@code z}
 * de trás para a frente; a frente fica em {@code z = depth - 1}. São as mesmas do molde ({@code .nbt}) do IE.
 *
 * <p>O molde pode ter casas de ar (ficam de fora) e casas de outro bloco (o funil em cima do alto-forno aprimorado).
 */
public final class StoneMultiblock {
    private final String name;
    private final Supplier<? extends Block> brick;
    private final Supplier<? extends StoneMultiblockBlock> formed;
    private final int width;
    private final int height;
    private final int depth;
    private final BlockPos master;
    private final BlockPos trigger;
    private final Map<BlockPos, Supplier<? extends Block>> special = new HashMap<>();
    private final Set<BlockPos> empty = new HashSet<>();
    /** Casas que conferem o estado (a esteira para o lado certo) e voltam com ele ao desmontar. */
    private final Map<BlockPos, java.util.function.BiPredicate<BlockState, Direction>> checks = new HashMap<>();
    private final Map<BlockPos, java.util.function.Function<Direction, BlockState>> restores = new HashMap<>();
    /** O que acontece no servidor logo depois de formar (a escavadeira forma a roda junto). */
    private @Nullable FormListener formListener;

    /** Chamado no servidor depois que a estrutura forma, com o mestre e a frente. */
    public interface FormListener {
        void formed(Level level, BlockPos masterPos, Direction facing);
    }

    /**
     * @param master  casa local do bloco-mestre
     * @param trigger casa local que o martelo tem de bater, na frente
     */
    public StoneMultiblock(String name, Supplier<? extends Block> brick, Supplier<? extends StoneMultiblockBlock> formed,
                           int width, int height, int depth, BlockPos master, BlockPos trigger) {
        this.name = name;
        this.brick = brick;
        this.formed = formed;
        this.width = width;
        this.height = height;
        this.depth = depth;
        this.master = master;
        this.trigger = trigger;
    }

    /** No molde, a casa {@code local} é {@code block} em vez do tijolo. */
    public StoneMultiblock with(BlockPos local, Supplier<? extends Block> block) {
        this.special.put(local.immutable(), block);
        return this;
    }

    /** No molde, a casa {@code local} é ar: fica fora da estrutura. */
    /**
     * A casa {@code local} só serve se {@code accepts} aceitar o estado, dada a frente; ao desmontar, volta como
     * {@code restore} manda (o IE confere o molde com os estados e devolve os blocos girados).
     */
    public StoneMultiblock rule(BlockPos local, java.util.function.BiPredicate<BlockState, Direction> accepts,
                                java.util.function.Function<Direction, BlockState> restore) {
        this.checks.put(local.immutable(), accepts);
        this.restores.put(local.immutable(), restore);
        return this;
    }

    /** Ao formar, chama {@code listener} (o {@code createStructure} que o IE estende). */
    public StoneMultiblock afterForming(FormListener listener) {
        this.formListener = listener;
        return this;
    }

    public StoneMultiblock air(BlockPos local) {
        this.empty.add(local.immutable());
        return this;
    }

    /** O bloco do molde na casa {@code local}; nulo se ela for ar. */
    public @Nullable Block expected(BlockPos local) {
        if (this.empty.contains(local)) return null;
        Supplier<? extends Block> block = this.special.get(local);
        return block != null ? block.get() : brick();
    }

    public boolean isPart(int index) {
        return !this.empty.contains(local(index));
    }

    public String name() {
        return this.name;
    }

    public Block brick() {
        return this.brick.get();
    }

    public StoneMultiblockBlock formed() {
        return this.formed.get();
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    public int depth() {
        return this.depth;
    }

    public int parts() {
        return this.width * this.height * this.depth;
    }

    public int index(int x, int y, int z) {
        return (y * this.depth + z) * this.width + x;
    }

    public BlockPos local(int index) {
        return new BlockPos(index % this.width, index / (this.width * this.depth), (index / this.width) % this.depth);
    }

    public int masterIndex() {
        return index(this.master.getX(), this.master.getY(), this.master.getZ());
    }

    /** Onde fica, no mundo, a casa local {@code local} de uma estrutura com a frente virada para {@code facing}. */
    public BlockPos toWorld(BlockPos masterPos, Direction facing, BlockPos local) {
        return masterPos.relative(facing, local.getZ() - this.master.getZ())
                .relative(facing.getCounterClockWise(), local.getX() - this.master.getX())
                .above(local.getY() - this.master.getY());
    }

    /**
     * Um ponto do molde (contínuo, em blocos) no mundo, numa estrutura com a frente para {@code facing}: a mesma conta de
     * {@link #toWorld(BlockPos, Direction, BlockPos)}, girando em volta do centro das casas.
     */
    public Vec3 toWorld(BlockPos masterPos, Direction facing, Vec3 local) {
        double x = local.x - this.master.getX() - 0.5, z = local.z - this.master.getZ() - 0.5;
        Direction side = facing.getCounterClockWise();
        return new Vec3(masterPos.getX() + 0.5 + x * side.getStepX() + z * facing.getStepX(),
                masterPos.getY() + local.y - this.master.getY(),
                masterPos.getZ() + 0.5 + x * side.getStepZ() + z * facing.getStepZ());
    }

    /** Uma caixa do molde no mundo ({@code toAbsolute} do IE). */
    public AABB toWorld(BlockPos masterPos, Direction facing, AABB local) {
        Vec3 a = toWorld(masterPos, facing, new Vec3(local.minX, local.minY, local.minZ));
        Vec3 b = toWorld(masterPos, facing, new Vec3(local.maxX, local.maxY, local.maxZ));
        return new AABB(a, b);
    }

    /**
     * Uma forma escrita nas coordenadas do molde (como as {@code *Shapes} do IE) girada para uma estrutura com a frente
     * para {@code facing}; com a frente para o sul o molde já é o mundo.
     */
    public static VoxelShape rotate(VoxelShape shape, Direction facing) {
        if (facing == Direction.SOUTH || shape.isEmpty()) return shape;
        VoxelShape rotated = Shapes.empty();
        Direction side = facing.getCounterClockWise();
        for (AABB box : shape.toAabbs()) {
            double[] xs = {box.minX - 0.5, box.maxX - 0.5}, zs = {box.minZ - 0.5, box.maxZ - 0.5};
            double minX = 1, maxX = 0, minZ = 1, maxZ = 0;
            for (double x : xs) {
                for (double z : zs) {
                    double wx = 0.5 + x * side.getStepX() + z * facing.getStepX();
                    double wz = 0.5 + x * side.getStepZ() + z * facing.getStepZ();
                    minX = Math.min(minX, wx);
                    maxX = Math.max(maxX, wx);
                    minZ = Math.min(minZ, wz);
                    maxZ = Math.max(maxZ, wz);
                }
            }
            rotated = Shapes.or(rotated, Shapes.box(minX, box.minY, minZ, maxX, box.maxY, maxZ));
        }
        return rotated.optimize();
    }

    /** O bloco-mestre de uma parte formada. */
    public BlockPos masterOf(BlockPos partPos, BlockState partState) {
        return masterOf(partPos, partState.getValue(StoneMultiblockBlock.FACING), partState.getValue(formed().part()));
    }

    private BlockPos masterOf(BlockPos partPos, Direction facing, int index) {
        BlockPos local = local(index);
        return partPos.relative(facing, this.master.getZ() - local.getZ())
                .relative(facing.getCounterClockWise(), this.master.getX() - local.getX())
                .above(this.master.getY() - local.getY());
    }

    /** As casas da estrutura no mundo, pelo índice; as de ar ficam nulas. */
    public List<@Nullable BlockPos> positions(BlockPos masterPos, Direction facing) {
        List<BlockPos> positions = new ArrayList<>(parts());
        for (int i = 0; i < parts(); i++) positions.add(isPart(i) ? toWorld(masterPos, facing, local(i)) : null);
        return positions;
    }

    /**
     * Martelo na face {@code face} do bloco {@code clicked}: se a caixa do molde está completa, forma a estrutura com
     * a frente para esse lado. No cliente só confere.
     *
     * <p>O IE só aceita o golpe na casa de gatilho; aqui ela é tentada primeiro e depois qualquer outra casa da frente,
     * para não obrigar a acertar um bloco certo numa parede de tijolos iguais.
     */
    public boolean tryForm(Level level, BlockPos clicked, Direction face) {
        if (!face.getAxis().isHorizontal()) return false;
        BlockState clickedState = level.getBlockState(clicked);
        List<BlockPos> candidates = new ArrayList<>();
        candidates.add(this.trigger);
        for (int y = 0; y < this.height; y++) {
            for (int x = 0; x < this.width; x++) {
                BlockPos local = new BlockPos(x, y, this.depth - 1);
                if (!local.equals(this.trigger)) candidates.add(local);
            }
        }
        for (BlockPos candidate : candidates) {
            Block expected = expected(candidate);
            if (expected == null || !clickedState.is(expected)) continue;
            BlockPos masterPos = masterOf(clicked, face, index(candidate.getX(), candidate.getY(), candidate.getZ()));
            if (matches(level, masterPos, face)) {
                if (!level.isClientSide()) form(level, masterPos, face);
                return true;
            }
        }
        return false;
    }

    private boolean matches(Level level, BlockPos masterPos, Direction facing) {
        for (int i = 0; i < parts(); i++) {
            Block expected = expected(local(i));
            if (expected == null) continue;
            BlockState found = level.getBlockState(toWorld(masterPos, facing, local(i)));
            if (!found.is(expected)) return false;
            var check = this.checks.get(local(i));
            if (check != null && !check.test(found, facing)) return false;
        }
        return true;
    }

    private void form(Level level, BlockPos masterPos, Direction facing) {
        StoneMultiblockBlock block = formed();
        BlockState base = block.defaultBlockState().setValue(StoneMultiblockBlock.FACING, facing);
        List<BlockPos> positions = positions(masterPos, facing);
        for (int i = 0; i < positions.size(); i++) {
            if (positions.get(i) != null) level.setBlock(positions.get(i), base.setValue(block.part(), i), Block.UPDATE_ALL);
        }
        if (this.formListener != null) this.formListener.formed(level, masterPos, facing);
    }

    /**
     * Uma parte saiu do mundo: as outras voltam a ser tijolos (o mestre, ao sair, derruba o que tinha dentro). A troca
     * vai sem atualizar os vizinhos, para não chamar o desmonte de novo a cada parte.
     */
    public void disassemble(Level level, BlockPos brokenPos, BlockState brokenState) {
        StoneMultiblockBlock block = formed();
        Direction facing = brokenState.getValue(StoneMultiblockBlock.FACING);
        BlockPos masterPos = masterOf(brokenPos, brokenState);
        List<BlockPos> changed = new ArrayList<>();
        for (int i = 0; i < parts(); i++) {
            Block original = expected(local(i));
            if (original == null) continue;
            BlockPos pos = toWorld(masterPos, facing, local(i));
            if (pos.equals(brokenPos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(block) && state.getValue(StoneMultiblockBlock.FACING) == facing && state.getValue(block.part()) == i) {
                var restore = this.restores.get(local(i));
                level.setBlock(pos, restore != null ? restore.apply(facing) : original.defaultBlockState(), Block.UPDATE_CLIENTS);
                changed.add(pos);
            }
        }
        // cercas e afins voltam ligadas aos vizinhos, como estavam antes do martelo
        for (BlockPos pos : changed) {
            BlockState restored = level.getBlockState(pos);
            BlockState shaped = Block.updateFromNeighbourShapes(restored, level, pos);
            if (shaped != restored) level.setBlock(pos, shaped, Block.UPDATE_CLIENTS);
        }
        for (BlockPos pos : changed) level.updateNeighborsAt(pos, level.getBlockState(pos).getBlock());
    }

    /** Acende ou apaga todas as partes (a frente muda de textura). */
    public void setActive(Level level, BlockPos masterPos, Direction facing, boolean active) {
        StoneMultiblockBlock block = formed();
        for (BlockPos pos : positions(masterPos, facing)) {
            if (pos == null) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(block) && state.getValue(StoneMultiblockBlock.FACING) == facing
                    && state.getValue(StoneMultiblockBlock.ACTIVE) != active) {
                level.setBlock(pos, state.setValue(StoneMultiblockBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
        }
    }
}
