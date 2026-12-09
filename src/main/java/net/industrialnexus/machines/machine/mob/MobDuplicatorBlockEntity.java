package net.industrialnexus.machines.machine.mob;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.MobImprisonmentToolItem;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Duplicador de mobs ({@code MobDuplicatorTile}): cria de 1 a 4 cópias novas do mob da ferramenta de captura em volta
 * da máquina, gastando essência (vida do mob × 12 CL cada). Para quando já há mais de 32 iguais num raio de 16 blocos.
 * As cópias não somem com o tempo. 5.000 FE a 80 FE/t.
 */
public class MobDuplicatorBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int ESSENCE_PER_HEALTH = 12;
    public static final int MAX_NEARBY = 32;

    private final MachineTank essence;
    private final MachineInventory tool;

    public MobDuplicatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.MOB_DUPLICATOR.get(), pos, state, 5_000, 80, RangeType.UP, 5, 2, true);
        this.essence = addTank("essence", 8_000, DyeColor.LIME, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), true, false);
        this.tool = addInventory("tool", 1, DyeColor.ORANGE, 93, 25, 1, MobImprisonmentToolItem::containsEntity, true);
    }

    /** Área centrada na própria máquina: 2 blocos para baixo e para cima. */
    @Override
    public AABB workingArea() {
        int radius = radius();
        return new AABB(this.worldPosition).inflate(radius, areaHeight(), radius);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        ItemStack stack = this.tool.getItem(0);
        if (!MobImprisonmentToolItem.containsEntity(stack) || this.essence.amountMb() <= 0) return 0;
        if (!(MobImprisonmentToolItem.createEntity(stack, serverLevel, false) instanceof Mob sample)) return 0;
        if (serverLevel.getEntitiesOfClass(sample.getClass(), new AABB(this.worldPosition).inflate(16), Entity::isAlive).size() > MAX_NEARBY) return 0;
        int cost = (int) (sample.getHealth() * ESSENCE_PER_HEALTH);
        if (cost <= 0) return 0;
        long affordable = this.essence.amountMb() / cost;
        if (affordable <= 0) return 0;

        RandomSource random = serverLevel.getRandom();
        List<BlockPos> positions = areaPositions();
        for (int count = 1 + random.nextInt((int) Math.min(affordable, 4)); count > 0; count--) {
            if (!this.essence.has(IMFluids.fluid(IMFluids.Kind.ESSENCE), cost * MachineTank.MB)) break;
            if (!(MobImprisonmentToolItem.createEntity(stack, serverLevel, false) instanceof Mob mob)) break;
            boolean placed = false;
            for (int tries = 0; tries < 20 && !placed; tries++) {
                BlockPos pos = positions.get(random.nextInt(positions.size()));
                mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                placed = serverLevel.noCollision(mob) && mob.checkSpawnObstruction(serverLevel);
            }
            if (!placed) continue;
            mob.finalizeSpawn(serverLevel, serverLevel.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.SPAWNER, null);
            serverLevel.addFreshEntity(mob);
            mob.spawnAnim();
            mob.setPersistenceRequired();
            this.essence.drain(cost * MachineTank.MB);
        }
        return 1;
    }

    public MachineTank essence() {
        return this.essence;
    }

    public MachineInventory tool() {
        return this.tool;
    }
}
