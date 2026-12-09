package net.industrialnexus.machines.machine.world;

import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Provedor de campo de energia ({@code EnergyFieldProviderTile}): só guarda energia. Máquinas com o addon de campo de
 * energia ligado a ele, dentro da área (cubo de 7 blocos, até 55 com alcance), puxam energia sem fio: até 500 FE/t por
 * addon.
 */
public class EnergyFieldProviderBlockEntity extends WorkingAreaMachineBlockEntity {
    public EnergyFieldProviderBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ENERGY_FIELD_PROVIDER.get(), pos, state, 1, 1, RangeType.UP, 11, 3, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type != AddonItem.Type.ENERGY_FIELD && type != AddonItem.Type.SPEED && super.acceptsAddon(type);
    }

    /** Cubo centrado no provedor com lado 4r+7. */
    @Override
    public AABB workingArea() {
        int grow = 2 * radius() + 3;
        return new AABB(this.worldPosition).inflate(grow);
    }

    @Override
    protected float work() {
        return 0;
    }

    /** Tira até {@code amount} CW·tick do buffer para um addon; devolve quanto saiu. */
    public long provide(long amount) {
        return this.energy.extract(amount);
    }
}
