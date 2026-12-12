package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.TurretBlock;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.world.Raytracer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A base das torretas ({@code TurretBlockEntity} do IE): só a base de baixo tem entidade, e é ela que guarda a energia,
 * o dono, a configuração e o alvo. Ligada pela redstone (ou invertida pela chave de fenda), gasta 64 Flux por tique
 * vigiando; acha um alvo na caixa de alcance × 3 de altura, vira o canhão para ele e, se puder agir, conta a carga e
 * dispara ({@link #activate}). O alvo vai ao cliente pelo UUID, para o canhão girar.
 */
public abstract class TurretBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    /** {@code ENERGY_CAPACITY}: 16000 Flux. */
    public static final int CAPACITY_FLUX = 16000;
    public static final long CAPACITY = Voltages.energy(CAPACITY_FLUX);
    /** {@code turret_consumption}: o que a torreta gasta por tique só para vigiar. */
    public static final long CONSUMPTION = Voltages.energy(64);
    /** Os dados da tela: a energia em Flux e as quatro opções de alvo; as torretas acrescentam a sua a partir de {@link #DATA_EXTRA}. */
    public static final int DATA_ENERGY = 0, DATA_WHITELIST = 1, DATA_ANIMALS = 2, DATA_PLAYERS = 3, DATA_NEUTRALS = 4, DATA_EXTRA = 5,
            DATA_COUNT = 6;

    protected long stored;
    private @Nullable String owner;
    private Config config = Config.DEFAULT;
    protected int tick;
    protected @Nullable LivingEntity target;
    private @Nullable UUID targetId;
    /** Só no cliente: para onde o canhão aponta, em graus, já descontada a frente do bloco. */
    public float rotationYaw;
    public float rotationPitch;
    private final Input input = new Input();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> (int) (stored / Voltages.energy(1));
                case DATA_WHITELIST -> config.whitelist ? 1 : 0;
                case DATA_ANIMALS -> config.attackAnimals ? 1 : 0;
                case DATA_PLAYERS -> config.attackPlayers ? 1 : 0;
                case DATA_NEUTRALS -> config.attackNeutrals ? 1 : 0;
                case DATA_EXTRA -> extraOption() ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected TurretBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // ── o que muda de uma torreta para outra ────────────────────────────────────────────────

    protected abstract double range();

    protected abstract boolean canActivate();

    protected abstract int chargeupTicks();

    protected abstract int activeTicks();

    protected abstract boolean loopActivation();

    protected abstract void activate(ServerLevel level);

    /** A opção própria de cada torreta (ejetar as cápsulas, acender o fluido), que vai à tela. */
    protected abstract boolean extraOption();

    public abstract void setExtraOption(boolean value);

    // ── a cada tique ──────────────────────────────────────────────────────────────────────

    public void clientTick(Level level) {
        tickCommon(level);
    }

    /** {@code tickCommon}: reencontra o alvo salvo pelo UUID, larga o que saiu do alcance e, no cliente, gira o canhão. */
    private void tickCommon(Level level) {
        double range = range();
        if (this.targetId != null) {
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(this.worldPosition).inflate(range))) {
                if (entity.getUUID().equals(this.targetId) && isValidTarget(entity, true)) {
                    this.target = entity;
                    break;
                }
            }
            this.targetId = null;
        }
        if (this.target != null) {
            Vec3 delta = gunToTarget(this.target);
            if (delta.lengthSqr() > range * range) {
                this.target = null;
            } else if (level.isClientSide()) {
                double yaw = Mth.atan2(delta.x, delta.z) * (180.0 / Math.PI) - 180.0;
                this.rotationPitch = (float) (Math.atan2(Math.sqrt(delta.x * delta.x + delta.z * delta.z), delta.y) * (180.0 / Math.PI)) - 90.0F;
                float defaultYaw = 180.0F - facing().toYRot();
                // o primeiro quadro só vai até a metade
                this.rotationYaw = this.rotationYaw == 0.0F ? (float) (yaw * 0.5) - defaultYaw : (float) yaw - defaultYaw;
            }
        } else if (level.isClientSide()) {
            this.rotationYaw = (float) (this.rotationYaw * 0.75);
            if (Math.abs(this.rotationYaw) < 10.0F) this.rotationYaw = 0.0F;
            this.rotationPitch = (float) (this.rotationPitch * 0.75);
            if (Math.abs(this.rotationPitch) < 10.0F) this.rotationPitch = 0.0F;
        }
    }

    /** {@code tickServer}. */
    public void serverTick(ServerLevel level) {
        tickCommon(level);
        if (level.getGameTime() % 64L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 63)) markForUpdate();
        if (level.hasNeighborSignal(this.worldPosition) ^ this.config.redstoneControlInverted) {
            if (this.stored < CONSUMPTION) return;
            this.stored -= CONSUMPTION;
            setChanged();
            if (this.target == null || !this.target.isAlive() || level.getEntity(this.target.getId()) == null
                    || this.target.getHealth() <= 0.0F || !canShootEntity(this.target)) {
                this.target = findTarget(level);
                if (this.target != null) markForUpdate();
            }
            if (this.target != null && canActivate()) {
                this.tick++;
                int chargeup = chargeupTicks();
                if (this.tick == chargeup) {
                    activate(level);
                } else if (this.tick > chargeup) {
                    if (loopActivation()) activate(level);
                    else if (this.tick == chargeup + activeTicks()) this.tick = 0;
                }
            } else {
                this.tick = 0;
            }
        } else if (this.target != null) {
            this.target = null;
        }
    }

    /**
     * {@code canShootEntity}: nada sólido entre o canhão e o alvo (fora a parte de cima da própria torreta) e ninguém que
     * ela não deva atingir na linha de tiro, com a caixa de cada um engordada em 0,4625.
     */
    private boolean canShootEntity(LivingEntity entity) {
        Vec3 start = gunPosition();
        Vec3 end = targetVector(entity);
        if (Raytracer.first(start, end, this.level, Set.of(this.worldPosition.above())) != null) return false;
        AABB collateral = entity.getBoundingBox().minmax(new AABB(this.worldPosition.above()));
        for (LivingEntity other : this.level.getEntitiesOfClass(LivingEntity.class, collateral)) {
            if (!isValidTarget(other, false) && other.getBoundingBox().inflate(0.4625).clip(start, end).isPresent()) return false;
        }
        return true;
    }

    /** {@code getTargetVector}: a meia altura dos olhos. */
    protected Vec3 targetVector(LivingEntity entity) {
        return new Vec3(entity.getX(), entity.getY() + 0.5 * entity.getEyeHeight(), entity.getZ());
    }

    /** {@code getGunPosition}: o meio do canhão, 1,375 acima do pé da base. */
    protected Vec3 gunPosition() {
        return new Vec3(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.375, this.worldPosition.getZ() + 0.5);
    }

    protected Vec3 gunToTarget(LivingEntity target) {
        return gunPosition().vectorTo(targetVector(target));
    }

    /** {@code getTarget}: o primeiro alvo válido na caixa do alcance, da altura da base até 3 blocos acima. */
    private @Nullable LivingEntity findTarget(Level level) {
        double range = range();
        BlockPos pos = this.worldPosition;
        AABB box = new AABB(pos.getX() - range, pos.getY(), pos.getZ() - range, pos.getX() + range, pos.getY() + 3, pos.getZ() + range);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (isValidTarget(entity, true)) return entity;
        }
        return null;
    }

    /**
     * {@code isValidTarget}. A lista vale pelo nome de quem é e pelo nome do tipo; por padrão ela poupa quem está nela
     * (com {@code whitelist}, só ela é atacada), e o bicho domado segue o nome do dono. Depois, as três classes. Como no
     * IE, sem alvo atual (ou com um mais longe) a visada não é conferida aqui — só no tique seguinte.
     */
    public boolean isValidTarget(@Nullable LivingEntity entity, boolean checkCanShoot) {
        if (entity == null || !entity.isAlive() || entity.getHealth() <= 0.0F) return false;
        boolean listed = isListed(entity.getName().getString()) || isListed(entity.getType().getDescription().getString());
        if (this.config.whitelist ^ listed) return false;
        if (entity instanceof TamableAnimal tamable) {
            LivingEntity tamer = tamable.getOwner();
            if (tamer != null && this.config.whitelist ^ isListed(tamer.getName().getString())) return false;
        }
        if (entity instanceof Animal && !this.config.attackAnimals) return false;
        if (entity instanceof Player && !this.config.attackPlayers) return false;
        if (!(entity instanceof Player) && !(entity instanceof Animal) && !(entity instanceof Enemy) && !this.config.attackNeutrals) return false;
        if (this.target != null && !(this.worldPosition.distToCenterSqr(entity.position()) < this.worldPosition.distToCenterSqr(this.target.position()))) {
            return !checkCanShoot || canShootEntity(entity);
        }
        return true;
    }

    private boolean isListed(String name) {
        for (String entry : this.config.targetList) if (name.equalsIgnoreCase(entry)) return true;
        return false;
    }

    // ── dono, tela e chave de fenda ──────────────────────────────────────────────────────────

    /** {@code hasOwnerRights}: o dono, quem está no criativo, ou todos se não houver dono. */
    public boolean hasOwnerRights(Player player) {
        if (player.getAbilities().instabuild || this.owner == null || this.owner.isEmpty()) return true;
        return this.owner.equalsIgnoreCase(player.getName().getString());
    }

    /** {@code canUseGui}: quem não é o dono ouve de quem é. */
    public boolean canUseGui(Player player) {
        if (hasOwnerRights(player)) return true;
        player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.not_owner", this.owner));
        return false;
    }

    /** {@code onBEPlaced}: quem pôs vira o dono e entra na lista (que, por padrão, poupa). */
    public void placedBy(Player player) {
        this.owner = player.getName().getString();
        this.config = this.config.addToList(this.owner);
        setChanged();
    }

    /** {@code screwdriverUseSide}: agachado, inverte a redstone — sem olhar quem é o dono, como no IE. */
    public void screwdriver(Player player) {
        if (!player.isShiftKeyDown()) return;
        this.config = this.config.withRedstoneControlInverted(!this.config.redstoneControlInverted);
        player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.rs_control."
                + (this.config.redstoneControlInverted ? "inverted_on" : "inverted_off")));
        setChanged();
        markForUpdate();
    }

    /** {@code resetTarget}: a configuração mudou, procura de novo. */
    public void resetTarget() {
        this.target = null;
    }

    public @Nullable String owner() {
        return this.owner;
    }

    public Config config() {
        return this.config;
    }

    public void setConfig(Config config) {
        this.config = config;
        setChanged();
    }

    public @Nullable LivingEntity target() {
        return this.target;
    }

    public ContainerData data() {
        return this.data;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public EnergyNode energy() {
        return this.input;
    }

    public Direction facing() {
        return getBlockState().getValue(TurretBlock.FACING);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    /** {@code markContainingBlockForUpdate}: o cliente recebe o alvo e a configuração. */
    protected void markForUpdate() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    // ── salvar e componentes ───────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energyStorage", this.stored);
        if (this.owner != null) out.putString("owner", this.owner);
        out.store("config", Config.CODEC, this.config);
        if (this.target != null) out.putString("target", this.target.getUUID().toString());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.stored = Math.max(0, Math.min(CAPACITY, in.getLongOr("energyStorage", 0L)));
        this.owner = in.getString("owner").orElse(null);
        this.config = in.read("config", Config.CODEC).orElse(Config.DEFAULT);
        this.target = null;
        in.getString("target").ifPresent(id -> {
            try {
                this.targetId = UUID.fromString(id);
            } catch (IllegalArgumentException ignored) {
                // um alvo ilegível só se perde
            }
        });
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** {@code getBlockEntityDrop}: a torreta quebrada leva a configuração (sempre, mesmo a de fábrica). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(SWComponents.TURRET_DATA.get(), this.config);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Config fromStack = components.get(SWComponents.TURRET_DATA.get());
        if (fromStack != null) this.config = fromStack;
    }

    @Override
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("config");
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

    /**
     * {@code TurretConfig}: a lista de nomes, se ela é a dos atacados ({@code whitelist}) em vez da dos poupados, as três
     * classes de alvo e a redstone invertida. É o que vai no item quando a torreta é quebrada.
     */
    public record Config(List<String> targetList, boolean whitelist, boolean attackAnimals, boolean attackPlayers, boolean attackNeutrals,
                         boolean redstoneControlInverted) {
        public static final Config DEFAULT = new Config(List.of(), false, false, false, false, false);
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.listOf().fieldOf("targetList").forGetter(Config::targetList),
                Codec.BOOL.fieldOf("whitelist").forGetter(Config::whitelist),
                Codec.BOOL.fieldOf("attackAnimals").forGetter(Config::attackAnimals),
                Codec.BOOL.fieldOf("attackPlayers").forGetter(Config::attackPlayers),
                Codec.BOOL.fieldOf("attackNeutrals").forGetter(Config::attackNeutrals),
                Codec.BOOL.fieldOf("redstoneControlInverted").forGetter(Config::redstoneControlInverted)
        ).apply(instance, Config::new));
        public static final StreamCodec<ByteBuf, Config> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(512).apply(ByteBufCodecs.list()), Config::targetList,
                ByteBufCodecs.BOOL, Config::whitelist,
                ByteBufCodecs.BOOL, Config::attackAnimals,
                ByteBufCodecs.BOOL, Config::attackPlayers,
                ByteBufCodecs.BOOL, Config::attackNeutrals,
                ByteBufCodecs.BOOL, Config::redstoneControlInverted,
                Config::new);

        public Config {
            targetList = List.copyOf(targetList);
        }

        public Config addToList(String name) {
            if (this.targetList.contains(name)) return this;
            List<String> targets = new ArrayList<>(this.targetList);
            targets.add(name);
            return withTargetList(targets);
        }

        /** O IE 12.4.2 tirava da lista imutável e dava erro; aqui sai de fato. */
        public Config removeFromList(int index) {
            if (index < 0 || index >= this.targetList.size()) return this;
            List<String> targets = new ArrayList<>(this.targetList);
            targets.remove(index);
            return withTargetList(targets);
        }

        public Config withTargetList(List<String> targetList) {
            return new Config(targetList, this.whitelist, this.attackAnimals, this.attackPlayers, this.attackNeutrals, this.redstoneControlInverted);
        }

        public Config withWhitelist(boolean whitelist) {
            return new Config(this.targetList, whitelist, this.attackAnimals, this.attackPlayers, this.attackNeutrals, this.redstoneControlInverted);
        }

        public Config withAttackAnimals(boolean attackAnimals) {
            return new Config(this.targetList, this.whitelist, attackAnimals, this.attackPlayers, this.attackNeutrals, this.redstoneControlInverted);
        }

        public Config withAttackPlayers(boolean attackPlayers) {
            return new Config(this.targetList, this.whitelist, this.attackAnimals, attackPlayers, this.attackNeutrals, this.redstoneControlInverted);
        }

        public Config withAttackNeutrals(boolean attackNeutrals) {
            return new Config(this.targetList, this.whitelist, this.attackAnimals, this.attackPlayers, attackNeutrals, this.redstoneControlInverted);
        }

        public Config withRedstoneControlInverted(boolean inverted) {
            return new Config(this.targetList, this.whitelist, this.attackAnimals, this.attackPlayers, this.attackNeutrals, inverted);
        }
    }
}
