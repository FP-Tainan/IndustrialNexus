package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.FloodlightBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWBlocks;
import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.ConnectionPoint;
import net.industrialnexus.steelworks.wire.WireConnectable;
import net.industrialnexus.steelworks.wire.WireNetwork;
import net.industrialnexus.steelworks.wire.WireNode;
import net.industrialnexus.steelworks.wire.WireType;
import net.industrialnexus.steelworks.world.Raytracer;
import net.industrialnexus.steelworks.world.SpawnInterdiction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4d;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * O holofote ({@code FloodlightBlockEntity} do IE): ponto de fio BT que guarda 80 Flux e, com sinal de redstone (ou
 * sem, invertido pela chave de fenda), gasta 5 por tique. Aceso, joga um cone de luzes falsas de até 32 blocos pelos 13
 * raios do IE, postas e tiradas aos poucos a cada 8 tiques; a cabeça gira com o martelo em passos de 11,25°.
 */
public class FloodlightBlockEntity extends BlockEntity implements WireConnectable, SpawnInterdiction.Interdictor {
    /** {@code floodlight_energyDraw}: 5 Flux por tique. */
    public static final long DRAW = Voltages.energy(5);
    /** {@code floodlight_maximumStorage}: 80 Flux. */
    public static final long CAPACITY = Voltages.energy(80);
    public static final float STEP = 11.25F;
    private static final int RANGE = 32;
    private static final int TIME_BETWEEN_SWITCHES = 20;

    private final WireNode node = new WireNode(WireType.Category.LV, 0, WireType.COPPER.wireCurrent());
    private final Input input = new Input();
    private long stored;
    private boolean redstoneInverted;
    /** Para onde o facho aponta de saída ({@code facing}): a direção do jogador, ou cima/baixo. */
    private Direction facing = Direction.NORTH;
    private float rotY;
    private float rotX;
    private final List<BlockPos> fakeLights = new ArrayList<>();
    private final List<BlockPos> lightsToBePlaced = new ArrayList<>();
    private final List<BlockPos> lightsToBeRemoved = new ArrayList<>();
    private int switchCooldown;
    private int turnCooldown;
    private boolean shouldUpdate = true;

