package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.WatermillBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * O centro da roda d'água ({@code WatermillBlockEntity}): soma o torque que a água em volta faz no aro (por cima, a
 * roda de queda; pelo lado, a de peito), tira a resistência da água parada, e entrega a rotação ao dínamo de uma das
 * pontas do eixo. Até três rodas no mesmo eixo somam o torque e giram juntas. As contas são as do IE.
 */
public class WatermillBlockEntity extends BlockEntity {
    /** Volta inteira por tique, em fração de volta ({@code 2.5E-4 × torque ÷ rodas}). */
    private static final double SPEED_PER_TORQUE = 2.5E-4;
    private static final int MAX_WHEELS = 3;
    /** As dezesseis casas do aro, logo fora da roda, com a roda no plano xy (frente norte/sul). */
    private static final List<Vec3> OFFSETS_Z = List.of(
            new Vec3(3, 1, 0), new Vec3(3, 0, 0), new Vec3(3, -1, 0), new Vec3(2, -2, 0),
            new Vec3(1, -3, 0), new Vec3(0, -3, 0), new Vec3(-1, -3, 0), new Vec3(-2, -2, 0),
            new Vec3(-3, -1, 0), new Vec3(-3, 0, 0), new Vec3(-3, 1, 0), new Vec3(-2, 2, 0),
            new Vec3(-1, 3, 0), new Vec3(0, 3, 0), new Vec3(1, 3, 0), new Vec3(2, 2, 0));
    private static final List<Vec3> OFFSETS_X = List.of(
            new Vec3(0, 1, 3), new Vec3(0, 0, 3), new Vec3(0, -1, 3), new Vec3(0, -2, 2),
            new Vec3(0, -3, 1), new Vec3(0, -3, 0), new Vec3(0, -3, -1), new Vec3(0, -2, -2),
            new Vec3(0, -1, -3), new Vec3(0, 0, -3), new Vec3(0, 1, -3), new Vec3(0, 2, -2),
            new Vec3(0, 3, -1), new Vec3(0, 3, 0), new Vec3(0, 3, 1), new Vec3(0, 2, 2));

    /** O som do cliente ({@code handleTileSound}), posto pelo lado do cliente. */
    public static @Nullable Consumer<WatermillBlockEntity> clientSound;

    private double rotation;
    private double speed;
    private double powerOut;
    private long deferredUpdateTick;
    private boolean searched;
    /** Para que ponta do eixo está o dínamo que esta roda toca, ou nulo. */
    private @Nullable Direction dynamoSide;

