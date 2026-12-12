package net.industrialnexus.steelworks.entity;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.network.SkyhookSyncPayload;
import net.industrialnexus.steelworks.registry.SWEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * O gancho que corre no fio ({@code SkylineHookEntity} do IE), invisível, com o jogador pendurado. A física é a do IE: a
 * gravidade puxa pela catenária, as teclas de andar empurram no sentido do fio (subida forte não), a fricção é 0,99 e,
 * no fim do fio, ele passa para o fio da ponta que mais se alinha com o olhar. O servidor manda, e a cada cinco tiques
 * acerta o cliente de quem vai pendurado.
 */
public class SkylineHook extends Entity {
    public static final double GRAVITY = 10.0;
    private static final double MAX_SPEED = 2.5;
    private static final double LIMIT_SPEED = 0.25;
    public static final double MOVE_SPEED_HOR = 0.25;
    public static final double MOVE_SPEED_VERT = 0.1;
    /** A distância percorrida de gancho ({@code SKYHOOK_DISTANCE}), em centímetros. */
    public static final Identifier SKYHOOK_DISTANCE = Steelworks.id("skyhook_distance");
    private static final EntityDataAccessor<Float> SLOPE_MODIFIER = SynchedEntityData.defineId(SkylineHook.class, EntityDataSerializers.FLOAT);

    /** O som do gancho correndo ({@code startSkyhookSound}); o cliente põe. */
    public static Consumer<SkylineHook> clientSound = hook -> {};
    /** Os fios que o cliente conhece numa ponta; o cliente põe. */
    public static Function<ConnectionPoint, List<Connection>> clientConnections = point -> List.of();
    /** Roda depois, no cliente ({@code addFutureServerTask} com {@code forceFuture}); o cliente põe. */
    public static Consumer<Runnable> clientLater = Runnable::run;

    private @Nullable Connection connection;
    public @Nullable ConnectionPoint start;
    public double linePos;
    public double horizontalSpeed;
    private double angle;
    public double friction = 0.99;
    public @Nullable InteractionHand hand;
    private boolean limitSpeed;
    private float slopeModifier;
    private final Set<BlockPos> ignoreCollisions = new HashSet<>();

    public SkylineHook(EntityType<? extends SkylineHook> type, Level level) {
        super(type, level);
    }

    public SkylineHook(Level level, Connection connection, ConnectionPoint start, double linePos, @Nullable InteractionHand hand,
            double horSpeed, boolean limitSpeed, float slopeModifier) {
        this(SWEntities.SKYLINE_HOOK.get(), level);
        this.hand = hand;
        this.limitSpeed = limitSpeed;
        this.slopeModifier = slopeModifier;
        setSlopeModifier(slopeModifier);
        setConnectionAndPos(connection, start, linePos, horSpeed);
        Vec3 motion = this.getDeltaMovement();
        float horizontal = Mth.sqrt((float) (motion.x * motion.x + motion.z * motion.z));
        this.setYRot((float) (Math.atan2(motion.z, motion.x) * 180.0 / Math.PI) + 90.0F);
        this.setXRot((float) (Math.atan2(horizontal, motion.y) * 180.0 / Math.PI) - 90.0F);
    }

    /** Põe o gancho no fio {@code connection}, a {@code linePos} da ponta {@code start}, com esta velocidade. */
    public void setConnectionAndPos(Connection connection, ConnectionPoint start, double linePos, double speed) {
        this.linePos = linePos;
        this.horizontalSpeed = speed;
        this.connection = connection;
        this.start = start;
        Vec3 pos = connection.point(linePos, start).add(Vec3.atLowerCornerOf(start.pos()));
        this.snapTo(pos.x, pos.y, pos.z, this.getYRot(), this.getXRot());
        if (!connection.catenary().vertical()) {
            this.angle = Math.atan2(connection.catenary().delta().z, connection.catenary().delta().x);
        }
        // as casas dos próprios conectores não contam como obstáculo
        this.ignoreCollisions.clear();
        ConnectionPoint end = connection.other(start);
        WireConnectable startConnector = WireConnectable.find(this.level(), start.pos());
        WireConnectable endConnector = WireConnectable.find(this.level(), end.pos());
        if (startConnector != null && endConnector != null) {
            this.ignoreCollisions.addAll(startConnector.wireIgnored(start));
            this.ignoreCollisions.addAll(endConnector.wireIgnored(end));
        }
    }

