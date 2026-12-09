package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Câmara de crescimento ({@code AnimalGrowthIncreaserTile}): dá a comida favorita a cada filhote da área, que cresce
 * 30 segundos por item. 400 FE a 20 FE/t.
 */
public class AnimalGrowthIncreaserBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int GROWTH_SECONDS = 30;

    private final MachineInventory food;

    public AnimalGrowthIncreaserBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ANIMAL_GROWTH_INCREASER.get(), pos, state, 400, 20, RangeType.FRONT, 5, 1, true);
        this.food = addInventory("food", 18, DyeColor.GREEN, 54, 25, 6, stack -> true, false);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        boolean fed = false;
        for (Animal animal : this.level.getEntitiesOfClass(Animal.class, workingArea(), Animal::isBaby)) {
            for (int slot = 0; slot < this.food.size(); slot++) {
                ItemStack stack = this.food.getItem(slot);
                if (stack.isEmpty() || !animal.isFood(stack)) continue;
                animal.ageUp(GROWTH_SECONDS, true);
                stack.shrink(1);
                fed = true;
                break;
            }
        }
        if (fed) this.food.container().setChanged();
        return fed ? 1 : 0;
    }

    public MachineInventory food() {
        return this.food;
    }
}
