package net.industrialnexus.machines.machine.processing;

import net.industrialnexus.machines.item.LaserLensItem;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Misturador de corantes ({@code DyeMixerTile}): corantes vermelho, verde e azul enchem três reservatórios (3 pontos
 * cada, até 300) e a lente laser escolhe a cor do corante artificial que sai. 100 FE por corante a 10 FE/t.
 */
public class DyeMixerBlockEntity extends ElectricMachineBlockEntity {
    public static final int MAX_LEVEL = 300;
    public static final int PER_DYE = 3;
    private static final String[] PRIMARIES = {"red", "green", "blue"};
    @SuppressWarnings("unchecked")
    private static final TagKey<Item>[] DYE_TAGS = new TagKey[] {
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyes/red")),
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyes/green")),
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "dyes/blue"))};
    /** Vermelho, verde e azul gastos por corante, na ordem das cores do jogo (valores do original). */
    private static final int[][] USAGE = {
            {1, 1, 1}, {1, 1, 1}, {1, 0, 1}, {0, 0, 1}, {0, 1, 1}, {0, 1, 0}, {1, 0, 0}, {1, 1, 1},
            {1, 1, 1}, {0, 0, 1}, {1, 0, 1}, {0, 0, 3}, {1, 1, 1}, {0, 3, 0}, {3, 0, 0}, {1, 1, 1}};

    private final MachineInventory dyes;
    private final MachineInventory lens;
    private final MachineInventory output;
    private final int[] levels = new int[3];

    public DyeMixerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.DYE_MIXER.get(), pos, state, 100, 10);
        this.dyes = addInventory("dyes", 3, DyeColor.RED, 46, 25, 3, (slot, stack) -> stack.is(DYE_TAGS[slot]), false);
        this.lens = addInventory("lens", 1, DyeColor.YELLOW, 132, 25, 1, stack -> stack.getItem() instanceof LaserLensItem item && !item.inverted(), false);
        this.output = addInventory("output", 3, DyeColor.ORANGE, 114, 61, 3, stack -> false, true);
    }

    @Override
    protected void tickMachine() {
        for (int i = 0; i < 3; i++) {
            ItemStack stack = this.dyes.getItem(i);
            if (stack.isEmpty() || this.levels[i] + PER_DYE > MAX_LEVEL) continue;
            stack.shrink(1);
            this.levels[i] += PER_DYE;
            this.dyes.container().setChanged();
        }
    }

    @Override
    protected float work() {
        if (!(this.lens.getItem(0).getItem() instanceof LaserLensItem lensItem)) return 0;
        int[] usage = USAGE[lensItem.color().getId()];
        for (int i = 0; i < 3; i++) {
            if (this.levels[i] < usage[i]) return 0;
        }
        ItemStack result = new ItemStack(IMItems.ARTIFICIAL_DYES.get(lensItem.color().getId()).get());
        if (!this.output.fits(result)) return 0;
        for (int i = 0; i < 3; i++) this.levels[i] -= usage[i];
        this.output.insert(result, false);
        return 1;
    }

    public int level(int index) {
        return this.levels[index];
    }

    @Override
    protected int extraData(int index) {
        return index < 3 ? this.levels[index] : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(46, 47, menu -> Component.translatable("gui.industrialnexus.dye_mixer.levels", menu.extra(0), menu.extra(1), menu.extra(2)));
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        for (int i = 0; i < 3; i++) output.putInt(PRIMARIES[i], this.levels[i]);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        for (int i = 0; i < 3; i++) this.levels[i] = input.getIntOr(PRIMARIES[i], 0);
    }

    public MachineInventory dyes() {
        return this.dyes;
    }

    public MachineInventory lens() {
        return this.lens;
    }

    public MachineInventory output() {
        return this.output;
    }
}
