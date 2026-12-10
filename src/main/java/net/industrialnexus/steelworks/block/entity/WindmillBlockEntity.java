package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.block.WindmillBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Moinho de vento ({@code WindmillBlockEntity}): a cada 128 tiques conta o ar livre num tronco de 9×9×7 à frente (cada
 * moinho no caminho tira 179 e conta como 20 blocos); com o disco das pás livre, gira mais com chuva, trovoada, no
 * mar e com velas. A rotação vai ao dínamo atrás. As contas são as do IE.
 */
public class WindmillBlockEntity extends BlockEntity {
    public static final int MAX_SAILS = 8;
    /** Rotação por tique que vira potência no dínamo ({@code getActualTurnSpeed() × 2400}). */
    private static final double POWER_PER_SPEED = 2400.0;

    public static @Nullable Consumer<WindmillBlockEntity> clientSound;

    private float rotation;
    private float turnSpeed;
    private int sails;

    public WindmillBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.WINDMILL.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(WindmillBlock.FACING);
    }

    public float rotation() {
        return this.rotation;
    }

    public float turnSpeed() {
        return this.turnSpeed;
    }

    public int sails() {
        return this.sails;
    }

    public boolean addSail() {
        if (this.sails >= MAX_SAILS) return false;
        this.sails++;
        sync();
        return true;
    }

    public void tickClient() {
        this.rotation = (float) ((this.rotation + getActualTurnSpeed()) % 1.0F);
        if (clientSound != null && this.turnSpeed > 0.0F) clientSound.accept(this);
    }

    /** Giro por tique, em fração de volta. */
    public double getActualTurnSpeed() {
        if (this.turnSpeed == 0.0F) return 0.0;
        double mod = 5.0E-5;
        if (!this.level.isRaining()) mod *= 0.75;
        if (!this.level.isThundering()) mod *= 0.66;
        // WindmillBiome: o oceano é o único bioma com modificador no IE (1,15)
        if (this.level.getBiome(this.worldPosition).is(BiomeTags.IS_OCEAN)) mod *= 1.15F;
        mod *= getSpeedModifier();
        return mod * this.turnSpeed;
    }

    public void tickServer() {
        if (this.level.getGameTime() % 128L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 127)) {
            float old = this.turnSpeed;
            this.turnSpeed = computeTurnSpeed();
            if (old != this.turnSpeed) sync();
        }
        if (this.turnSpeed != 0.0F) {
            DynamoBlockEntity dynamo = DynamoBlockEntity.acceptor(this.level, this.worldPosition, facing().getOpposite());
            if (dynamo != null) dynamo.inputRotation(Math.abs(getActualTurnSpeed() * POWER_PER_SPEED));
        }
    }

    /** Recontar já (o IE espera até 128 tiques). */
    public void recompute() {
        this.turnSpeed = computeTurnSpeed();
        sync();
    }

    protected float getSpeedModifier() {
        return 0.5F + this.sails * 0.125F;
    }

    /** O raio do disco das pás em cada altura: 4, 4, 3, 2, 1 do meio para as pontas. */
    private static int radius(int hh) {
        int a = Math.abs(hh);
        return a == 4 ? 1 : a == 3 ? 2 : a == 2 ? 3 : 4;
    }

    public float computeTurnSpeed() {
        Direction facing = facing();
        if (facing.getAxis() == Direction.Axis.Y) return 0.0F;
        for (int hh = -4; hh <= 4; hh++) {
            int r = radius(hh);
            for (int ww = -r; ww <= r; ww++) {
                if ((hh != 0 || ww != 0) && !this.level.isEmptyBlock(this.worldPosition.relative(facing.getClockWise(), ww).above(hh))) return 0.0F;
            }
        }
        float turnSpeed = 0.0F;
        int blocked = 0;
        for (int hh = -4; hh <= 4; hh++) {
            int r = radius(hh);
            for (int ww = -r; ww <= r; ww++) {
                for (int dd = 1; dd < 8; dd++) {
                    BlockPos pos = this.worldPosition.above(hh).relative(facing, dd).relative(facing.getClockWise(), ww);
                    if (!this.level.isLoaded(pos) || this.level.isEmptyBlock(pos)) {
                        turnSpeed++;
                    } else if (this.level.getBlockEntity(pos) instanceof WindmillBlockEntity) {
                        blocked += 20;
                        turnSpeed -= 179.0F;
                    } else {
                        blocked++;
                    }
                }
            }
            if (blocked > 100) return 0.0F;
        }
        return turnSpeed;
    }

    private void sync() {
        setChanged();
        if (this.level != null) {
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.sails = input.getIntOr("sails", 0);
        this.rotation = input.getFloatOr("rotation", 0.0F);
        this.turnSpeed = input.getFloatOr("turnSpeed", 0.0F);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("sails", this.sails);
        output.putFloat("rotation", this.rotation);
        output.putFloat("turnSpeed", this.turnSpeed);
    }

    /** {@code WindmillLootFunction} e {@code onBEPlaced}: o item leva as velas e as devolve ao ser posto. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.sails > 0) components.set(SWComponents.WINDMILL_SAILS.get(), this.sails);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Integer blades = components.get(SWComponents.WINDMILL_SAILS.get());
        if (blades != null) this.sails = Math.clamp(blades, 0, MAX_SAILS);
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
