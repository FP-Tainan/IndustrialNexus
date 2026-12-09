package net.industrialnexus.machines.machine.processing;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Congelador ({@code FrosterTile}): transforma água em bola de neve (250 CL), gelo (1.000 CL) ou gelo compactado
 * (2.500 CL), conforme o modo escolhido na GUI. 4.000 FE por item a 40 FE/t.
 */
public class FrosterBlockEntity extends ElectricMachineBlockEntity {
    public static final int BUTTON_PREVIOUS = 0;
    public static final int BUTTON_NEXT = 1;

    public enum Mode {
        NONE(null, 0), SNOW(Items.SNOWBALL, 250), ICE(Items.ICE, 1_000), PACKED(Items.PACKED_ICE, 2_500);

        public final @Nullable Item item;
        public final int water;

        Mode(@Nullable Item item, int water) {
            this.item = item;
            this.water = water;
        }
    }

    private final MachineTank water;
    private final MachineInventory output;
    private Mode mode = Mode.NONE;

    public FrosterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.FROSTER.get(), pos, state, 4_000, 40);
        this.water = addTank("water", 8_000, DyeColor.BLUE, 48, 25, variant -> variant.isOf(Fluids.WATER), true, false);
        this.output = addInventory("output", 9, DyeColor.ORANGE, 111, 25, 3, stack -> false, true);
    }

    @Override
    protected float work() {
        if (this.mode.item == null) return 0;
        ItemStack result = new ItemStack(this.mode.item);
        if (!this.water.has(Fluids.WATER, this.mode.water * MachineTank.MB) || !this.output.fits(result)) return 0;
        this.water.drain(this.mode.water * MachineTank.MB);
        this.output.insert(result, false);
        return 1;
    }

    public Mode mode() {
        return this.mode;
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != BUTTON_PREVIOUS && id != BUTTON_NEXT) return false;
        Mode[] modes = Mode.values();
        this.mode = modes[Math.floorMod(this.mode.ordinal() + (id == BUTTON_NEXT ? 1 : -1), modes.length)];
        setChanged();
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.mode.ordinal() : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.button(BUTTON_PREVIOUS, 71, 25, 16, 12, menu -> Component.literal("<"));
        gui.button(BUTTON_NEXT, 89, 25, 16, 12, menu -> Component.literal(">"));
        gui.text(70, 42, menu -> Component.translatable("gui.industrialnexus.froster." + Mode.values()[menu.extra(0)].name().toLowerCase()));
        gui.text(70, 54, menu -> {
            Mode mode = Mode.values()[menu.extra(0)];
            return mode == Mode.NONE ? Component.empty() : Component.translatable("gui.industrialnexus.froster.cost", mode.water);
        });
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("mode", this.mode.ordinal());
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        int index = input.getIntOr("mode", 0);
        this.mode = index >= 0 && index < Mode.values().length ? Mode.values()[index] : Mode.NONE;
    }

    public MachineTank water() {
        return this.water;
    }

    public MachineInventory output() {
        return this.output;
    }
}