    public FloodlightBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FLOODLIGHT.get(), pos, state);
    }

    // ── estado ───────────────────────────────────────────────────────────────────────────

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public boolean active() {
        return getBlockState().getBlock() instanceof FloodlightBlock && getBlockState().getValue(FloodlightBlock.ACTIVE);
    }

    /** O lado em que o holofote está preso ({@code getFacing}, o estado do bloco). */
    public Direction side() {
        return getBlockState().getBlock() instanceof FloodlightBlock ? getBlockState().getValue(FloodlightBlock.FACING) : Direction.UP;
    }

    public Direction facing() {
        return this.facing;
    }

    public float rotX() {
        return this.rotX;
    }

    public float rotY() {
        return this.rotY;
    }

    public boolean redstoneInverted() {
        return this.redstoneInverted;
    }

    public List<BlockPos> fakeLights() {
        return this.fakeLights;
    }

    /** {@code onDirectionalPlacement}: a direção do jogador; se ela dá na parede, cima ou baixo conforme ele olhava. */
    public void placed(Direction side, float yRot, float xRot) {
        Direction aim = Direction.fromYRot(yRot);
        if (aim == side.getOpposite()) aim = xRot > 0.0F ? Direction.DOWN : Direction.UP;
        this.facing = aim;
        setChanged();
    }

    /** {@code screwdriverUseSide}: inverte o controle por redstone. */
    public boolean toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        sync();
        return this.redstoneInverted;
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    private void setActive(boolean active) {
        if (this.level != null && active() != active) {
            this.level.setBlock(this.worldPosition, getBlockState().setValue(FloodlightBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    // ── tique ────────────────────────────────────────────────────────────────────────────

    /** {@code tickServer}. */
    public void serverTick(ServerLevel level) {
        if (this.turnCooldown > 0) this.turnCooldown--;
        boolean activeBeforeTick = active();
        if (this.shouldUpdate) {
            this.lightsToBePlaced.clear();
            updateFakeLights(level, true, activeBeforeTick);
            sync();
            this.shouldUpdate = false;
        }
        boolean enabled = level.hasNeighborSignal(this.worldPosition) ^ this.redstoneInverted;
        // para acender precisa de dez tiques de energia; aceso, de um
        if (this.stored >= (!activeBeforeTick ? DRAW * 10 : DRAW) && enabled && this.switchCooldown <= 0) {
            this.stored -= DRAW;
            setChanged();
            if (!activeBeforeTick) setActive(true);
        } else if (activeBeforeTick) {
            setActive(false);
            this.switchCooldown = TIME_BETWEEN_SWITCHES;
        }
        this.switchCooldown--;
        boolean activeAfterTick = active();
        int spread = this.worldPosition.getX() ^ this.worldPosition.getZ();
        if (activeAfterTick != activeBeforeTick || level.getGameTime() % 512L == (spread & 511)) {
            sync();
            updateFakeLights(level, true, activeAfterTick);
        }
        if (!activeAfterTick && !this.lightsToBePlaced.isEmpty()) this.lightsToBePlaced.clear();
        if ((!this.lightsToBePlaced.isEmpty() || !this.lightsToBeRemoved.isEmpty()) && level.getGameTime() % 8L == (spread & 7)) {
            Iterator<BlockPos> it = this.lightsToBePlaced.iterator();
            int timeout = 0;
            while (it.hasNext() && timeout++ < Math.max(16, 32 - this.lightsToBeRemoved.size())) {
                BlockPos pos = it.next();
                // o IE põe sem olhar de novo; aqui só se a casa ainda estiver vazia, para não apagar bloco posto depois
                if (level.isLoaded(pos) && level.isEmptyBlock(pos)) {
                    level.setBlock(pos, SWBlocks.FAKE_LIGHT.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    if (level.getBlockEntity(pos) instanceof FakeLightBlockEntity light) light.setFloodlight(this.worldPosition);
                    this.fakeLights.add(pos);
                }
                it.remove();
            }
            for (Iterator<BlockPos> removing = this.lightsToBeRemoved.iterator(); removing.hasNext() && timeout++ < 32; ) {
                BlockPos pos = removing.next();
                if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof FakeLightBlockEntity) level.removeBlock(pos, false);
                removing.remove();
            }
            setChanged();
        }
    }

    /** {@code updateFakeLights}: as luzes de agora vão para a lista de tirar, menos as que o novo facho repete. */
    public void updateFakeLights(ServerLevel level, boolean deleteOld, boolean genNew) {
        List<BlockPos> tempRemove = new ArrayList<>();
        for (Iterator<BlockPos> it = this.fakeLights.iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof FakeLightBlockEntity) {
                if (deleteOld) tempRemove.add(pos);
            } else {
                it.remove();
            }
        }
        if (genNew) {
            Vec3[] rays = rays();
            for (int ray = 0; ray < rays.length; ray++) {
                int offset = ray == 0 ? 0 : ray < 4 ? 3 : 1;
                placeLightAlongVector(level, rays[ray], offset, tempRemove);
            }
        }
        this.lightsToBeRemoved.addAll(tempRemove);
    }

    /** Os 13 raios do facho, girados como no IE (a matriz {@code Matrix4} do IE multiplica pela direita, como a da JOML). */
    public Vec3[] rays() {
        Direction side = side();
        float angle = this.facing == Direction.NORTH ? 180 : this.facing == Direction.EAST ? 90 : this.facing == Direction.WEST ? -90 : 0;
        double angleX = Math.toRadians(this.rotX);
        Matrix4d mat = new Matrix4d();
        if (side == Direction.DOWN) {
            mat.scale(1.0, -1.0, 1.0);
        } else if (side != Direction.UP) {
            angle = this.facing == Direction.DOWN ? 180.0F : this.facing == Direction.NORTH ? -90.0F : this.facing == Direction.SOUTH ? 90.0F : angle;
            if (side.getAxis() == Direction.Axis.X) {
                mat.rotate(Math.PI / 2, -1.0, 0.0, 0.0);
                mat.rotate(Math.PI / 2, 0.0, 0.0, -side.getAxisDirection().getStep());
            } else {
                mat.rotate(Math.PI / 2, -1.0, 0.0, 0.0);
                if (side == Direction.SOUTH) {
                    mat.rotate(Math.PI, 0.0, 0.0, 1.0);
                    if (this.facing.getAxis() == Direction.Axis.X) angle = -angle;
                }
            }
        }
        Vec3[] rays = new Vec3[13];
        mat.rotate(Math.toRadians(angle + this.rotY), 0.0, 1.0, 0.0);
        mat.rotate(-angleX, 1.0, 0.0, 0.0);
        rays[0] = apply(mat);
        mat.rotate(Math.PI / 8, 0.0, 1.0, 0.0);
        rays[1] = apply(mat);
        mat.rotate(-Math.PI / 16, 0.0, 1.0, 0.0);
        rays[5] = apply(mat);
        mat.rotate(-Math.PI / 8, 0.0, 1.0, 0.0);
        rays[6] = apply(mat);
        mat.rotate(-Math.PI / 16, 0.0, 1.0, 0.0);
        rays[2] = apply(mat);
        mat.rotate(Math.PI / 8, 0.0, 1.0, 0.0);
        mat.rotate(Math.PI / 8, 1.0, 0.0, 0.0);
        rays[3] = apply(mat);
        mat.rotate(-Math.PI / 16, 1.0, 0.0, 0.0);
        rays[7] = apply(mat);
        mat.rotate(-Math.PI / 8, 1.0, 0.0, 0.0);
        rays[8] = apply(mat);
        mat.rotate(-Math.PI / 16, 1.0, 0.0, 0.0);
        rays[4] = apply(mat);
        mat.rotate(Math.PI / 8, 1.0, 0.0, 0.0);
        mat.rotate(Math.PI / 16, 1.0, 0.0, 0.0);
        mat.rotate(Math.PI / 16, 0.0, 1.0, 0.0);
        rays[9] = apply(mat);
        mat.rotate(-Math.PI / 8, 0.0, 1.0, 0.0);
        rays[10] = apply(mat);
        mat.rotate(-Math.PI / 8, 1.0, 0.0, 0.0);
        rays[11] = apply(mat);
        mat.rotate(Math.PI / 8, 0.0, 1.0, 0.0);
        rays[12] = apply(mat);
        return rays;
    }

    private static Vec3 apply(Matrix4d mat) {
        Vector3d out = mat.transformPosition(new Vector3d(0.0, 0.0, 1.0));
        return new Vec3(out.x, out.y, out.z);
    }

    /**
     * {@code placeLightAlongVector}: do meio do bloco (um quarto acima) até o primeiro bloco no caminho ou 32 blocos,
     * uma luz a cada três casas vazias.
     */
    private void placeLightAlongVector(ServerLevel level, Vec3 vec, int offset, List<BlockPos> checklist) {
        Vec3 light = Vec3.atCenterOf(this.worldPosition).add(0.0, 0.25, 0.0);
        BlockPos hit = Raytracer.first(vec.add(light), light.add(vec.scale(RANGE)), level, Set.of(this.worldPosition));
        double maxDistance = hit != null ? Vec3.atCenterOf(hit).add(0.0, 0.25, 0.0).distanceToSqr(light) : RANGE * RANGE;
        for (int i = 1 + offset; i <= RANGE; i++) {
            BlockPos target = this.worldPosition.offset((int) Math.round(vec.x * i), (int) Math.round(vec.y * i), (int) Math.round(vec.z * i));
            double dist = vec.x * i * vec.x * i + vec.y * i * vec.y * i + vec.z * i * vec.z * i;
            if (dist > maxDistance) break;
            if (!level.isOutsideBuildHeight(this.worldPosition) && !target.equals(this.worldPosition) && level.isLoaded(target)
                    && level.isEmptyBlock(target)) {
                if (!checklist.remove(target)) this.lightsToBePlaced.add(target);
                i += 2;
            }
        }
    }

    // ── martelo ──────────────────────────────────────────────────────────────────────────

    /** {@code canComputerTurn}: aceso, só um giro a cada 20 tiques. */
    public boolean canTurn() {
        return this.turnCooldown <= 0 || !active();
    }

    /** {@code turnX}: inclina a cabeça, de -11,25° a 191,25°. */
    public void turnX(boolean back) {
        if (!canTurn()) return;
        this.rotX = Math.min(191.25F, Math.max(-11.25F, this.rotX + (back ? -STEP : STEP)));
        turned();
    }

    /** {@code turnY}: gira a cabeça em volta do pé. */
    public void turnY(boolean back) {
        if (!canTurn()) return;
        this.rotY = (float) (this.rotY + (back ? -11.25 : 11.25));
        this.rotY %= 360.0F;
        turned();
    }

    private void turned() {
        if (active()) {
            this.turnCooldown = 20;
            this.shouldUpdate = true;
        }
        sync();
    }

    @Override
    public double interdictionRangeSquared() {
        return active() ? 1024.0 : 0.0;
    }

    // ── fios ─────────────────────────────────────────────────────────────────────────────

    public ConnectionPoint point() {
        return new ConnectionPoint(this.worldPosition, 0);
    }

    @Override
    public ConnectionPoint targetPoint(BlockPos pos, Vec3 hit, WireType type) {
        return point();
    }

    /** {@code canConnectCable}: fio BT, quantos forem. */
    @Override
    public boolean canConnect(ConnectionPoint point, WireType type, int existing) {
        return type.category() == WireType.Category.LV;
    }

    /** {@code getConnectionOffset}: no pé, na beirada do lado de onde o fio vem. */
    @Override
    public Vec3 connectionOffset(ConnectionPoint here, ConnectionPoint other, WireType type) {
        BlockPos otherPos = other.pos();
        int xDif = otherPos.getX() - this.worldPosition.getX();
        int yDif = otherPos.getY() - this.worldPosition.getY();
        int zDif = otherPos.getZ() - this.worldPosition.getZ();
        Direction side = side();
        double x, y, z;
        switch (side.getAxis()) {
            case Y -> {
                x = Math.abs(xDif) >= Math.abs(zDif) ? (xDif >= 0 ? 0.9375 : 0.0625) : 0.5;
                y = side == Direction.DOWN ? 0.9375 : 0.0625;
                z = Math.abs(zDif) > Math.abs(xDif) ? (zDif >= 0 ? 0.9375 : 0.0625) : 0.5;
            }
            case Z -> {
                x = Math.abs(xDif) >= Math.abs(yDif) ? (xDif >= 0 ? 0.9375 : 0.0625) : 0.5;
                y = Math.abs(yDif) > Math.abs(xDif) ? (yDif >= 0 ? 0.9375 : 0.0625) : 0.5;
                z = side == Direction.NORTH ? 0.9375 : 0.0625;
            }
            default -> {
                x = side == Direction.WEST ? 0.9375 : 0.0625;
                y = Math.abs(yDif) >= Math.abs(zDif) ? (yDif >= 0 ? 0.9375 : 0.0625) : 0.5;
                z = Math.abs(zDif) > Math.abs(yDif) ? (zDif >= 0 ? 0.9375 : 0.0625) : 0.5;
            }
        }
        return new Vec3(x, y, z);
    }

    @Override
    public @Nullable EnergyNode wireNode(int index) {
        return index == 0 ? this.node : null;
    }

    /** {@code isSink}: do ponto de fio sai também a entrada do holofote. */
    @Override
    public void internalLinks(ConnectionPoint point, BiConsumer<BlockPos, EnergyNode> out) {
        out.accept(this.worldPosition, this.input);
    }

    /** {@code setRemovedIE}: quebrado, as luzes falsas somem e os fios caem como rolos. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(this.level instanceof ServerLevel server)) return;
        for (BlockPos light : this.fakeLights) {
            if (server.isLoaded(light) && server.getBlockEntity(light) instanceof FakeLightBlockEntity) server.removeBlock(light, false);
        }
        for (Connection connection : WireNetwork.get(server).removeAll(pos)) {
            Block.popResource(server, pos, new ItemStack(connection.type().coil()));
        }
    }

    // ── salvamento ─────────────────────────────────────────────────────────────────────

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energyStorage", this.stored);
        out.putBoolean("redstoneControlInverted", this.redstoneInverted);
        out.putInt("facing", this.facing.get3DDataValue());
        out.putFloat("rotY", this.rotY);
        out.putFloat("rotX", this.rotX);
        out.store("fakeLights", BlockPos.CODEC.listOf(), List.copyOf(this.fakeLights));
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        this.stored = Math.max(0, Math.min(CAPACITY, in.getLongOr("energyStorage", 0L)));
        this.redstoneInverted = in.getBooleanOr("redstoneControlInverted", false);
        this.facing = Direction.from3DDataValue(in.getIntOr("facing", Direction.NORTH.get3DDataValue()));
        this.rotY = in.getFloatOr("rotY", 0.0F);
        this.rotX = in.getFloatOr("rotX", 0.0F);
        this.fakeLights.clear();
        in.read("fakeLights", BlockPos.CODEC.listOf()).ifPresent(this.fakeLights::addAll);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** {@code getRequestedEnergy} e {@code insertEnergy}: pede até encher. */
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
