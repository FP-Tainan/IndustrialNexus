package net.industrialnexus.steelworks.entity;

import org.jetbrains.annotations.Nullable;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * O tiro do sinalizador ({@code RevolvershotFlareEntity}): sobe soltando pó da cor do cartucho; aos 40 tiques para,
 * estoura e cai devagar, aceso, até os 400. Antes de estourar, põe fogo em quem acerta (8 segundos) e no bloco ao lado
 * do que acerta; depois só some.
 */
public class RevolverShotFlare extends RevolverShot {
    /** A cor de fábrica do cartucho, um vermelho alaranjado (13381126 no IE). */
    public static final int DEFAULT_COLOUR = 0xCC2E06;
    /**
     * {@code lightPos}: o bloco seis acima do chão debaixo do estouro. No IE ela fica calculada e ninguém a lê (a luz era
     * de uma versão antiga); aqui também.
     */
    private @Nullable BlockPos lightPos;

    public RevolverShotFlare(EntityType<? extends RevolverShotFlare> type, Level level) {
        super(type, level);
        this.setTickLimit(400);
    }

    public RevolverShotFlare(Level level, double x, double y, double z, double ax, double ay, double az, ItemStack bullet) {
        super(SWEntities.REVOLVER_SHOT_FLARE.get(), level, x, y, z, ax, ay, az, bullet);
        this.setTickLimit(400);
    }

    public RevolverShotFlare(Level level, LivingEntity shooter, double ax, double ay, double az, ItemStack bullet) {
        super(SWEntities.REVOLVER_SHOT_FLARE.get(), level, shooter, ax, ay, az, bullet);
        this.setTickLimit(400);
    }

    /** A cor do cartucho que disparou. */
    public int colour() {
        return DyedItemColor.getOrDefault(bullet(), DEFAULT_COLOUR) & 0xFFFFFF;
    }

    public @Nullable BlockPos lightPos() {
        return this.lightPos;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            int colour = colour();
            this.level().addParticle(new DustParticleOptions(colour, 1.0F), this.getX(), this.getY(), this.getZ(), 0.0, 0.0, 0.0);
            if (this.tickCount > 40) {
                for (int i = 0; i < 20; i++) {
                    Vec3 v = new Vec3(this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5, this.random.nextDouble() - 0.5);
                    this.level().addParticle(new DustParticleOptions(colour, 1.0F), this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z,
                            v.x / 10.0, v.y / 10.0, v.z / 10.0);
                }
            }
        }
        if (this.tickCount == 40) {
            this.setDeltaMovement(0.0, -0.1, 0.0);
            spawnParticles();
            this.lightPos = this.blockPosition();
            for (int i = 0; i < 128; i++) {
                if (!this.level().isEmptyBlock(this.lightPos)) {
                    this.lightPos = this.lightPos.above(6);
                    break;
                }
                this.lightPos = this.lightPos.below();
            }
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        if (this.tickCount <= 40) {
            if (!this.level().isClientSide()) {
                if (hit instanceof EntityHitResult entityHit) {
                    Entity target = entityHit.getEntity();
                    if (!target.fireImmune()) target.igniteForSeconds(8.0F);
                } else if (hit instanceof BlockHitResult blockHit) {
                    BlockPos pos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (this.level().isEmptyBlock(pos)) this.level().setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                }
            }
            spawnParticles();
        }
        this.discard();
    }

    /**
     * O estouro: 80 partículas. A conta do IE ({@code (r - 0.5) * i > 40 ? 2 : 1}) dá só 1 ou 2 em cada eixo, então elas
     * saem de dois cantos de um cubo e não de uma esfera; ficou assim.
     */
    private void spawnParticles() {
        int colour = colour();
        for (int i = 0; i < 80; i++) {
            Vec3 v = new Vec3((this.random.nextDouble() - 0.5) * i > 40.0 ? 2.0 : 1.0, (this.random.nextDouble() - 0.5) * i > 40.0 ? 2.0 : 1.0,
                    (this.random.nextDouble() - 0.5) * i > 40.0 ? 2.0 : 1.0);
            this.level().addParticle(new DustParticleOptions(colour, 1.0F), this.getX() + v.x, this.getY() + v.y, this.getZ() + v.z,
                    v.x / 10.0, v.y / 10.0, v.z / 10.0);
        }
    }
}
