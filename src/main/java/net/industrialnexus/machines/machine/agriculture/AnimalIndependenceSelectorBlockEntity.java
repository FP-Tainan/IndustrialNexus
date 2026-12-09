package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Separador de filhotes ({@code AnimalIndependenceSelectorTile}): leva um filhote por operação da área atrás da
 * máquina para o bloco à frente dela; com o filtro de adultos leva os adultos. 400 FE a 20 FE/t.
 */
public class AnimalIndependenceSelectorBlockEntity extends WorkingAreaMachineBlockEntity {
    public AnimalIndependenceSelectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ANIMAL_INDEPENDENCE_SELECTOR.get(), pos, state, 400, 20, RangeType.FRONT, 5, 1, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.ADULT_FILTER || super.acceptsAddon(type);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        boolean adults = addonTier(AddonItem.Type.ADULT_FILTER) > 0;
        for (AgeableMob mob : this.level.getEntitiesOfClass(AgeableMob.class, workingArea())) {
            if (mob.isBaby() == adults) continue;
            BlockPos target = this.worldPosition.relative(facing());
            mob.teleportTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
            return 1;
        }
        return 0;
    }
}
