package net.industrialnexus.steelworks.entity;

import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.steelworks.block.entity.TeslaCoilBlockEntity;
import net.industrialnexus.steelworks.item.FluorescentTubeItem;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * A lâmpada fluorescente posta ({@code FluorescentTubeEntity}): de pé num suporte de ferro, cai e quica no chão. Perto
 * de uma bobina de Tesla ligada, cada pulso dela tira 1 Flux e a acende por 35 tiques (os pulsos vêm de 32 em 32, então
 * ela fica acesa). O martelo a gira (agachado, de dez em dez graus); agachado e de mão vazia, ela volta para a mão. Um
 * golpe a derruba como item.
 */
public class FluorescentTubeEntity extends Entity implements TeslaEntity {
    /** O comprimento da lâmpada ({@code TUBE_LENGTH}). */
    public static final float TUBE_LENGTH = 1.5F;
    private static final EntityDataAccessor<Boolean> ACTIVE = SynchedEntityData.defineId(FluorescentTubeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> RED = SynchedEntityData.defineId(FluorescentTubeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GREEN = SynchedEntityData.defineId(FluorescentTubeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BLUE = SynchedEntityData.defineId(FluorescentTubeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ANGLE_HORIZONTAL =
            SynchedEntityData.defineId(FluorescentTubeEntity.class, EntityDataSerializers.FLOAT);

    private int timer;
    private FluorescentTubeItem.Colour colour = FluorescentTubeItem.Colour.WHITE;
    private float angleHorizontal;

    public FluorescentTubeEntity(EntityType<? extends FluorescentTubeEntity> type, Level level) {
        super(type, level);
    }

    public FluorescentTubeEntity(Level level, ItemStack tube, float angleVertical) {
        this(SWEntities.FLUORESCENT_TUBE.get(), level);
        setYRot(angleVertical);
        setColour(FluorescentTubeItem.colour(tube));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RED, 1.0F);
        builder.define(GREEN, 1.0F);
        builder.define(BLUE, 1.0F);
        builder.define(ACTIVE, false);
        builder.define(ANGLE_HORIZONTAL, 0.0F);
    }

    /** Acesa: o último pulso da bobina foi há menos de 35 tiques. */
    public boolean active() {
        return this.entityData.get(ACTIVE);
    }

    public FluorescentTubeItem.Colour colour() {
        return new FluorescentTubeItem.Colour(this.entityData.get(RED), this.entityData.get(GREEN), this.entityData.get(BLUE));
    }

    private void setColour(FluorescentTubeItem.Colour colour) {
        this.colour = colour;
        this.entityData.set(RED, colour.r());
        this.entityData.set(GREEN, colour.g());
        this.entityData.set(BLUE, colour.b());
    }

    /** O giro em torno do próprio eixo, em graus, que o martelo muda. */
    public float angleHorizontal() {
        return this.entityData.get(ANGLE_HORIZONTAL);
    }

    /** Cai 0,4 por tique, perde 2% no ar e, no chão, quica com metade da velocidade e 70% de atrito. */
    @Override
    public void tick() {
        super.tick();
        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        Vec3 motion = getDeltaMovement().add(0.0, -0.4, 0.0);
        move(MoverType.SELF, motion);
        motion = motion.scale(0.98);
        if (onGround()) motion = new Vec3(motion.x * 0.7, motion.y * -0.5, motion.z * 0.7);
        if (this.timer > 0 && !level().isClientSide()) {
            this.timer--;
            if (this.timer <= 0) this.entityData.set(ACTIVE, false);
        }
        setDeltaMovement(motion);
    }

    @Override
    public void onTeslaHit(TeslaCoilBlockEntity coil, boolean lowPower) {
        if (coil.drawForTube()) {
            this.timer = FluorescentTubeItem.LIT_TIME;
            this.entityData.set(ACTIVE, true);
        }
    }

    private ItemStack asItem() {
        ItemStack tube = new ItemStack(SWItems.FLUORESCENT_TUBE.get());
        FluorescentTubeItem.setColour(tube, this.colour);
        return tube;
    }

    /** Qualquer golpe derruba a lâmpada como item, onde ela estava. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        if (isAlive()) {
            level.addFreshEntity(new ItemEntity(level, getX(), getY(), getZ(), asItem()));
            discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return isAlive();
    }

    /** {@code interactAt}: o martelo gira; agachado com a mão vazia, ela volta (agachado com outra coisa, nada). */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(CEItems.HAMMER.get())) {
            this.angleHorizontal = (angleHorizontal() + (player.isShiftKeyDown() ? 10 : 1)) % 360.0F;
            this.entityData.set(ANGLE_HORIZONTAL, this.angleHorizontal);
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            if (isAlive() && level() instanceof ServerLevel level && held.isEmpty()) {
                level.addFreshEntity(new ItemEntity(level, player.getX(), player.getY(), player.getZ(), asItem(), 0.0, 0.0, 0.0));
                discard();
            }
            return InteractionResult.SUCCESS;
        }
        return super.interact(player, hand, location);
    }

    /** A cor e o giro; o IE zerava o giro ao gravar (lia o giro da gravação nova, vazia), e aqui ele fica. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        input.read("colour", FluorescentTubeItem.Colour.CODEC).ifPresent(this::setColour);
        this.angleHorizontal = input.getFloatOr("angle_horizontal", 0.0F);
        this.entityData.set(ANGLE_HORIZONTAL, this.angleHorizontal);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("colour", FluorescentTubeItem.Colour.CODEC, this.colour);
        output.putFloat("angle_horizontal", angleHorizontal());
    }
}