    private float getSlopeModifier() {
        return this.entityData.get(SLOPE_MODIFIER);
    }

    private void setSlopeModifier(float slopeModifier) {
        this.entityData.set(SLOPE_MODIFIER, slopeModifier);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SLOPE_MODIFIER, 1.0F);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double size = this.getBoundingBox().getSize() * 4.0 * 64.0;
        return distance < size * size;
    }

    @Override
    public void tick() {
        if (this.tickCount == 1 && this.level().isClientSide()) clientSound.accept(this);
        Player player = this.getFirstPassenger() instanceof Player rider ? rider : null;
        if (this.connection != null && this.start != null && player != null
                && (this.hand == null || player.getItemInHand(this.hand).is(SWItems.SKYHOOK.get()))) {
            if (this.tickCount % 5 == 0 && player instanceof ServerPlayer serverPlayer) sendUpdatePacketTo(serverPlayer);
            Connection.CatenaryData catenary = this.connection.catenary();
            boolean moved = false;
            Vec2 input = movementInput(player);
            double inLineDirection;
            if (catenary.vertical()) {
                inLineDirection = -input.y * Math.sin(Math.toRadians(player.getXRot())) * Math.signum(catenary.delta().y) * getStartSignum();
            } else {
                double playerAngle = Math.toRadians(player.getYRot()) + Math.PI / 2.0;
                double angleToLine = playerAngle - this.angle;
                inLineDirection = (Math.cos(angleToLine) * input.y + Math.sin(angleToLine) * input.x) * getStartSignum();
            }
            if (inLineDirection != 0.0) {
                double slope = this.connection.slope(this.linePos, this.start);
                double slopeInDirection = Math.signum(inLineDirection) * slope;
                double speed = MOVE_SPEED_VERT;
                double slopeFactor = 1.0;
                if (!catenary.vertical()) {
                    // subida forte vai devagar, descida vai mais depressa
                    double lambda = Math.atan(slopeInDirection) / (Math.PI / 2.0);
                    speed = lambda * MOVE_SPEED_VERT + (1.0 - lambda) * MOVE_SPEED_HOR;
                    slopeFactor = 1.0 / (Math.sqrt(1.0 + slope * slope) * getSlopeModifier());
                }
                if (slopeInDirection > -0.1) {
                    this.horizontalSpeed = (3.0 * this.horizontalSpeed + inLineDirection * speed * slopeFactor) / 4.0;
                    moved = true;
                }
            }
            ConnectionPoint switchingAtPos = null;
            if (!moved) {
                // a gravidade ao longo da catenária, com a força centrípeta
                double deltaVHor;
                if (catenary.vertical()) {
                    deltaVHor = -GRAVITY * Math.signum(catenary.delta().y * getStartSignum());
                } else {
                    double realLinePos = this.connection.transformPosition(this.linePos, this.start);
                    double param = (realLinePos * getHorizontalLength() - catenary.offsetX()) / catenary.scale();
                    double pos = Math.exp(param);
                    double neg = 1.0 / pos;
                    double cosh = (pos + neg) / 2.0;
                    double sinh = (pos - neg) / 2.0;
                    double vSquared = this.horizontalSpeed * this.horizontalSpeed * cosh * cosh * 20.0 * 20.0;
                    deltaVHor = -sinh / (cosh * cosh) * (GRAVITY + vSquared / (catenary.scale() * cosh));
                    if (this.connection.endB().equals(this.start)) deltaVHor *= -1.0;
                }
                this.horizontalSpeed += deltaVHor / 400.0;
            }
            if (this.limitSpeed) {
                double totalSpeed = getSpeed();
                double max = this.limitSpeed ? LIMIT_SPEED : MAX_SPEED;
                if (totalSpeed > max) this.horizontalSpeed *= max / totalSpeed;
            }
            double horSpeedToUse = this.horizontalSpeed;
            if (this.horizontalSpeed > 0.0) {
                double distToEnd = getHorizontalLength() * (1.0 - this.linePos);
                if (this.horizontalSpeed > distToEnd) {
                    switchingAtPos = this.connection.other(this.start);
                    horSpeedToUse = distToEnd;
                }
            } else {
                double distToStart = -getHorizontalLength() * this.linePos;
                if (this.horizontalSpeed < distToStart) {
                    switchingAtPos = this.start;
                    horSpeedToUse = distToStart;
                }
            }
            this.horizontalSpeed *= this.friction;
            this.linePos += horSpeedToUse / getHorizontalLength();
            Vec3 pos = this.connection.point(this.linePos, this.start).add(Vec3.atLowerCornerOf(this.start.pos()));
            // mantido do IE: o y e o z da velocidade vão trocados (pesa na velocidade de quem solta)
            this.setDeltaMovement(pos.x - this.getX(), pos.z - this.getZ(), pos.y - this.getY());
            if (!isValidPosition(pos.x, pos.y, pos.z, player)) {
                this.discard();
                return;
            }
            this.setPos(pos.x, pos.y, pos.z);
            super.tick();
            Vec3 motion = this.getDeltaMovement();
            float horizontal = Mth.sqrt((float) (motion.x * motion.x + motion.z * motion.z));
            this.setYRot((float) (Math.atan2(motion.z, motion.x) * 180.0 / Math.PI) + 90.0F);
            this.setXRot((float) (Math.atan2(horizontal, motion.y) * 180.0 / Math.PI) - 90.0F);
            this.xRotO = this.getXRot() - Mth.wrapDegrees(this.getXRot() - this.xRotO);
            this.yRotO = this.getYRot() - Mth.wrapDegrees(this.getYRot() - this.yRotO);
            this.setXRot(this.xRotO + (this.getXRot() - this.xRotO) * 0.2F);
            this.setYRot(this.yRotO + (this.getYRot() - this.yRotO) * 0.2F);
            if (this.isInWater()) {
                for (int j = 0; j < 4; j++) {
                    this.level().addParticle(ParticleTypes.BUBBLE, this.getX() - motion.x * 0.25, this.getY() - motion.y * 0.25,
                            this.getZ() - motion.z * 0.25, motion.x, motion.y, motion.z);
                }
            }
            double dx = this.getX() - this.xo;
            double dy = this.getY() - this.yo;
            double dz = this.getZ() - this.zo;
            int travelled = Math.round(Mth.sqrt((float) (dx * dx + dy * dy + dz * dz)) * 100.0F);
            if (travelled > 0) player.awardStat(SKYHOOK_DISTANCE, travelled);
            if (switchingAtPos != null) switchConnection(switchingAtPos, player, horSpeedToUse);
        } else if (!this.level().isClientSide()) {
            this.discard();
        }
    }

    /**
     * As teclas de andar de quem vai pendurado ({@code xxa}, {@code zza}): o cliente tem as dele; o servidor as tira do
     * último pacote de teclas, como o vanilla monta o vetor (normalizado na diagonal).
     */
    private static Vec2 movementInput(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            Input input = serverPlayer.getLastClientInput();
            float strafe = (input.left() ? 1.0F : 0.0F) - (input.right() ? 1.0F : 0.0F);
            float forward = (input.forward() ? 1.0F : 0.0F) - (input.backward() ? 1.0F : 0.0F);
            return new Vec2(strafe, forward).normalized();
        }
        return new Vec2(player.xxa, player.zza);
    }

    private void sendUpdatePacketTo(ServerPlayer player) {
        if (this.connection == null || this.start == null) return;
        if (ServerPlayNetworking.canSend(player, SkyhookSyncPayload.TYPE)) {
            ServerPlayNetworking.send(player, new SkyhookSyncPayload(this.connection, this.getId(), this.start, this.linePos, this.horizontalSpeed));
        }
    }

    /** No fim do fio: passa para o fio da ponta que mais se alinha com o olhar, ou solta o jogador. */
    public void switchConnection(ConnectionPoint posForSwitch, Player player, double lastHorSpeed) {
        List<Connection> possible = this.level() instanceof ServerLevel server ? WireNetwork.get(server).at(posForSwitch)
                : clientConnections.apply(posForSwitch);
        Vec3 look = player.getLookAngle();
        Optional<Connection> line = possible.stream().filter(c -> !c.equals(this.connection)).max(Comparator.comparingDouble(c -> {
            double factor = posForSwitch.equals(c.endA()) ? 1.0 : -1.0;
            return c.catenary().delta().normalize().dot(look) * factor;
        }));
        if (line.isPresent() && this.connection != null) {
            Connection newConnection = line.get();
            double oldSpeedPerHor = getSpeedPerHor(this.connection, posForSwitch, 0.0);
            double newSpeedPerHor = getSpeedPerHor(newConnection, posForSwitch, 0.0);
            double horConversionFactor = oldSpeedPerHor / newSpeedPerHor;
            setConnectionAndPos(newConnection, posForSwitch, Math.abs(this.horizontalSpeed - lastHorSpeed) * horConversionFactor,
                    Math.abs(this.horizontalSpeed) * horConversionFactor);
            if (player instanceof ServerPlayer serverPlayer) sendUpdatePacketTo(serverPlayer);
        } else {
            this.discard();
        }
    }

    private double getSpeedPerHor(Connection connection, ConnectionPoint start, double pos) {
        if (connection.catenary().vertical()) return 1.0;
        double slope = connection.slope(pos, start);
        return Math.sqrt(slope * slope + 1.0) * getSlopeModifier();
    }

    /**
     * Cabe o jogador pendurado aqui? Não, se mais de um décimo dele (um quinto no fio vertical) bate em bloco, ou se os pés
     * pisam mais de metade em bloco. Mantido do IE: a caixa leva a posição do gancho duas vezes (a do argumento e a de
     * {@code getPassengerRidingPosition}), então o teste olha um lugar longe dali e quase nunca acha bloco.
     */
    public boolean isValidPosition(double x, double y, double z, LivingEntity player) {
        if (this.connection == null) return false;
        boolean vertical = this.connection.catenary().vertical();
        double tolerance = vertical ? 5.0 : 10.0;
        double radius = player.getBbWidth() / 2.0F;
        double height = player.getBbHeight();
        Vec3 offset = this.getPassengerRidingPosition(player);
        AABB playerBox = new AABB(x - radius, y, z - radius, x + radius, y + height, z + radius).move(offset);
        double playerHeight = playerBox.maxY - playerBox.minY;
        AABB feet = new AABB(playerBox.minX, playerBox.minY, playerBox.minZ, playerBox.maxX, playerBox.minY + 0.05 * playerHeight, playerBox.maxZ);
        List<VoxelShape> shapes = SkylineHelper.collisionBoxes(player, playerBox, this.level(), this.ignoreCollisions);
        double totalCollisionVolume = 0.0;
        double totalCollisionArea = 0.0;
        VoxelShape playerShape = Shapes.create(playerBox);
        double playerVolume = volume(playerShape);
        double playerArea = playerVolume / playerHeight;
        VoxelShape feetShape = Shapes.create(feet);
        for (VoxelShape shape : shapes) {
            totalCollisionVolume += volume(Shapes.joinUnoptimized(playerShape, shape, BooleanOp.AND));
            if (totalCollisionVolume * tolerance > playerVolume) return false;
            if (!vertical && Shapes.joinIsNotEmpty(feetShape, shape, BooleanOp.AND)) {
                for (AABB part : Shapes.joinUnoptimized(feetShape, shape, BooleanOp.AND).toAabbs()) {
                    totalCollisionArea += (part.maxX - part.minX) * (part.maxZ - part.minZ);
                }
                if (totalCollisionArea > 0.5 * playerArea) return false;
            }
        }
        return true;
    }

    private static double volume(VoxelShape shape) {
        return shape.toAabbs().stream().mapToDouble(box -> (box.maxX - box.minX) * (box.maxY - box.minY) * (box.maxZ - box.minZ)).sum();
    }

    @Override
    public boolean isInvisible() {
        return true;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Pendurado: a cabeça logo abaixo do fio. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0.0, dimensions.height() - 2.0F, 0.0);
    }

    /**
     * Quem solta fica onde estava pendurado. No IE, o servidor punha o jogador em cima do gancho e o cliente, um instante
     * depois, o devolvia para baixo; aqui o servidor já o deixa embaixo.
     */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return this.getPassengerRidingPosition(passenger);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("slopeModifier", this.slopeModifier);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        this.slopeModifier = input.getFloatOr("slopeModifier", 1.0F);
        setSlopeModifier(this.slopeModifier);
    }

    @Override
    public float getPickRadius() {
        return 0.0F;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Qualquer dano solta o gancho. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        this.discard();
        return true;
    }

    /** {@code handleDismount}: quem solta sai com a velocidade do gancho, caindo se ele descia, e o gancho esfria 10 tiques. */
    private void handleDismount(Entity passenger) {
        Vec3 ridingPosition = this.getPassengerRidingPosition(passenger);
        passenger.teleportTo(ridingPosition.x, ridingPosition.y, ridingPosition.z);
        passenger.setDeltaMovement(this.getDeltaMovement());
        if (this.getDeltaMovement().y < 0.0) {
            passenger.fallDistance = SkylineHelper.fallDistanceFromSpeed(this.getDeltaMovement().y);
            passenger.setOnGround(false);
        }
        SkyhookUserData.of(passenger).release();
        if (this.hand != null && passenger instanceof Player player) {
            ItemStack held = player.getItemInHand(this.hand);
            if (held.is(SWItems.SKYHOOK.get())) player.getCooldowns().addCooldown(held, 10);
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        // no servidor, na hora; no cliente, depois de o pacote acabar de tirar o jogador
        if (this.level().isClientSide()) clientLater.accept(() -> handleDismount(passenger));
        else handleDismount(passenger);
    }

    /** O servidor não arrasta o gancho do cliente ({@code absMoveTo} vazio): a física do cliente o põe no fio. */
    @Override
    public void absSnapTo(double x, double y, double z, float yRot, float xRot) {}

    public @Nullable Connection getConnection() {
        return this.connection;
    }

    /** A velocidade ao longo do fio, em blocos por tique. */
    public double getSpeed() {
        if (this.connection == null || this.start == null) return 0.0;
        if (this.connection.catenary().vertical()) return Math.abs(this.horizontalSpeed);
        double slope = this.connection.slope(this.linePos, this.start);
        return Math.abs(this.horizontalSpeed) * Math.sqrt(1.0 + slope * slope) * getSlopeModifier();
    }

    private double getHorizontalLength() {
        Connection.CatenaryData catenary = this.connection.catenary();
        return catenary.vertical() ? Math.abs(catenary.delta().y) : catenary.horLength();
    }

    private double getStartSignum() {
        return this.start.equals(this.connection.endA()) ? 1.0 : -1.0;
    }
}