    public WatermillBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.WATERMILL.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(WatermillBlock.FACING);
    }

    public double rotation() {
        return this.rotation;
    }

    public double speed() {
        return this.speed;
    }

    public double powerOut() {
        return this.powerOut;
    }

    public void tickClient() {
        this.rotation = (this.rotation + this.speed) % 1.0;
        if (clientSound != null && Math.abs(this.speed) > 0.0) clientSound.accept(this);
    }

    public void tickServer() {
        this.rotation = (this.rotation + this.speed) % 1.0;
        DynamoBlockEntity dynamo = this.dynamoSide == null ? null : DynamoBlockEntity.acceptor(this.level, this.worldPosition, this.dynamoSide);
        if (dynamo != null && this.powerOut > 0.0) {
            dynamo.inputRotation(this.powerOut);
            if (this.level.getGameTime() % 1024L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 1023)) handleUpdate(null);
        }
        if (!this.searched || this.level.getGameTime() > this.deferredUpdateTick) handleUpdate(null);
    }

    /** {@code setShouldUpdate}: refazer as contas no próximo tique. */
    public void setShouldUpdate() {
        if (this.level != null) this.deferredUpdateTick = Math.min(this.deferredUpdateTick, this.level.getGameTime());
    }

    private @Nullable WatermillBlockEntity wheelAt(BlockPos pos) {
        if (!this.level.isLoaded(pos)) return null;
        return this.level.getBlockEntity(pos) instanceof WatermillBlockEntity wheel ? wheel : null;
    }

    /**
     * {@code handleUpdate}: a roda com o dínamo numa ponta soma o torque dela e das que seguem no eixo (até três, parando
     * na primeira travada) e passa a velocidade adiante; a que não tem dínamo pede à vizinha do eixo que procure.
     */
    public void handleUpdate(@Nullable Direction search) {
        Direction facing = facing();
        boolean front = DynamoBlockEntity.acceptor(this.level, this.worldPosition, facing) != null;
        boolean back = !front && DynamoBlockEntity.acceptor(this.level, this.worldPosition, facing.getOpposite()) != null;
        this.searched = true;
        if (front || back) {
            this.dynamoSide = front ? facing : facing.getOpposite();
            Direction step = this.dynamoSide.getOpposite();
            this.powerOut = 0.0;
            this.speed = 0.0;
            if (!isBlocked()) {
                int wheels = 1;
                double torque = getIFScaledTorque();
                for (int i = 1; i < MAX_WHEELS; i++) {
                    WatermillBlockEntity next = wheelAt(this.worldPosition.relative(step, i));
                    if (next == null || next.isBlocked()) break;
                    torque += next.getIFScaledTorque();
                    wheels++;
                }
                this.powerOut = Math.abs(torque);
                this.speed = SPEED_PER_TORQUE * torque / wheels;
            }
            sync();
            boolean blocked = false;
            for (int i = 1; i < MAX_WHEELS; i++) {
                WatermillBlockEntity next = wheelAt(this.worldPosition.relative(step, i));
                if (next != null) {
                    blocked = blocked || next.isBlocked();
                    next.speed = blocked ? 0.0 : this.speed;
                    next.rotation = blocked ? 0.0 : this.rotation;
                    next.sync();
                }
            }
        } else {
            this.dynamoSide = null;
            if (search == null) {
                WatermillBlockEntity ahead = wheelAt(this.worldPosition.relative(facing));
                if (ahead != null) ahead.handleUpdate(facing);
                WatermillBlockEntity behind = wheelAt(this.worldPosition.relative(facing.getOpposite()));
                if (behind != null) behind.handleUpdate(facing.getOpposite());
            } else {
                WatermillBlockEntity next = wheelAt(this.worldPosition.relative(search));
                if (next != null) next.handleUpdate(search);
            }
        }
        this.deferredUpdateTick = Long.MAX_VALUE;
        setChanged();
    }

    private void sync() {
        setChanged();
        BlockState state = getBlockState();
        this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
    }

    /**
     * {@code isBlocked}: travada se um bloco de face cheia encosta na roda — nos quatro cantos de fora do disco ou no
     * aro, a três casas do centro.
     */
    public boolean isBlocked() {
        if (this.level == null) return true;
        Direction facing = facing();
        boolean z = facing.getAxis() == Direction.Axis.Z;
        for (Direction fdY : new Direction[]{Direction.UP, Direction.DOWN}) {
            for (Direction fdW : z ? new Direction[]{Direction.EAST, Direction.WEST} : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
                BlockPos pos = this.worldPosition.relative(fdW, 2).relative(fdY, 2);
                BlockState state = this.level.getBlockState(pos);
                if (Block.isFaceFull(state.getShape(this.level, pos), fdW.getOpposite())) return true;
                if (Block.isFaceFull(state.getShape(this.level, pos), fdY.getOpposite())) return true;
            }
        }
        for (Direction side : z ? new Direction[]{Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN}
                : new Direction[]{Direction.SOUTH, Direction.NORTH, Direction.UP, Direction.DOWN}) {
            BlockPos ring = this.worldPosition.relative(side, 3);
            for (BlockPos pos : new BlockPos[]{ring.relative(side.getClockWise(facing.getAxis())), ring, ring.relative(side.getCounterClockWise(facing.getAxis()))}) {
                if (Block.isFaceFull(this.level.getBlockState(pos).getShape(this.level, pos), side.getOpposite())) return true;
            }
        }
        return false;
    }

    /** {@code getIFScaledTorque}: o componente do torque no eixo, × 1,25. */
    public double getIFScaledTorque() {
        boolean zFacing = facing().getAxis() == Direction.Axis.Z;
        Vec3 torque = getTorque(zFacing, getOvershot(zFacing));
        return (zFacing ? torque.z() : torque.x()) * 1.25;
    }

    private Vec3 getTorque(boolean zAxis, boolean overshot) {
        Vec3 torque = overshot ? getOvershotTorque(zAxis) : getBreastshotTorque(zAxis);
        return torque.add(getResistanceTorque(torque, zAxis));
    }

    private FluidState fluidAt(int dx, int dy, int dz) {
        return this.level.getFluidState(this.worldPosition.offset(dx, dy, dz));
    }

    /** Água por cima da roda (ou quase cheia logo ao lado do aro, no alto): roda de queda. */
    private boolean getOvershot(boolean zAxis) {
        int x = zAxis ? 1 : 0, z = zAxis ? 0 : 1;
        return !fluidAt(-x, 3, -z).isEmpty() || !fluidAt(0, 3, 0).isEmpty() || !fluidAt(x, 3, z).isEmpty()
                || !fluidAt(-2 * x, 2, -2 * z).isEmpty() || !fluidAt(2 * x, 2, 2 * z).isEmpty()
                || fluidAt(-3 * x, 1, -3 * z).getOwnHeight() > 0.8 || fluidAt(3 * x, 1, 3 * z).getOwnHeight() > 0.8;
    }

    /** {@code Utils.getScaledFlowVector}: a direção da corrente vezes a altura da água. */
    private Vec3 flowAt(Vec3 offset) {
        BlockPos pos = this.worldPosition.offset(new Vec3i((int) offset.x, (int) offset.y, (int) offset.z));
        FluidState fluid = this.level.getFluidState(pos);
        return fluid.getFlow(this.level, pos).scale(fluid.getOwnHeight());
    }

    private Vec3 getOvershotTorque(boolean zAxis) {
        Vec3 torque = Vec3.ZERO;
        for (Vec3 position : zAxis ? OFFSETS_Z : OFFSETS_X) torque = torque.add(position.cross(flowAt(position)));
        return torque;
    }

    /** Só as onze primeiras casas do aro (o lado e o fundo); passando de 3,25, ganha um empurrão e × 1,35. */
    private Vec3 getBreastshotTorque(boolean zAxis) {
        Vec3 torque = Vec3.ZERO;
        List<Vec3> offsets = zAxis ? OFFSETS_Z : OFFSETS_X;
        for (int i = 0; i < 11; i++) torque = torque.add(offsets.get(i).cross(flowAt(offsets.get(i))));
        if (torque.length() < 3.25) return torque;
        return torque.add(zAxis ? 0.0 : (torque.x > 0.0 ? 2.9116 : -2.9116), 0.0, zAxis ? (torque.z > 0.0 ? 2.9116 : -2.9116) : 0.0).scale(1.35F);
    }

    /** Água parada (fonte) no aro freia: 2 + 0,1 × torque por casa, contra o giro; nunca mais que 90 % do torque. */
    private Vec3 getResistanceTorque(Vec3 torque, boolean zAxis) {
        Vec3 resistance = Vec3.ZERO;
        if (Math.abs(torque.length()) < 0.1F) return resistance;
        for (Vec3 position : zAxis ? OFFSETS_Z : OFFSETS_X) {
            BlockPos pos = this.worldPosition.offset(new Vec3i((int) position.x, (int) position.y, (int) position.z));
            FluidState fluid = this.level.getFluidState(pos);
            double r = fluid.isSourceOfType(fluid.getType()) ? 2.0 + 0.1 * torque.length() : 0.0;
            resistance = zAxis
                    ? resistance.add(0.0, 0.0, torque.z() > 0.0 ? -r : r)
                    : resistance.add(torque.x() > 0.0 ? -r : r, 0.0, 0.0);
        }
        return resistance.length() > torque.length() ? torque.scale(-0.9) : resistance;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.rotation = input.getDoubleOr("rotation", 0.0);
        this.speed = input.getDoubleOr("speed", 0.0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putDouble("rotation", this.rotation);
        output.putDouble("speed", this.speed);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }
}
