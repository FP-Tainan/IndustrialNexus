package net.industrialnexus.steelworks.block.entity;

import java.util.function.Consumer;

import net.industrialnexus.steelworks.block.StructuralArmBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * O lugar de um braço estrutural na rampa ({@code StructuralArmBlockEntity} do IE): o comprimento da rampa toda e a
 * posição deste braço nela, de 0 (o pé) a comprimento − 1 (o topo, para a frente). Quando um vizinho da frente ou das
 * costas aparece ou some, a conta do IE junta as duas rampas numa, ou parte a rampa em duas, e acerta os outros braços.
 */
public class StructuralArmBlockEntity extends BlockEntity {
    private int totalLength = 1;
    private int slopePosition = 0;

    public StructuralArmBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.STRUCTURAL_ARM.get(), pos, state);
    }

    public int length() {
        return this.totalLength;
    }

    public int position() {
        return this.slopePosition;
    }

    public Direction facing() {
        return getBlockState().getValue(StructuralArmBlock.FACING);
    }

    public boolean ceiling() {
        return getBlockState().getValue(StructuralArmBlock.CEILING);
    }

    /** A frente e as costas, como o {@code onNeighborBlockChange} do IE faria para cada uma. */
    public void neighborsChanged() {
        neighborChanged(true);
        neighborChanged(false);
    }

    private boolean sameRamp(StructuralArmBlockEntity other) {
        return other.facing() == facing() && other.ceiling() == ceiling() && other.getBlockState().getBlock() == getBlockState().getBlock();
    }

    private void neighborChanged(boolean positive) {
        if (this.level == null) return;
        BlockPos otherPos = this.worldPosition.relative(facing(), positive ? 1 : -1);
        StructuralArmBlockEntity slope = null;
        if (this.level.getBlockEntity(otherPos) instanceof StructuralArmBlockEntity tmp && sameRamp(tmp)) slope = tmp;
        boolean atEnd = isAtEnd(positive);
        if (atEnd == (slope == null)) return;
        if (slope == null) {
            // o vizinho saiu: o que fica além dele vira outra rampa
            int toEnd = blocksToEnd(positive);
            forEachSlopeBlockBeyond(positive, false, true, other -> {
                other.totalLength = toEnd - 1;
                if (positive) other.slopePosition = other.slopePosition - (this.slopePosition + 2);
                sync(other);
            });
            forEachSlopeBlockBeyond(!positive, true, true, other -> {
                other.totalLength = this.totalLength - toEnd;
                if (!positive) other.slopePosition = other.slopePosition - this.slopePosition;
                sync(other);
            });
        } else {
            // chegou uma rampa: as duas viram uma
            int oldLength = this.totalLength;
            if (!positive) this.slopePosition = this.slopePosition + slope.totalLength;
            this.totalLength = this.totalLength + slope.totalLength;
            forEachSlopeBlockBeyond(positive, false, false, other -> {
                other.totalLength = this.totalLength;
                if (positive) other.slopePosition += oldLength;
                sync(other);
            });
            forEachSlopeBlockBeyond(!positive, false, false, other -> {
                other.totalLength = this.totalLength;
                if (!positive) other.slopePosition = other.slopePosition + (this.totalLength - oldLength);
                sync(other);
            });
        }
        sync(this);
    }

    private boolean isAtEnd(boolean positive) {
        return positive ? this.slopePosition == this.totalLength - 1 : this.slopePosition == 0;
    }

    private int blocksToEnd(boolean positive) {
        return positive ? this.totalLength - this.slopePosition - 1 : this.slopePosition;
    }

    private void forEachSlopeBlockBeyond(boolean positive, boolean includeThis, boolean removing, Consumer<StructuralArmBlockEntity> out) {
        if (positive) {
            for (int i = 1; i < this.totalLength - this.slopePosition; i++) acceptIfValid(i, removing, out);
        } else {
            for (int i = -1; i >= -this.slopePosition; i--) acceptIfValid(i, removing, out);
        }
        if (includeThis) out.accept(this);
    }

    private void acceptIfValid(int offsetToHere, boolean removing, Consumer<StructuralArmBlockEntity> out) {
        BlockPos posI = this.worldPosition.relative(facing(), offsetToHere);
        if (this.level.getBlockEntity(posI) instanceof StructuralArmBlockEntity slope) {
            int offsetAtPos = this.slopePosition + offsetToHere;
            if ((!removing || slope.totalLength == this.totalLength && slope.slopePosition == offsetAtPos) && sameRamp(slope)) out.accept(slope);
        }
    }

    /** Guarda e manda ao cliente ({@code updateNoNeighbours}). */
    private static void sync(StructuralArmBlockEntity arm) {
        arm.setChanged();
        if (arm.level != null) arm.level.sendBlockUpdated(arm.worldPosition, arm.getBlockState(), arm.getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("totalLength", this.totalLength);
        output.putInt("slopePosition", this.slopePosition);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.totalLength = Math.max(1, input.getIntOr("totalLength", 1));
        this.slopePosition = Math.clamp(input.getIntOr("slopePosition", 0), 0, this.totalLength - 1);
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
