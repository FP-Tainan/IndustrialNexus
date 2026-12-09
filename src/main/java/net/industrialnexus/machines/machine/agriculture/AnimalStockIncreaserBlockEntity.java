package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Alimentador de animais ({@code AnimalStockIncreaserTile}): junta um casal da mesma espécie por operação com a comida
 * favorita deles (gasta 2 itens). Para de cruzar quando a área passa de 35 animais. 400 FE a 20 FE/t.
 */
public class AnimalStockIncreaserBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int MAX_ANIMALS = 35;

    private final MachineInventory food;

    public AnimalStockIncreaserBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ANIMAL_STOCK_INCREASER.get(), pos, state, 400, 20, RangeType.FRONT, 5, 1, true);
        this.food = addInventory("food", 18, DyeColor.GREEN, 54, 25, 6, stack -> true, false);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        List<Animal> animals = this.level.getEntitiesOfClass(Animal.class, workingArea());
        if (animals.isEmpty() || animals.size() > MAX_ANIMALS) return 0;
        animals.removeIf(animal -> animal.isBaby() || animal.getAge() != 0 || animal.isInLove() || !animal.canFallInLove() || foodSlot(animal) < 0);
        for (Animal first : animals) {
            for (Animal second : animals) {
                if (first == second || first.getClass() != second.getClass()) continue;
                int firstSlot = foodSlot(first);
                this.food.getItem(firstSlot).shrink(1);
                int secondSlot = foodSlot(second);
                if (secondSlot < 0) {
                    // só tinha um item: devolve e espera mais comida
                    this.food.getItem(firstSlot).grow(1);
                    return 0;
                }
                this.food.getItem(secondSlot).shrink(1);
                first.setInLove(null);
                second.setInLove(null);
                this.food.container().setChanged();
                return 1;
            }
        }
        return 0;
    }

    private int foodSlot(Animal animal) {
        for (int slot = 0; slot < this.food.size(); slot++) {
            ItemStack stack = this.food.getItem(slot);
            if (!stack.isEmpty() && animal.isFood(stack)) return slot;
        }
        return -1;
    }

    public MachineInventory food() {
        return this.food;
    }
}
