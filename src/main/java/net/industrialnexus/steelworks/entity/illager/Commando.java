package net.industrialnexus.steelworks.entity.illager;

import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raid;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * O Comando ({@code Commando} do IE): o vingador de revólver e escudo. Rodeia o alvo de escudo erguido e o baixa para
 * esvaziar o tambor. A munição é sorteada ao nascer: quase sempre o cartucho Casull, às vezes o sopro de dragão e, rara,
 * a de fogos.
 */
public class Commando extends EngineerIllager {
    private static final EntityDataAccessor<Boolean> IS_AIMING = SynchedEntityData.defineId(Commando.class, EntityDataSerializers.BOOLEAN);
    private RevolverAttackGoal<Commando> revolverGoal;
    private ItemStack revolverAmmo = ItemStack.EMPTY;

    public Commando(EntityType<? extends AbstractIllager> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new Raider.HoldGroundAttackGoal(this, 10.0F));
        this.revolverGoal = new RevolverAttackGoal<>(this, 18.0F, 4);
        this.goalSelector.addGoal(3, this.revolverGoal);
        this.goalSelector.addGoal(8, new RandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 15.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 15.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, Raider.class).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, AbstractVillager.class, false));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, IronGolem.class, true));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.35F)
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(IS_AIMING, false);
    }

    public void setAiming(boolean aiming) {
        this.entityData.set(IS_AIMING, aiming);
    }

    public boolean isAiming() {
        return this.entityData.get(IS_AIMING);
    }

    public RevolverAttackGoal<Commando> revolverGoal() {
        return this.revolverGoal;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (!this.revolverAmmo.isEmpty()) output.store("revolverAmmo", ItemStack.CODEC, this.revolverAmmo);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("revolverAmmo", ItemStack.CODEC).ifPresent(ammo -> this.revolverAmmo = ammo);
    }

    public ItemStack getRevolverAmmo() {
        return this.revolverAmmo;
    }

    public void setRevolverAmmo(ItemStack ammo) {
        this.revolverAmmo = ammo;
    }

    /** Revólver, o escudo comum na outra mão e a munição: 2% de fogos, 10% de sopro de dragão, o resto Casull. */
    @Override
    public @Nullable SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
            @Nullable SpawnGroupData groupData) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(SWItems.REVOLVER.get()));
        this.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        float roll = level.getRandom().nextFloat();
        if (roll < 0.02F) this.revolverAmmo = new ItemStack(SWItems.BULLET_FIREWORK.get());
        else if (roll < 0.12F) this.revolverAmmo = new ItemStack(SWItems.BULLET_DRAGONS_BREATH.get());
        else this.revolverAmmo = new ItemStack(SWItems.BULLET_CASULL.get());
        return super.finalizeSpawn(level, difficulty, reason, groupData);
    }

    /** Com a chance de encantar do ataque, o tambor vai a 8 balas. */
    @Override
    public void applyRaidBuffs(ServerLevel level, int wave, boolean isCaptain) {
        Raid raid = this.getCurrentRaid();
        if (this.random.nextFloat() <= raid.getEnchantOdds()) this.revolverGoal.setMaxBullets(8);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    /** O IE usa o som de morte do vingador também para o de dano. */
    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    public SoundEvent getCelebrateSound() {
        return SoundEvents.VINDICATOR_CELEBRATE;
    }
}
