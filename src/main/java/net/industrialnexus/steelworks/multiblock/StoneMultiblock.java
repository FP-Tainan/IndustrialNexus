package net.industrialnexus.steelworks.multiblock;

import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Estrutura de pedra do IE ({@code StoneMultiblock}/{@code TemplateMultiblock}): uma caixa de tijolos que o martelo
 * transforma nas partes de um bloco só. Cada parte guarda a direção da frente e o próprio índice; o bloco-mestre
 * (o único com block entity) sai dessas duas coisas.
 *
 * <p>Coordenadas locais: {@code x} da esquerda para a direita de quem olha a frente, {@code y} para cima e {@code z}
 * de trás para a frente; a frente fica em {@code z = depth - 1}.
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

    public List<BlockPos> positions(BlockPos masterPos, Direction facing) {
        List<BlockPos> positions = new ArrayList<>(parts());
        for (int i = 0; i < parts(); i++) positions.add(toWorld(masterPos, facing, local(i)));
        return positions;
    }

    /**
     * Martelo na face {@code face} do bloco {@code clicked}: se ali é a casa de gatilho de uma caixa completa de
     * tijolos, forma a estrutura com a frente para esse lado. No cliente só confere.
     */
    public boolean tryForm(Level level, BlockPos clicked, Direction face) {
        if (!face.getAxis().isHorizontal() || !level.getBlockState(clicked).is(brick())) return false;
        BlockPos masterPos = masterOf(clicked, face, index(this.trigger.getX(), this.trigger.getY(), this.trigger.getZ()));
        List<BlockPos> positions = positions(masterPos, face);
        for (BlockPos pos : positions) {
            if (!level.getBlockState(pos).is(brick())) return false;
        }
        if (level.isClientSide()) return true;
        StoneMultiblockBlock block = formed();
        BlockState base = block.defaultBlockState().setValue(StoneMultiblockBlock.FACING, face);
        for (int i = 0; i < positions.size(); i++) {
            level.setBlock(positions.get(i), base.setValue(block.part(), i), Block.UPDATE_ALL);
        }
        return true;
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
            BlockPos pos = toWorld(masterPos, facing, local(i));
            if (pos.equals(brokenPos)) continue;
            BlockState state = level.getBlockState(pos);
            if (state.is(block) && state.getValue(StoneMultiblockBlock.FACING) == facing && state.getValue(block.part()) == i) {
                level.setBlock(pos, brick().defaultBlockState(), Block.UPDATE_CLIENTS);
                changed.add(pos);
            }
        }
        for (BlockPos pos : changed) level.updateNeighborsAt(pos, brick());
    }

    /** Acende ou apaga todas as partes (a frente muda de textura). */
    public void setActive(Level level, BlockPos masterPos, Direction facing, boolean active) {
        StoneMultiblockBlock block = formed();
        for (BlockPos pos : positions(masterPos, facing)) {
            BlockState state = level.getBlockState(pos);
            if (state.is(block) && state.getValue(StoneMultiblockBlock.FACING) == facing
                    && state.getValue(StoneMultiblockBlock.ACTIVE) != active) {
                level.setBlock(pos, state.setValue(StoneMultiblockBlock.ACTIVE, active), Block.UPDATE_CLIENTS);
            }
        }
    }
}
