package net.industrialnexus.machines.machine.processing;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * Conversor de fluidos ({@code FluidDictionaryConverterTile}): troca um fluido por outro equivalente de outro mod
 * (essência ↔ fluidos de experiência), 100 CL por tick, na proporção da entrada. Só aparecem as conversões cujos dois
 * fluidos existem no jogo. Não usa energia.
 */
public class FluidDictionaryConverterBlockEntity extends MachineBlockEntity {
    public record Entry(Identifier origin, Identifier result, double ratio) {}

    public static final int BUTTON_PREVIOUS_INPUT = 0;
    public static final int BUTTON_NEXT_INPUT = 1;
    public static final int BUTTON_PREVIOUS_OUTPUT = 2;
    public static final int BUTTON_NEXT_OUTPUT = 3;
    public static final int PER_TICK = 100;

    private static final List<Entry> ENTRIES = new ArrayList<>();

    static {
        String[] experienceFluids = {"openblocks:xpjuice", "enderio:xpjuice", "create_enchantment_industry:experience",
                "cofh_core:experience", "kibe:liquid_xp", "mob_grinding_utils:fluid_xp", "industrialforegoing:essence"};
        List<Identifier> fluids = new ArrayList<>();
        fluids.add(IndustrialMachines.id("essence"));
        for (String id : experienceFluids) fluids.add(Identifier.parse(id));
        for (int i = 0; i < fluids.size(); i++) {
            for (int j = i + 1; j < fluids.size(); j++) addBothWays(fluids.get(i), fluids.get(j), 1.0);
        }
    }

    /** Conversão nos dois sentidos (a volta com a proporção inversa). */
    public static void addBothWays(Identifier first, Identifier second, double ratio) {
        ENTRIES.add(new Entry(first, second, ratio));
        ENTRIES.add(new Entry(second, first, 1.0 / ratio));
    }

    private final MachineTank input;
    private final MachineTank output;
    private int inputPointer;
    private int outputPointer;

    public FluidDictionaryConverterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.FLUIDDICTIONARY_CONVERTER.get(), pos, state, 0);
        this.input = addTank("input", 8_000, DyeColor.BLUE, 60, 25, variant -> true, true, false);
        this.output = addTank("output", 8_000, DyeColor.ORANGE, 115, 25, variant -> true, false, true);
    }

    private static boolean exists(Identifier fluid) {
        return BuiltInRegistries.FLUID.containsKey(fluid);
    }

    /** Fluidos de entrada com pelo menos uma conversão disponível. */
    public static List<Identifier> inputs() {
        List<Identifier> inputs = new ArrayList<>();
        for (Entry entry : ENTRIES) {
            if (exists(entry.origin()) && exists(entry.result()) && !inputs.contains(entry.origin())) inputs.add(entry.origin());
        }
        return inputs;
    }

    public static List<Entry> outputs(Identifier origin) {
        List<Entry> outputs = new ArrayList<>();
        for (Entry entry : ENTRIES) {
            if (entry.origin().equals(origin) && exists(entry.result())) outputs.add(entry);
        }
        return outputs;
    }

    private List<Entry> currentOutputs() {
        List<Identifier> inputs = inputs();
        return this.inputPointer <= 0 || this.inputPointer > inputs.size() ? List.of() : outputs(inputs.get(this.inputPointer - 1));
    }

    @Override
    public void serverTick() {
        List<Identifier> inputs = inputs();
        if (this.inputPointer > inputs.size() || this.inputPointer < 0) this.inputPointer = 0;
        if (this.inputPointer == 0) this.outputPointer = 0;
        List<Entry> outputs = currentOutputs();
        if (this.outputPointer > outputs.size()) this.outputPointer = 0;
        if (this.inputPointer == 0 || this.outputPointer == 0) return;

        Entry entry = outputs.get(this.outputPointer - 1);
        Fluid from = BuiltInRegistries.FLUID.getValue(entry.origin());
        Fluid to = BuiltInRegistries.FLUID.getValue(entry.result());
        long produced = (long) Math.floor(PER_TICK * entry.ratio()) * MachineTank.MB;
        if (!this.input.has(from, PER_TICK * MachineTank.MB)) return;
        if (!(this.output.isResourceBlank() || this.output.variant.isOf(to)) || this.output.room() < produced) return;
        this.input.drain(PER_TICK * MachineTank.MB);
        this.output.fill(to, produced);
    }

    @Override
    public boolean handleButton(int id, Player player) {
        switch (id) {
            case BUTTON_PREVIOUS_INPUT, BUTTON_NEXT_INPUT -> {
                int size = inputs().size() + 1;
                this.inputPointer = Math.floorMod(this.inputPointer + (id == BUTTON_NEXT_INPUT ? 1 : -1), size);
                this.outputPointer = 0;
            }
            case BUTTON_PREVIOUS_OUTPUT, BUTTON_NEXT_OUTPUT -> {
                if (this.inputPointer == 0) return true;
                int size = currentOutputs().size() + 1;
                this.outputPointer = Math.floorMod(this.outputPointer + (id == BUTTON_NEXT_OUTPUT ? 1 : -1), size);
            }
            default -> {
                return false;
            }
        }
        setChanged();
        return true;
    }

    @Override
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> {
                List<Identifier> inputs = inputs();
                yield this.inputPointer <= 0 || this.inputPointer > inputs.size() ? 0 : BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(inputs.get(this.inputPointer - 1))) + 1;
            }
            case 1 -> {
                List<Entry> outputs = currentOutputs();
                yield this.outputPointer <= 0 || this.outputPointer > outputs.size() ? 0 : BuiltInRegistries.FLUID.getId(BuiltInRegistries.FLUID.getValue(outputs.get(this.outputPointer - 1).result())) + 1;
            }
            default -> 0;
        };
    }

    private static Component fluidName(int id) {
        if (id <= 0) return Component.translatable("gui.industrialnexus.fluid_dictionary.none");
        return FluidVariantAttributes.getName(FluidVariant.of(BuiltInRegistries.FLUID.byId(id - 1)));
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.button(BUTTON_PREVIOUS_INPUT, 40, 26, 16, 12, menu -> Component.literal("<"));
        gui.button(BUTTON_NEXT_INPUT, 40, 67, 16, 12, menu -> Component.literal(">"));
        gui.button(BUTTON_PREVIOUS_OUTPUT, 138, 26, 16, 12, menu -> Component.literal("<"));
        gui.button(BUTTON_NEXT_OUTPUT, 138, 67, 16, 12, menu -> Component.literal(">"));
        gui.text(8, 82, menu -> Component.empty().append(fluidName(menu.extra(0))).append(" → ").append(fluidName(menu.extra(1))));
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("input_pointer", this.inputPointer);
        output.putInt("output_pointer", this.outputPointer);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.inputPointer = input.getIntOr("input_pointer", 0);
        this.outputPointer = input.getIntOr("output_pointer", 0);
    }

    public MachineTank input() {
        return this.input;
    }

    public MachineTank output() {
        return this.output;
    }
}
