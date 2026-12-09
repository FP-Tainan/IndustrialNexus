package net.industrialnexus.machines.machine.mob;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.util.IMFakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Triturador de mobs ({@code MobRelocatorTile}): o jogador falso da máquina bate 300 em todos os mobs da área atrás
 * dela, como se fosse um jogador (sai loot e experiência). Os drops vão para a saída e a experiência vira essência
 * (20 CL por ponto). Com o filtro de adultos, poupa os filhotes. 1.000 FE a 40 FE/t.
 */
public class MobRelocatorBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final float DAMAGE = 300.0F;
    public static final int ESSENCE_PER_XP = 20;

    private final MachineTank essence;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public MobRelocatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.MOB_RELOCATOR.get(), pos, state, 1_000, 40, RangeType.FRONT, 5, 2, true);
        this.essence = addTank("essence", 8_000, DyeColor.LIME, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.ORANGE, 93, 25, 4, stack -> false, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.ADULT_FILTER || type == AddonItem.Type.FORTUNE || super.acceptsAddon(type);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.essence);
        if (this.level == null) return;
        for (ExperienceOrb orb : this.level.getEntitiesOfClass(ExperienceOrb.class, workingArea().expandTowards(2, 2, 2), Entity::isAlive)) {
            long filled = this.essence.fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), (long) orb.getValue() * ESSENCE_PER_XP * MachineTank.MB);
            if (filled > 0) orb.discard();
        }
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        boolean adultsOnly = addonTier(AddonItem.Type.ADULT_FILTER) > 0;
        List<Mob> mobs = serverLevel.getEntitiesOfClass(Mob.class, workingArea(),
                mob -> mob.isAlive() && !(adultsOnly && mob instanceof AgeableMob ageable && ageable.isBaby()));
        if (mobs.isEmpty()) return 0;
        FakePlayer player = IMFakePlayer.get(serverLevel, this.worldPosition);
        // o addon de fortuna vira pilhagem na espada do jogador falso
        int fortune = addonTier(AddonItem.Type.FORTUNE);
        ItemStack weapon = ItemStack.EMPTY;
        if (fortune > 0) {
            weapon = new ItemStack(Items.IRON_SWORD);
            weapon.enchant(serverLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), fortune);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        DamageSource source = serverLevel.damageSources().playerAttack(player);
        for (Mob mob : mobs) mob.hurtServer(serverLevel, source, DAMAGE);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        for (ItemEntity item : serverLevel.getEntitiesOfClass(ItemEntity.class, workingArea(), Entity::isAlive)) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty() || !this.output.fits(stack)) continue;
            this.output.insert(stack.copy(), false);
            item.discard();
        }
        return 1;
    }

    public MachineTank essence() {
        return this.essence;
    }

    public MachineInventory output() {
        return this.output;
    }
}
