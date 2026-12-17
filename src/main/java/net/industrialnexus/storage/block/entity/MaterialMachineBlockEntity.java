package net.industrialnexus.storage.block.entity;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.registry.ASItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * As duas máquinas que fazem os materiais da rede. O Carregador de Quartzo tem uma entrada e energiza o quartzo
 * ressonante; a Prensa de Circuitos tem duas e junta uma base com um cristal para fazer processadores. As receitas
 * são poucas e ficam aqui mesmo. 400 FE por peça, a 20 FE por tique.
 */
public class MaterialMachineBlockEntity extends ElectricMachineBlockEntity {
    /** Uma receita: o item de cada entrada (a segunda pode não existir) e o que sai. */
    public record Recipe(Supplier<? extends Item> first, @Nullable Supplier<? extends Item> second,
                         @Nullable Supplier<? extends Item> third, Supplier<? extends Item> result) {
        public Recipe(Supplier<? extends Item> first, @Nullable Supplier<? extends Item> second, Supplier<? extends Item> result) {
            this(first, second, null, result);
        }

        boolean matches(ItemStack one, ItemStack two, ItemStack three) {
            return one.is(this.first.get()) && (this.second == null || two.is(this.second.get()))
                    && (this.third == null || three.is(this.third.get()));
        }

        @Nullable Supplier<? extends Item> at(int slot) {
            return slot == 0 ? this.first : slot == 1 ? this.second : this.third;
        }
    }

    public static final List<Recipe> CHARGER = List.of(
            new Recipe(ASItems.RESONANT_QUARTZ, null, ASItems.CHARGED_RESONANT_QUARTZ));
    public static final List<Recipe> PRESS = List.of(
            new Recipe(() -> Items.GOLD_INGOT, ASItems.SIGNAL_CRYSTAL, ASItems.DATA_PROCESSOR),
            new Recipe(() -> Items.DIAMOND, ASItems.DATA_PROCESSOR, ASItems.SIGNAL_CRYSTAL, ASItems.ADVANCED_PROCESSOR));

    private final List<Recipe> recipes;
    private final boolean press;
    private final MachineInventory input;
    private final MachineInventory output;

    public MaterialMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, List<Recipe> recipes) {
        super(type, pos, state, 400, 20);
        this.recipes = recipes;
        this.press = recipes.stream().anyMatch(recipe -> recipe.second() != null);
        if (this.press) {
            // a arrumação de uma prensa: em cima, no meio e embaixo, com a saída à direita
            this.input = addInventory("input", 3, DyeColor.BLUE, 44, 15, 1, this::accepts, false)
                    .setPositions(new int[][]{{38, 22}, {62, 38}, {38, 54}});
            this.output = addInventory("output", 1, DyeColor.ORANGE, 112, 39, 1, stack -> false, true);
        } else {
            this.input = addInventory("input", 1, DyeColor.BLUE, 70, 40, 1, this::accepts, false);
            this.output = addInventory("output", 1, DyeColor.ORANGE, 124, 40, 1, stack -> false, true);
        }
    }

    @Override
    protected void buildGui(net.industrialnexus.machines.machine.MachineGui gui) {
        super.buildGui(gui);
        if (!this.press) return;
        gui.background("industrialnexus:textures/gui/storage/inscriber.png", 176, 178).progressSprite(135, 39, 176, 0, 6, 18);
    }

    /** Cada entrada só aceita o que alguma receita usa naquela posição. */
    private boolean accepts(int slot, ItemStack stack) {
        for (Recipe recipe : this.recipes) {
            Supplier<? extends Item> wanted = recipe.at(slot);
            if (wanted != null && stack.is(wanted.get())) return true;
        }
        return false;
    }

    @Override
    protected float work() {
        ItemStack one = this.input.getItem(0);
        ItemStack two = this.input.size() > 1 ? this.input.getItem(1) : ItemStack.EMPTY;
        ItemStack three = this.input.size() > 2 ? this.input.getItem(2) : ItemStack.EMPTY;
        for (Recipe recipe : this.recipes) {
            if (!recipe.matches(one, two, three)) continue;
            ItemStack result = new ItemStack(recipe.result().get());
            if (!this.output.fits(result)) return 0;
            one.shrink(1);
            if (recipe.second() != null) two.shrink(1);
            if (recipe.third() != null) three.shrink(1);
            this.input.container().setChanged();
            this.output.insert(result, false);
            return 1;
        }
        return 0;
    }

    public MachineInventory inputSlots() {
        return this.input;
    }

    public MachineInventory outputSlots() {
        return this.output;
    }
}
