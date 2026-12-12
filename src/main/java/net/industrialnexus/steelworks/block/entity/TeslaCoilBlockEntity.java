package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.TeslaCoilBlock;
import net.industrialnexus.steelworks.effect.SWEffects;
import net.industrialnexus.steelworks.network.TeslaZapPayload;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A bobina de Tesla ({@code TeslaCoilBlockEntity} do IE), na base. A cada 32 tiques, ligada (redstone, ou sem ela com a
 * chave de fenda) e com energia, gasta 256 Flux e procura quem está vivo a até 6 blocos: um deles, sorteado, leva 6 de
 * choque e fica atordoado (mais 512 Flux). Sem ninguém, a cada 128 tiques solta uma faísca num bloco por perto. No modo
 * fraco, metade da energia e do alcance.
 */
public class TeslaCoilBlockEntity extends BlockEntity {
    /** {@code MutableEnergyStorage(48000)}. */
    public static final long CAPACITY = Voltages.energy(48000);
    /** {@code teslacoil_consumption}: 256 Flux a cada disparo do ciclo. */
    public static final long DRAIN = Voltages.energy(256);
    /** {@code teslacoil_consumption_active}: mais 512 Flux por choque. */
    public static final long ACTIVE_DRAIN = Voltages.energy(512);
    /** {@code teslacoil_damage}. */
    public static final float DAMAGE = 6.0F;
    /** {@code IEDamageSources.causeTeslaDamage}: o choque (atravessa a armadura). */
    public static final ResourceKey<DamageType> TESLA = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("tesla"));
    /** {@code causeTeslaPrimaryDamage}: o circuito primário, para quem mexe na bobina ligada. */
    public static final ResourceKey<DamageType> TESLA_PRIMARY = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("tesla_primary"));
    public static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("tesla"));

    private final Input input = new Input();
    private long stored;
    private boolean redstoneInverted;
    private boolean lowPower;
    /** Cliente: os raios em curso ({@code effectMap}). */
    public final List<LightningAnimation> effects = new ArrayList<>();

    public TeslaCoilBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TESLA_COIL.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getBlock() instanceof TeslaCoilBlock ? getBlockState().getValue(TeslaCoilBlock.FACING) : Direction.UP;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public boolean redstoneInverted() {
        return this.redstoneInverted;
    }

    public boolean lowPower() {
        return this.lowPower;
    }

    public EnergyNode energy() {
        return this.input;
    }

    /** A lâmpada fluorescente no campo tira 1 Flux por pulso ({@code extractEnergy(1)}); sem ele, não acende. */
    public boolean drawForTube() {
        long one = net.industrialnexus.machines.energy.Voltages.energy(1);
        if (this.stored < one) return false;
        this.stored -= one;
        return true;
    }

    /** {@code canRun}: ligada pela redstone (ou invertida) e com a energia pedida. */
    public boolean canRun(long drain) {
        return this.level != null && (this.level.hasNeighborSignal(this.worldPosition) ^ this.redstoneInverted) && this.stored >= drain;
    }

    private long drain() {
        return this.lowPower ? DRAIN / 2 : DRAIN;
    }

    /** {@code tickServer}. */
    public void serverTick(ServerLevel level) {
        int timeKey = this.worldPosition.getX() ^ this.worldPosition.getZ();
        long drain = drain();
        if (level.getGameTime() % 32L != (timeKey & 31) || !canRun(drain)) return;
        this.stored -= drain;
        double radius = this.lowPower ? 3.0 : 6.0;
        Vec3 center = Vec3.atCenterOf(this.worldPosition);
        AABB small = new AABB(center.x - radius, center.y - radius, center.z - radius, center.x + radius, center.y + radius, center.z + radius);
        AABB big = small.inflate(radius / 2.0);
        List<Entity> all = level.getEntitiesOfClass(Entity.class, big);
        List<LivingEntity> targets = new ArrayList<>();
        for (Entity entity : all) {
            if (entity instanceof LivingEntity living && small.intersects(entity.getBoundingBox())) targets.add(living);
        }
        LivingEntity target = null;
        if (!targets.isEmpty()) {
            target = targets.get(level.getRandom().nextInt(targets.size()));
            long active = this.lowPower ? ACTIVE_DRAIN / 2 : ACTIVE_DRAIN;
            if (this.stored >= active) {
                this.stored -= active;
                target.addEffect(new MobEffectInstance(SWEffects.stunned(), 128));
                // o traje de Faraday anula a meia força ({@code TC_LOW}) e derrete na força total ({@code TC_HIGH})
                float damage = net.industrialnexus.steelworks.item.ElectricEquipment.strike(target, DAMAGE, this.lowPower
                        ? net.industrialnexus.steelworks.item.ElectricEquipment.TESLA_LOW : net.industrialnexus.steelworks.item.ElectricEquipment.TESLA_HIGH);
                if (damage > 0.0F) {
                    target.hurtServer(level, level.damageSources().source(TESLA), damage);
                    // {@code ElectricDamageSource.apply} devolve se houve dano: então o fogo pisca e volta como estava
                    int fire = target.getRemainingFireTicks();
                    target.setRemainingFireTicks(1);
                    target.setRemainingFireTicks(fire);
                }
                send(level, new TeslaZapPayload(this.worldPosition, target.getId(), 0.0, 0.0, 0.0));
            }
        }
        // o campo ({@code TC_FIELD}): quem está perto e não levou o raio; a lâmpada posta acende, o que se veste reage
        for (Entity entity : all) {
            if (entity == target) continue;
            if (entity instanceof net.industrialnexus.steelworks.entity.TeslaEntity tesla) tesla.onTeslaHit(this, this.lowPower);
            else if (entity instanceof LivingEntity living) {
                net.industrialnexus.steelworks.item.ElectricEquipment.field(living, net.industrialnexus.steelworks.item.ElectricEquipment.TESLA_FIELD);
            }
        }
        if (targets.isEmpty() && level.getGameTime() % 128L == (timeKey & 127)) freeStreamer(level);
        setChanged();
    }

    /** As faíscas soltas: um bloco sorteado em volta da ponta, ou o primeiro adiante e atrás dele, até 6 casas. */
    private void freeStreamer(ServerLevel level) {
        RandomSource random = level.getRandom();
        Direction facing = facing();
        double tV = (random.nextDouble() - 0.5) * 8.0;
        double tH = (random.nextDouble() - 0.5) * 8.0;
        if (this.lowPower) {
            tV /= 2.0;
            tH /= 2.0;
        }
        tV += tV < 0.0 ? -2.0 : 2.0;
        tH += tH < 0.0 ? -2.0 : 2.0;
        BlockPos targetBlock = this.worldPosition.offset(
                (int) (facing.getAxis() == Direction.Axis.X ? 0.0 : tH),
                (int) (facing.getAxis() == Direction.Axis.Y ? 0.0 : tV),
                (int) (facing.getAxis() == Direction.Axis.Y ? tV : facing.getAxis() == Direction.Axis.X ? tH : 0.0));
        double tL = 0.0;
        boolean found = false;
        if (!level.isEmptyBlock(targetBlock)) {
            VoxelShape shape = level.getBlockState(targetBlock).getShape(level, targetBlock);
            if (!shape.isEmpty()) {
                AABB bounds = shape.bounds();
                tL = switch (facing) {
                    case UP -> targetBlock.getY() - this.worldPosition.getY() + bounds.maxY;
                    case DOWN -> targetBlock.getY() - this.worldPosition.getY() + bounds.minY;
                    case NORTH -> targetBlock.getZ() - this.worldPosition.getZ() + bounds.minZ;
                    case SOUTH -> targetBlock.getZ() - this.worldPosition.getZ() + bounds.maxZ;
                    case WEST -> targetBlock.getX() - this.worldPosition.getX() + bounds.minX;
                    default -> targetBlock.getX() - this.worldPosition.getX() + bounds.maxX;
                };
                found = true;
            }
        }
        if (!found) {
            boolean positiveFirst = random.nextBoolean();
            for (int i = 0; i < 2 && !found; i++) {
                Direction toward = positiveFirst ? facing : facing.getOpposite();
                for (int ll = 0; ll <= 6; ll++) {
                    BlockPos targetBlock2 = targetBlock.relative(toward, ll);
                    if (level.isEmptyBlock(targetBlock2)) continue;
                    VoxelShape shape = level.getBlockState(targetBlock2).getShape(level, targetBlock2);
                    if (shape.isEmpty()) continue;
                    AABB bounds = shape.bounds();
                    // como no IE: no eixo x a conta também usa o z
                    tL = facing.getAxis() == Direction.Axis.Y ? targetBlock2.getY() - this.worldPosition.getY()
                            : targetBlock2.getZ() - this.worldPosition.getZ();
                    tL += switch (toward) {
                        case UP -> bounds.maxY;
                        case DOWN -> bounds.minY;
                        case NORTH -> bounds.minZ;
                        case SOUTH -> bounds.maxZ;
                        case WEST -> bounds.minX;
                        default -> bounds.maxX;
                    };
                    found = true;
                    break;
                }
                positiveFirst = !positiveFirst;
            }
        }
        if (found) send(level, new TeslaZapPayload(this.worldPosition, -1, tL, tV, tH));
    }

    private void send(ServerLevel level, TeslaZapPayload payload) {
        for (ServerPlayer player : PlayerLookup.tracking(this)) {
            if (ServerPlayNetworking.canSend(player, TeslaZapPayload.TYPE)) ServerPlayNetworking.send(player, payload);
        }
    }

    /**
     * {@code screwdriverUseSide}: inverte a redstone; agachado, troca o modo de potência, mas só com a bobina parada —
     * ligada, quem mexe leva o choque do circuito primário.
     */
    public void screwdriver(Player player) {
        if (!(this.level instanceof ServerLevel server)) return;
        if (player.isShiftKeyDown()) {
            if (canRun(drain())) {
                player.hurtServer(server, server.damageSources().source(TESLA_PRIMARY), Float.MAX_VALUE);
            } else {
                this.lowPower = !this.lowPower;
                player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.tesla." + (this.lowPower ? "low_power" : "high_power")));
                setChanged();
            }
        } else {
            this.redstoneInverted = !this.redstoneInverted;
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control." + (this.redstoneInverted ? "inverted_on" : "inverted_off")));
            setChanged();
            server.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // ── cliente ──────────────────────────────────────────────────────────────────────────

    /** {@code tickClient}. */
    public void clientTick() {
        this.effects.removeIf(LightningAnimation::tick);
    }

    /** {@code receiveMessageFromServer}: o raio até a criatura atingida, ou a faísca solta. */
    public void receive(TeslaZapPayload payload, RandomSource random) {
        if (this.level == null) return;
        Direction facing = facing();
        if (payload.entity() >= 0) {
            if (!(this.level.getEntity(payload.entity()) instanceof LivingEntity target)) return;
            double dx = target.getX() - this.worldPosition.getX();
            double dy = target.getY() - this.worldPosition.getY();
            double dz = target.getZ() - this.worldPosition.getZ();
            Direction f;
            if (facing.getAxis() == Direction.Axis.Y) {
                f = Math.abs(dz) > Math.abs(dx) ? (dz < 0.0 ? Direction.NORTH : Direction.SOUTH) : (dx < 0.0 ? Direction.WEST : Direction.EAST);
            } else if (facing.getAxis() == Direction.Axis.Z) {
                f = Math.abs(dy) > Math.abs(dx) ? (dy < 0.0 ? Direction.DOWN : Direction.UP) : (dx < 0.0 ? Direction.WEST : Direction.EAST);
            } else {
                f = Math.abs(dy) > Math.abs(dz) ? (dy < 0.0 ? Direction.DOWN : Direction.UP) : (dz < 0.0 ? Direction.NORTH : Direction.SOUTH);
            }
            Vec3 start = start(facing, f, random);
            this.effects.add(new LightningAnimation(start, target, null));
            this.level.playLocalSound(start.x, start.y, start.z, SOUND, SoundSource.BLOCKS, 2.5F, 0.5F + random.nextFloat(), true);
        } else {
            double tL = payload.tL(), tV = payload.tV(), tH = payload.tH();
            double tx = facing.getAxis() == Direction.Axis.X ? tL : tH;
            double ty = facing.getAxis() == Direction.Axis.Y ? tL : tV;
            double tz = facing.getAxis() == Direction.Axis.Y ? tV : facing.getAxis() == Direction.Axis.X ? tH : tL;
            Direction f;
            if (facing.getAxis() == Direction.Axis.Y) {
                f = Math.abs(tz) > Math.abs(tx) ? (tz < 0.0 ? Direction.NORTH : Direction.SOUTH) : (tx < 0.0 ? Direction.WEST : Direction.EAST);
            } else if (facing.getAxis() == Direction.Axis.Z) {
                f = Math.abs(ty) > Math.abs(tx) ? (ty < 0.0 ? Direction.DOWN : Direction.UP) : (tx < 0.0 ? Direction.WEST : Direction.EAST);
            } else {
                f = Math.abs(ty) > Math.abs(tz) ? (ty < 0.0 ? Direction.DOWN : Direction.UP) : (tz < 0.0 ? Direction.NORTH : Direction.SOUTH);
            }
            Vec3 start = start(facing, f, random);
            this.effects.add(new LightningAnimation(start, null, Vec3.atLowerCornerOf(this.worldPosition).add(tx, ty, tz)));
            this.level.playLocalSound(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), SOUND, SoundSource.BLOCKS,
                    2.5F, 0.5F + random.nextFloat(), true);
        }
    }

    /** De onde o raio sai: na bola da ponta, para o lado do alvo, com um desvio sorteado para o lado. */
    private Vec3 start(Direction facing, Direction f, RandomSource random) {
        double verticalOffset = 1.0 + random.nextDouble() * 0.25;
        Vec3 pos = Vec3.atCenterOf(this.worldPosition)
                .add(facing.getStepX() * verticalOffset, facing.getStepY() * verticalOffset, facing.getStepZ() * verticalOffset)
                .add(f.getStepX() * 0.375, f.getStepY() * 0.375, f.getStepZ() * 0.375);
        Direction side = f.getClockWise(facing.getAxis());
        double shift = (random.nextDouble() - 0.5) * 0.75;
        return pos.add(side.getStepX() * shift, side.getStepY() * shift, side.getStepZ() * shift);
    }

    /** {@code LightningAnimation}: um raio de 12 pontos, refeito a cada poucos quadros, que dura 20 tiques. */
    public static final class LightningAnimation {
        public final Vec3 startPos;
        public final @Nullable LivingEntity targetEntity;
        public final @Nullable Vec3 targetPos;
        public final List<Vec3> subPoints = new ArrayList<>();
        private int lifeTimer = 20;
        private int animationTimer = 4;
        private @Nullable Vec3 prevTarget;

        public LightningAnimation(Vec3 startPos, @Nullable LivingEntity targetEntity, @Nullable Vec3 targetPos) {
            this.startPos = startPos;
            this.targetEntity = targetEntity;
            this.targetPos = targetPos;
        }

        public Vec3 end() {
            return this.targetEntity != null ? this.targetEntity.position() : this.targetPos;
        }

        /** {@code shoudlRecalculateLightning}. */
        public boolean shouldRecalculate() {
            if (this.subPoints.isEmpty() || this.animationTimer == 0) return true;
            boolean moved = false;
            Vec3 end = end();
            if (this.prevTarget != null) moved = this.prevTarget.distanceTo(end) > 1.0;
            this.prevTarget = end;
            return moved;
        }

        /** {@code createLightning}. */
        public void createLightning(RandomSource random) {
            this.subPoints.clear();
            Vec3 end = end();
            Vec3 dist = end.subtract(this.startPos);
            double points = 12.0;
            for (int i = 0; i < points; i++) {
                Vec3 sub = this.startPos.add(dist.x / points * i, dist.y / points * i, dist.z / points * i);
                double fixPointDist = (i - points / 2.0) / (points / 2.0);
                double mod = 1.0 - 0.75 * Math.abs(fixPointDist);
                double offX = (random.nextDouble() - 0.5) * mod;
                double offY = (random.nextDouble() - 0.5) * mod;
                double offZ = (random.nextDouble() - 0.5) * mod;
                if (fixPointDist < 0.0) {
                    offY += 0.75 * mod * (0.75 + fixPointDist);
                    offX = sub.x - this.startPos.x < 0.0 ? -Math.abs(offX) : Math.abs(offX);
                    offZ = sub.z - this.startPos.z < 0.0 ? -Math.abs(offZ) : Math.abs(offZ);
                } else {
                    offY = Math.min(end.y - sub.y + 1.0 * (1.0 - fixPointDist) * -Math.signum(dist.y), offY);
                    offX = Math.abs(offX) * (end.x - sub.x);
                    offZ = Math.abs(offZ) * (end.z - sub.z);
                }
                this.subPoints.add(sub.add(offX, offY, offZ));
            }
            this.animationTimer = 4 + random.nextInt(5) - 2;
        }

        /** Um tique: devolve se o raio acabou. */
        public boolean tick() {
            this.animationTimer--;
            this.lifeTimer--;
            return this.lifeTimer <= 0;
        }
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("redstoneInverted", this.redstoneInverted);
        out.putBoolean("lowPower", this.lowPower);
        out.putLong("energyStorage", this.stored);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.redstoneInverted = in.getBooleanOr("redstoneInverted", false);
        this.lowPower = in.getBooleanOr("lowPower", false);
        this.stored = Math.max(0, Math.min(CAPACITY, in.getLongOr("energyStorage", 0L)));
    }

    /** {@code makeEnergyInput}: pede até encher. */
    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            setStoredEnergy(stored + power);
        }
    }
}
