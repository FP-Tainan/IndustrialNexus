package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.TurntableBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Mesa giratória ({@code TurntableBlockEntity} do IE): cada um dos quatro lados em volta do eixo tem o seu giro (90° num
 * sentido, 180° ou 90° no outro). Quando um lado passa a receber redstone, o bloco encostado na frente gira o tanto
 * daquele lado, sempre em volta do eixo vertical, como no IE. O martelo, agachado, troca o giro do lado clicado.
 */
public class TurntableBlockEntity extends BlockEntity {
    /** {@code rotationDirectionIndexMap}. */
    private static final int[] INDEX_MAP = {0, 2, 1, 3, 1};

    private final Rotation[] rotations = {Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_90, Rotation.CLOCKWISE_90};
    private final boolean[] redstone = new boolean[4];

    public TurntableBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.TURNTABLE.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(TurntableBlock.FACING);
    }

    /** {@code getRotationFromSide}: o giro de {@code side}; pela frente e por trás, nenhum. */
    public Rotation rotation(Direction side) {
        Direction facing = facing();
        return side.getAxis() == facing.getAxis() ? Rotation.NONE : this.rotations[index(side, facing)];
    }

    /** {@code onNeighborBlockChange}: um lado que passa a receber sinal gira o bloco da frente. */
    public void neighborChanged() {
        if (this.level == null || this.level.isClientSide()) return;
        Direction facing = facing();
        for (Direction side : Direction.values()) {
            if (side.getAxis() == facing.getAxis()) continue;
            boolean powered = this.level.hasSignal(this.worldPosition.relative(side), side);
            int index = index(side, facing);
            if (powered == this.redstone[index]) continue;
            this.redstone[index] = powered;
            setChanged();
            if (powered) rotateBlock(this.level, this.worldPosition.relative(facing), this.rotations[index]);
        }
    }

    /** {@code hammerUseSide}, agachado: o giro do lado clicado passa ao seguinte (90°, 180°, -90°). */
    public boolean cycle(Direction side) {
        Direction facing = facing();
        if (side.getAxis() == facing.getAxis()) return false;
        int index = index(side, facing);
        this.rotations[index] = fromInt(toInt(this.rotations[index]) % 3 + 1);
        changed();
        return true;
    }

    /** {@code verticalTransitionRotationMap}: ao passar de deitada a de pé (ou o contrário), os lados trocam de lugar. */
    public void facingChanged(Direction oldFacing, Direction newFacing) {
        boolean toVertical = newFacing.getAxis() == Direction.Axis.Y;
        if ((oldFacing.getAxis() == Direction.Axis.Y) == toVertical) return;
        Direction horizontal = toVertical ? oldFacing : newFacing;
        int offset;
        if (horizontal.getAxis() == Direction.Axis.Z) {
            offset = newFacing.getAxisDirection() == oldFacing.getAxisDirection() ? 2 : 0;
        } else {
            offset = (horizontal.getAxisDirection() == Direction.AxisDirection.POSITIVE) == toVertical ? 3 : 1;
        }
        Rotation[] oldRotations = this.rotations.clone();
        boolean[] oldRedstone = this.redstone.clone();
        for (int i = 0; i < 4; i++) {
            int source = Math.floorMod(i + offset, 4);
            this.rotations[i] = oldRotations[source];
            this.redstone[i] = oldRedstone[source];
        }
        changed();
    }

    private void changed() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    /** {@code getRotationDirectionIndexFromFacing}. */
    private static int index(Direction side, Direction facing) {
        int index = side.get3DDataValue();
        if (facing.get3DDataValue() < index) index -= 2;
        if (index >= 2 && (facing.getAxisDirection() == Direction.AxisDirection.POSITIVE) != (facing.getAxis() == Direction.Axis.Z)) index++;
        return INDEX_MAP[index];
    }

    private static Rotation fromInt(int value) {
        return switch (value) {
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.CLOCKWISE_90;
        };
    }

    private static int toInt(Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_180 -> 2;
            case COUNTERCLOCKWISE_90 -> 3;
            default -> 1;
        };
    }

    /**
     * {@code RotationUtil.rotateBlock}: gira o bloco em {@code pos} (o baú duplo não gira); depois, se o bloco girado não
     * cabe mais com os vizinhos (e sumiria), volta atrás, e os vizinhos se ajeitam ao novo estado.
     */
    public static boolean rotateBlock(Level level, BlockPos pos, Rotation rotation) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.CHEST) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) return false;
        BlockState rotated = state.rotate(rotation);
        if (rotated == state) return false;
        level.setBlockAndUpdate(pos, rotated);
        for (Direction side : Direction.values()) {
            BlockPos otherPos = pos.relative(side);
            BlockState next = rotated.updateShape(level, level, pos, side, otherPos, level.getBlockState(otherPos), level.getRandom());
            if (next == rotated) continue;
            if (next.isAir()) {
                level.setBlockAndUpdate(pos, state);
                return false;
            }
            level.setBlockAndUpdate(pos, next);
            rotated = next;
        }
        for (Direction side : Direction.values()) {
            BlockPos otherPos = pos.relative(side);
            BlockState other = level.getBlockState(otherPos);
            BlockState next = other.updateShape(level, level, otherPos, side.getOpposite(), pos, rotated, level.getRandom());
            if (next != other) level.setBlockAndUpdate(otherPos, next);
        }
        return true;
    }

    // ── salvar e mandar ao cliente (as setas da mira precisam do giro de cada lado) ─────────────

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        byte map = 0, powered = 0;
        for (int i = 0; i < 4; i++) {
            map += (byte) (toInt(this.rotations[i]) << 2 * i);
            if (this.redstone[i]) powered += (byte) (1 << i);
        }
        output.putByte("redstone", powered);
        output.putByte("rotationMapping", map);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        byte powered = input.getByteOr("redstone", (byte) 0);
        byte map = input.getByteOr("rotationMapping", (byte) 0);
        for (int i = 0; i < 4; i++) {
            this.rotations[i] = fromInt(map >> 2 * i & 3);
            this.redstone[i] = (powered & 1 << i) != 0;
        }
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
