package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Fábrica de abate ({@code MobSlaughterFactoryTile}): tira 300 de vida de um mob sorteado da área por operação, sem
 * drops nem experiência. Cada ponto de vida tirado dá 5 CL de carne líquida e 1 CL de slime rosa (8 se for animal).
 * Com o filtro de adultos, poupa os filhotes. 1.000 FE a 40 FE/t.
 */
public class MobSlaughterFactoryBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final float DAMAGE = 300.0F;
    public static final float MEAT_PER_HEALTH = 5.0F;

    private final MachineTank meat;
    private final MachineTank pinkSlime;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public MobSlaughterFactoryBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.MOB_SLAUGHTER_FACTORY.get(), pos, state, 1_000, 40, RangeType.FRONT, 5, 2, true);
        this.meat = addTank("meat", 8_000, DyeColor.BROWN, 46, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.MEAT)), false, true);
        this.pinkSlime = addTank("pink_slime", 8_000, DyeColor.PINK, 66, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.PINK_SLIME)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 88, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 88, 61, 1, stack -> false, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.ADULT_FILTER || super.acceptsAddon(type);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.meat);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        boolean adultsOnly = addonTier(AddonItem.Type.ADULT_FILTER) > 0;
        List<Mob> mobs = this.level.getEntitiesOfClass(Mob.class, workingArea(),
                mob -> mob.isAlive() && !(adultsOnly && mob instanceof AgeableMob ageable && ageable.isBaby()));
        if (mobs.isEmpty()) return 0;
        Mob target = mobs.get(this.level.getRandom().nextInt(mobs.size()));
        float before = target.getHealth();
        float after = Math.max(0.0F, before - DAMAGE);
        // vida zerada direto: o mob morre sem soltar itens nem experiência, como no original
        target.setHealth(after);
        float dealt = before - after;
        if (dealt <= 0) return 0;
        this.meat.fill(IMFluids.fluid(IMFluids.Kind.MEAT), (long) (dealt * MEAT_PER_HEALTH) * MachineTank.MB);
        this.pinkSlime.fill(IMFluids.fluid(IMFluids.Kind.PINK_SLIME), (long) ((int) dealt * (target instanceof Animal ? 8 : 1)) * MachineTank.MB);
        return 1;
    }

    public MachineTank meat() {
        return this.meat;
    }

    public MachineTank pinkSlime() {
        return this.pinkSlime;
    }
}
