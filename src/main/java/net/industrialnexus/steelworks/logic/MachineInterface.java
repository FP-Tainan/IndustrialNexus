package net.industrialnexus.steelworks.logic;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * O que a interface de máquina pergunta a uma máquina de várias peças ({@code MachineInterfaceHandler} do IE). Cada
 * máquina oferece uma lista de verificações ("Máquina Ativa", "Entrada de Itens", "Energia Armazenada"…), e cada uma
 * tem as suas condições: sim ou não para ligada, e para os depósitos a saída de comparador ou "vazio", "25%", "50%",
 * "75%", "100% cheio". A condição dá a força do sinal, de 0 a 15.
 */
public final class MachineInterface {
    public static final String ACTIVE = "basic/active";
    public static final String ITEM_INPUT = "basic/item_input";
    public static final String ITEM_OUTPUT = "basic/item_output";
    public static final String FLUID_INPUT = "basic/fluid_input";
    public static final String FLUID_OUTPUT = "basic/fluid_output";
    public static final String ENERGY = "basic/energy_storage";

    private MachineInterface() {
    }

    /** Uma máquina que fala com a interface, presa na casa de redstone dela ({@code IMachineInterfaceConnection}). */
    public interface Connection {
        List<Check> machineChecks();
    }

    /** As condições de uma verificação: ligada ou não, ou o quanto está cheio. */
    public enum Kind {
        ACTIVE(Option.YES, Option.NO),
        COMPARATIVE(Option.COMPARATOR, Option.EMPTY, Option.QUARTER, Option.HALF, Option.THREE_QUARTER, Option.FULL);

        private final List<Option> options;

        Kind(Option... options) {
            this.options = List.of(options);
        }

        public List<Option> options() {
            return this.options;
        }
    }

    /** {@code CheckOption}: o nome e a força que ela dá para o valor medido (1 ou 0 para ligada; de 0 a 1 para cheio). */
    public enum Option {
        YES, NO, COMPARATOR, EMPTY, QUARTER, HALF, THREE_QUARTER, FULL;

        public int signal(double value) {
            return switch (this) {
                case YES -> value > 0 ? 15 : 0;
                case NO -> value > 0 ? 0 : 15;
                case COMPARATOR -> Mth.ceil(Math.max(value, 0.0) * 15.0);
                case EMPTY -> value <= 0.0 ? 15 : 0;
                case QUARTER -> value > 0.25 ? 15 : 0;
                case HALF -> value > 0.5 ? 15 : 0;
                case THREE_QUARTER -> value > 0.75 ? 15 : 0;
                case FULL -> value >= 1.0 ? 15 : 0;
            };
        }

        public Component displayName() {
            return Component.translatable("gui.industrialnexus.steelworks.machine_interface.option." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    /** {@code MachineCheckImplementation}: a chave do IE ("basic/active", "sawmill/blade"…), o tipo e o valor medido. */
    public record Check(String key, Kind kind, DoubleSupplier value) {
        public static Check active(BooleanSupplier active) {
            return new Check(ACTIVE, Kind.ACTIVE, () -> active.getAsBoolean() ? 1.0 : 0.0);
        }

        public static Check fill(String key, DoubleSupplier fill) {
            return new Check(key, Kind.COMPARATIVE, fill);
        }

        public List<Option> options() {
            return this.kind.options();
        }

        public int signal(int option) {
            return option >= 0 && option < options().size() ? options().get(option).signal(this.value.getAsDouble()) : 0;
        }

        public Component displayName() {
            return Component.translatable("gui.industrialnexus.steelworks.machine_interface.check." + this.key.replace('/', '.'));
        }
    }

    // ── as medidas de sempre ──────────────────────────────────────────────────────────

    /**
     * {@code getInventoryFill}: a média, casa a casa, de quanto cada uma está cheia (a pilha contra o menor entre o
     * limite da casa e o da pilha), das casas {@code from} até antes de {@code to}.
     */
    public static double itemFill(Container container, int from, int to) {
        if (to <= from) return 0.0;
        double fill = 0.0;
        for (int slot = from; slot < to; slot++) {
            ItemStack stack = container.getItem(slot);
            if (!stack.isEmpty()) fill += (double) stack.getCount() / Math.min(container.getMaxStackSize(), stack.getMaxStackSize());
        }
        return fill / (to - from);
    }

    /** O mesmo para um armazém de itens qualquer (o baú que recebe a saída da montadora, por exemplo). */
    public static double itemFill(@Nullable Storage<ItemVariant> storage) {
        if (storage == null) return 0.0;
        double fill = 0.0;
        int slots = 0;
        for (StorageView<ItemVariant> view : storage) {
            slots++;
            if (view.getCapacity() > 0) fill += (double) view.getAmount() / view.getCapacity();
        }
        return slots == 0 ? 0.0 : fill / slots;
    }

    /** {@code getTankFill}: a média de quanto cada tanque está cheio. */
    @SafeVarargs
    public static double tankFill(SingleVariantStorage<FluidVariant>... tanks) {
        if (tanks.length == 0) return 0.0;
        double fill = 0.0;
        for (SingleVariantStorage<FluidVariant> tank : tanks) {
            if (!tank.isResourceBlank() && tank.getCapacity() > 0) fill += (double) tank.getAmount() / tank.getCapacity();
        }
        return fill / tanks.length;
    }

    /** {@code getEnergyFill}. */
    public static double energyFill(long stored, long capacity) {
        return capacity <= 0 ? 0.0 : (double) stored / capacity;
    }
}
