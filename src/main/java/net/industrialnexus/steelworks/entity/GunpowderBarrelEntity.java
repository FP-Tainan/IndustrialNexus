package net.industrialnexus.steelworks.entity;

import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Barril de pólvora aceso ({@code GunpowderBarrelEntity} do IE): cai e pisca como a TNT acesa (o desenho é o da TNT do
 * jogo, com o bloco do barril), mas no fim do pavio de quatro segundos explode em {@link DirectionalMiningExplosion}.
 * <p>
 * O pavio da TNT do jogo nunca chega a zero aqui: o tique deixa a física e a fumaça com ela e conta o pavio do IE à
 * parte, que explode quando passa de zero, um tique depois do último, como lá.
 */
public class GunpowderBarrelEntity extends PrimedTnt {
    public static final int FUSE = 80;
    private int countdown = FUSE;
    private @Nullable EntityReference<LivingEntity> igniter;

    public GunpowderBarrelEntity(EntityType<? extends GunpowderBarrelEntity> type, Level level) {
        super(type, level);
        setBlockState(SWBlocks.GUNPOWDER_BARREL.get().defaultBlockState());
        setFuse(FUSE);
    }

    /** Aceso no lugar do bloco: no meio dele, meio bloco acima do chão, parado (a TNT do jogo dá um pulinho; o barril não). */
    public GunpowderBarrelEntity(Level level, BlockPos pos, @Nullable LivingEntity igniter, BlockState state) {
        this(SWEntities.EXPLOSIVE.get(), level);
        setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        this.igniter = igniter == null ? null : EntityReference.of(igniter);
        setBlockState(state);
    }

    public int getCountdown() {
        return this.countdown;
    }

    public void setCountdown(int ticks) {
        this.countdown = ticks;
        setFuse(ticks);
    }

    /** Quem acendeu, para a explosão contar a morte para ele (a TNT do jogo guarda o dono num campo só dela). */
    @Override
    public @Nullable LivingEntity getOwner() {
        return EntityReference.getLivingEntity(this.igniter, level());
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            super.tick();
            return;
        }
        setFuse(this.countdown + 2);
        super.tick();
        if (isRemoved()) return;
        if (--this.countdown < 0) {
            discard();
            DirectionalMiningExplosion.detonate((ServerLevel) level(), this);
            return;
        }
        setFuse(this.countdown);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        EntityReference.store(this.igniter, output, "igniter");
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.countdown = getFuse();
        this.igniter = EntityReference.read(input, "igniter");
    }
}
