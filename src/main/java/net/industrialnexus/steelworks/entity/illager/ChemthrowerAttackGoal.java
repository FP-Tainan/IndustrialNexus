package net.industrialnexus.steelworks.entity.illager;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalFluidTags;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.steelworks.entity.ChemthrowerShot;
import net.industrialnexus.steelworks.item.ChemthrowerItem;
import net.industrialnexus.steelworks.item.chemthrower.ChemthrowerEffects;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * O lança-químicos do Baluarte ({@code ChemthrowerAttackGoal} do IE): entre 6 e 9 segundos de escudo, baixa-o e solta
 * 40 jatos de etanol em chamas, um por tique, oito gotas cada, com o som do jato a cada quatro.
 */
public class ChemthrowerAttackGoal<T extends Bulwark> extends ShieldCombatGoal<T> {
    private int counter = -1;
    /** O IE usa 1.000 mB de etanol; aqui, o etanol do Industrial Core, o único do Nexus. */
    private final FluidVariant fluid = FluidVariant.of(IC2Fluids.ETHANOL.fluid());

    public ChemthrowerAttackGoal(T mob, float attackRadius) {
        super(mob, attackRadius, new IntRange(120, 180), new IntRange(0, 1));
    }

    @Override
    protected boolean isHoldingWeapon() {
        return this.mob.isHolding(stack -> stack.getItem() instanceof ChemthrowerItem);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.combatState == State.ATTACK && !this.mob.isAiming()) this.mob.setAiming(true);
        if (this.combatState != State.ATTACK && this.mob.isAiming()) this.mob.setAiming(false);
    }

    @Override
    boolean performAttack() {
        this.counter++;
        Vec3 look = this.mob.getLookAngle();
        int split = 8;
        boolean gas = ChemthrowerEffects.is(this.fluid.getFluid(), ConventionalFluidTags.GASEOUS);
        float scatter = gas ? 0.25F : 0.15F;
        float range = gas ? 0.5F : 1.0F;
        RandomSource random = this.mob.getRandom();
        for (int i = 0; i < split; i++) {
            Vec3 dir = look.add(random.nextGaussian() * scatter, random.nextGaussian() * scatter, random.nextGaussian() * scatter);
            ChemthrowerShot shot = new ChemthrowerShot(this.mob.level(), this.mob, dir.x * 0.25, dir.y * 0.25, dir.z * 0.25, this.fluid);
            shot.setDeltaMovement(this.mob.getDeltaMovement().add(dir.scale(range)));
            shot.igniteForSeconds(10.0F);
            if (!this.mob.level().isClientSide()) this.mob.level().addFreshEntity(shot);
        }
        if (this.counter % 4 == 0) {
            this.mob.level().playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), ChemthrowerItem.SPRAY_FIRE, SoundSource.PLAYERS, 0.5F, 1.5F);
        }
        if (this.counter >= 40) {
            this.counter = 0;
            return true;
        }
        return false;
    }
}
