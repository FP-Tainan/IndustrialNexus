package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.item.LaserLensItem;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * Base laser ({@code LaserBaseTile}): as perfuratrizes laser em volta mandam trabalho; a cada 100 sai um minério
 * sorteado pela tabela da profundidade escolhida e do bioma da base. Cada lente da cor do minério soma 5 ao peso dele
 * (a invertida tira 5). Minério que não cabe na saída se perde. Não usa energia (quem gasta são as perfuratrizes).
 */
public class LaserBaseBlockEntity extends MachineBlockEntity {
    public static final int WORK_NEEDED = 100;
    public static final int LENS_BONUS = 5;
    public static final int MAX_DEPTH = 255;
    private static final int[] DEPTH_BUTTONS = {-10, -1, 1, 10};

    private final MachineInventory lenses;
    private final MachineInventory output;
    private int depth;
    private int currentWork;

    public LaserBaseBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.LASER_BASE.get(), pos, state, 0);
        this.lenses = addInventory("lenses", 6, DyeColor.GREEN, 8, 25, 2, stack -> stack.getItem() instanceof LaserLensItem, true);
        this.output = addInventory("output", 18, DyeColor.ORANGE, 50, 25, 6, stack -> false, true);
    }

    /** Chamado por cada operação de uma perfuratriz ligada. */
    public void increaseWork() {
        this.currentWork++;
        setChanged();
    }

    @Override
    public void serverTick() {
        if (this.level == null || this.currentWork < WORK_NEEDED) return;
        ItemStack ore = pickOre(this.level.getBiome(this.worldPosition), this.level.getRandom());
        if (!ore.isEmpty() && this.output.fits(ore)) this.output.insert(ore, false);
        this.currentWork = 0;
        setChanged();
    }

    /** Sorteia pelo peso das faixas da profundidade atual, com o bônus das lentes. */
    public ItemStack pickOre(Holder<Biome> biome, RandomSource random) {
        List<ItemStack> stacks = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();
        int total = 0;
        for (LaserDrillOres.Ore ore : LaserDrillOres.ORES) {
            ItemStack stack = null;
            for (LaserDrillOres.Band band : ore.bands()) {
                if (this.depth < band.minDepth() || this.depth > band.maxDepth() || !band.biomes().test(biome)) continue;
                if (stack == null) stack = ore.stack().get();
                if (stack.isEmpty()) break;
                int weight = band.weight() + lensBonus(ore.lens());
                if (weight <= 0) continue;
                stacks.add(stack);
                weights.add(weight);
                total += weight;
            }
        }
        if (total <= 0) return ItemStack.EMPTY;
        int roll = random.nextInt(total);
        for (int i = 0; i < stacks.size(); i++) {
            roll -= weights.get(i);
            if (roll < 0) return stacks.get(i).copy();
        }
        return ItemStack.EMPTY;
    }

    private int lensBonus(DyeColor color) {
        int bonus = 0;
        for (int slot = 0; slot < this.lenses.size(); slot++) {
            if (this.lenses.getItem(slot).getItem() instanceof LaserLensItem lens && lens.color() == color) {
                bonus += lens.inverted() ? -LENS_BONUS : LENS_BONUS;
            }
        }
        return bonus;
    }

    public int depth() {
        return this.depth;
    }

    public void setDepth(int depth) {
        this.depth = Math.clamp(depth, 0, MAX_DEPTH);
        setChanged();
    }

    public int currentWork() {
        return this.currentWork;
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id < 0 || id >= DEPTH_BUTTONS.length) return false;
        setDepth(this.depth + DEPTH_BUTTONS[id]);
        return true;
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.depth;
            case 1 -> this.currentWork;
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(8, 84, menu -> Component.translatable("gui.industrialnexus.laser_base.status", menu.extra(0), menu.extra(1) * 100 / WORK_NEEDED));
        String[] labels = {"-10", "-1", "+1", "+10"};
        int[] xs = {96, 118, 134, 150};
        int[] widths = {20, 14, 14, 20};
        for (int i = 0; i < labels.length; i++) {
            String label = labels[i];
            gui.button(i, xs[i], 82, widths[i], 12, menu -> Component.literal(label));
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("depth", this.depth);
        output.putInt("current_work", this.currentWork);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.depth = Math.clamp(input.getIntOr("depth", 0), 0, MAX_DEPTH);
        this.currentWork = input.getIntOr("current_work", 0);
    }

    public MachineInventory lenses() {
        return this.lenses;
    }

    public MachineInventory output() {
        return this.output;
    }
}
