package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * O que o coletor de plantas sabe colher ({@code PlantRecollectable}), na ordem do original: plantação madura, verruga
 * do Nether, cana e cacto (a base fica), abóbora e melancia, árvores (folhas primeiro, 10 blocos por operação, do
 * mais longe para o mais perto) e chorus todo crescido (a camada de cima por vez).
 */
public final class PlantHarvesters {
    public enum Type { TREE, PLANT, ANY }

    /** Blocos quebrados por operação numa árvore. */
    public static final int TREE_OPERATIONS = 10;
    /** Distância máxima da base da árvore escaneada. */
    public static final int MAX_TREE_DISTANCE = 100;
    private static final int MAX_TREE_BLOCKS = 4_096;

    public interface Harvester {
        Type type();

        boolean canHarvest(ServerLevel level, BlockPos pos, BlockState state);

        List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state, boolean shear);

        /** Falso = continuar neste bloco na próxima operação (árvore ou chorus ainda de pé). */
        boolean moveOn(ServerLevel level, BlockPos pos);
    }

    private static final Map<String, TreeCache> TREES = new HashMap<>();
    private static final Map<String, List<BlockPos>> CHORUS = new HashMap<>();

    public static final List<Harvester> ALL = List.of(
            simple(state -> state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)),
            simple(state -> state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE),
            new TallPlant(),
            simple(state -> state.is(Blocks.PUMPKIN) || state.is(Blocks.MELON)),
            new Tree(),
            new Chorus());

    private PlantHarvesters() {}

    private static String key(ServerLevel level, BlockPos pos) {
        return level.dimension() + "@" + pos.asLong();
    }

    private static List<ItemStack> breakBlock(ServerLevel level, BlockPos pos, BlockState state) {
        List<ItemStack> drops = new ArrayList<>(IMFakePlayer.drops(level, pos, state));
        level.removeBlock(pos, false);
        return drops;
    }

    private interface StatePredicate {
        boolean test(BlockState state);
    }

    private static Harvester simple(StatePredicate ready) {
        return new Harvester() {
            @Override
            public Type type() {
                return Type.PLANT;
            }

            @Override
            public boolean canHarvest(ServerLevel level, BlockPos pos, BlockState state) {
                return ready.test(state);
            }

            @Override
            public List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state, boolean shear) {
                return breakBlock(level, pos, state);
            }

            @Override
            public boolean moveOn(ServerLevel level, BlockPos pos) {
                return true;
            }
        };
    }

    /** Cana e cacto: colhe os blocos de cima e deixa a base para crescer de novo. */
    private static final class TallPlant implements Harvester {
        @Override
        public Type type() {
            return Type.PLANT;
        }

        private static boolean isTall(Block block) {
            return block instanceof SugarCaneBlock || block instanceof CactusBlock;
        }

        @Override
        public boolean canHarvest(ServerLevel level, BlockPos pos, BlockState state) {
            return isTall(state.getBlock()) && level.getBlockState(pos.above()).is(state.getBlock());
        }

        @Override
        public List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state, boolean shear) {
            List<ItemStack> drops = new ArrayList<>();
            for (int dy = 2; dy >= 1; dy--) {
                BlockPos above = pos.above(dy);
                BlockState aboveState = level.getBlockState(above);
                if (aboveState.is(state.getBlock())) drops.addAll(breakBlock(level, above, aboveState));
            }
            return drops;
        }

        @Override
        public boolean moveOn(ServerLevel level, BlockPos pos) {
            return true;
        }
    }

    /** Árvores: escaneia troncos e folhas ligados à base e corta de fora para dentro, folhas antes. */
    private static final class Tree implements Harvester {
        @Override
        public Type type() {
            return Type.TREE;
        }

        @Override
        public boolean canHarvest(ServerLevel level, BlockPos pos, BlockState state) {
            return TREES.containsKey(key(level, pos)) || state.is(BlockTags.LOGS);
        }

        @Override
        public List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state, boolean shear) {
            String key = key(level, pos);
            TreeCache cache = TREES.get(key);
            if (cache == null || cache.isEmpty()) {
                cache = new TreeCache(level, pos);
                TREES.put(key, cache);
            }
            List<ItemStack> drops = new ArrayList<>();
            for (int i = 0; i < TREE_OPERATIONS && !cache.isEmpty(); i++) {
                PriorityQueue<BlockPos> queue = cache.leaves.isEmpty() ? cache.wood : cache.leaves;
                BlockPos target = queue.poll();
                BlockState targetState = level.getBlockState(target);
                if (!targetState.is(BlockTags.LOGS) && !targetState.is(BlockTags.LEAVES)) continue;
                if (shear && targetState.is(BlockTags.LEAVES)) {
                    drops.add(new ItemStack(targetState.getBlock()));
                    level.removeBlock(target, false);
                } else {
                    drops.addAll(breakBlock(level, target, targetState));
                }
            }
            if (cache.isEmpty()) TREES.remove(key);
            return drops;
        }

        @Override
        public boolean moveOn(ServerLevel level, BlockPos pos) {
            return !TREES.containsKey(key(level, pos));
        }
    }

    private static final class TreeCache {
        final PriorityQueue<BlockPos> wood;
        final PriorityQueue<BlockPos> leaves;

        TreeCache(ServerLevel level, BlockPos base) {
            Comparator<BlockPos> farthestFirst = Comparator.comparingDouble((BlockPos p) -> p.distSqr(base)).reversed();
            this.wood = new PriorityQueue<>(farthestFirst);
            this.leaves = new PriorityQueue<>(farthestFirst);
            Set<BlockPos> visited = new HashSet<>();
            Deque<BlockPos> stack = new ArrayDeque<>();
            stack.push(base);
            visited.add(base);
            while (!stack.isEmpty() && visited.size() < MAX_TREE_BLOCKS) {
                BlockPos current = stack.pop();
                BlockState state = level.getBlockState(current);
                boolean log = state.is(BlockTags.LOGS);
                if (!log && !state.is(BlockTags.LEAVES)) continue;
                (log ? this.wood : this.leaves).add(current);
                for (BlockPos neighbour : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                    if (neighbour.getY() < base.getY() || neighbour.distSqr(base) > MAX_TREE_DISTANCE * MAX_TREE_DISTANCE) continue;
                    BlockPos immutable = neighbour.immutable();
                    if (visited.add(immutable)) stack.push(immutable);
                }
            }
        }

        boolean isEmpty() {
            return this.wood.isEmpty() && this.leaves.isEmpty();
        }
    }

    /** Chorus: só colhe quando todas as flores estão mortas; tira a camada mais alta de cada vez. */
    private static final class Chorus implements Harvester {
        @Override
        public Type type() {
            return Type.PLANT;
        }

        private static boolean isChorus(BlockState state) {
            return state.is(Blocks.CHORUS_PLANT) || state.is(Blocks.CHORUS_FLOWER);
        }

        private static List<BlockPos> scan(ServerLevel level, BlockPos base) {
            List<BlockPos> found = new ArrayList<>();
            Set<BlockPos> visited = new HashSet<>();
            Deque<BlockPos> stack = new ArrayDeque<>();
            stack.push(base);
            visited.add(base);
            while (!stack.isEmpty() && found.size() < 1_024) {
                BlockPos current = stack.pop();
                if (!isChorus(level.getBlockState(current))) continue;
                found.add(current);
                for (BlockPos neighbour : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                    BlockPos immutable = neighbour.immutable();
                    if (immutable.distSqr(base) <= 1_000 && visited.add(immutable)) stack.push(immutable);
                }
            }
            return found;
        }

        @Override
        public boolean canHarvest(ServerLevel level, BlockPos pos, BlockState state) {
            if (CHORUS.containsKey(key(level, pos))) return true;
            if (!isChorus(state)) return false;
            List<BlockPos> blocks = scan(level, pos);
            for (BlockPos block : blocks) {
                BlockState blockState = level.getBlockState(block);
                if (blockState.is(Blocks.CHORUS_FLOWER) && blockState.getValue(ChorusFlowerBlock.AGE) < ChorusFlowerBlock.DEAD_AGE) return false;
            }
            CHORUS.put(key(level, pos), blocks);
            return true;
        }

        @Override
        public List<ItemStack> harvest(ServerLevel level, BlockPos pos, BlockState state, boolean shear) {
            String key = key(level, pos);
            List<BlockPos> blocks = CHORUS.get(key);
            List<ItemStack> drops = new ArrayList<>();
            if (blocks == null || blocks.isEmpty()) {
                CHORUS.remove(key);
                return drops;
            }
            int top = blocks.stream().mapToInt(BlockPos::getY).max().orElse(pos.getY());
            for (BlockPos block : List.copyOf(blocks)) {
                if (block.getY() != top) continue;
                BlockState blockState = level.getBlockState(block);
                if (blockState.is(Blocks.CHORUS_FLOWER)) {
                    drops.add(new ItemStack(Blocks.CHORUS_FLOWER));
                    level.removeBlock(block, false);
                } else if (isChorus(blockState)) {
                    drops.addAll(breakBlock(level, block, blockState));
                }
                blocks.remove(block);
            }
            if (blocks.isEmpty()) CHORUS.remove(key);
            return drops;
        }

        @Override
        public boolean moveOn(ServerLevel level, BlockPos pos) {
            return !CHORUS.containsKey(key(level, pos));
        }
    }
}
