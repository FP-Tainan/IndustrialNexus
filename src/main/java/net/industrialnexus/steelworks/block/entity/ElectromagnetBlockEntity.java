package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.ElectromagnetBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * O eletroímã ({@code ElectromagnetBlockEntity} do IE): com energia e sem sinal de redstone (ou com sinal, invertido pela
 * chave de fenda), gasta 32 Flux por tique e puxa os itens soltos numa caixa de 13 × 13 × 7 à sua frente para a casa
 * da frente. Item puxado leva a marca do ímã e não atende outro; o que chega a um bloco da frente descansa 40 tiques.
 * A energia entra por todos os lados menos a frente, na tensão baixa (1 Flux = 100 CW·tique).
 */
public class ElectromagnetBlockEntity extends BlockEntity {
    public static final long CAPACITY = Voltages.energy(32_000);
    /** {@code MAGNET_CONSUMPTION}: 32 Flux por tique. */
    public static final long CONSUMPTION = Voltages.energy(32);
    private static final int RADIUS = 6;
    private static final SoundEvent SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("electromagnet"));
    /** {@code immersiveengineering:magnet_source}: o ímã que puxou o item (a posição, em texto). */
    public static final AttachmentType<String> MAGNET_SOURCE = AttachmentRegistry.createPersistent(Steelworks.id("magnet_source"), Codec.STRING);
    /** {@code immersiveengineering:magnet_last_pulled}: o tique do item em que ele chegou ao ímã. */
    public static final AttachmentType<Integer> MAGNET_LAST_PULLED = AttachmentRegistry.createPersistent(Steelworks.id("magnet_last_pulled"), Codec.INT);

    private final Input input = new Input();
    private long stored;
    private boolean redstoneInverted;

    public ElectromagnetBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ELECTROMAGNET.get(), pos, state);
    }

    /** Toca as marcas, para registrá-las na carga do mod. */
    public static void registerAttachments() {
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

    public boolean toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
        return this.redstoneInverted;
    }

    private Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(ElectromagnetBlock.FACING) ? state.getValue(ElectromagnetBlock.FACING) : Direction.NORTH;
    }

    public void serverTick() {
        Level level = this.level;
        if (level == null) return;
        // extractEnergy(32): com menos de 32 guardados leva o resto e não puxa nada, como no IE
        if (level.hasNeighborSignal(this.worldPosition) != this.redstoneInverted) return;
        long taken = Math.min(CONSUMPTION, this.stored);
        if (taken > 0) {
            this.stored -= taken;
            setChanged();
        }
        if (taken < CONSUMPTION) return;
        Direction facing = facing();
        Vec3 source = Vec3.atCenterOf(this.worldPosition.relative(facing)).add(0.0, 0.25, 0.0);
        BlockPos bottomClose, topFar;
        if (facing.getAxis() != Direction.Axis.Y) {
            bottomClose = this.worldPosition.relative(facing.getCounterClockWise(), RADIUS).below(RADIUS);
            topFar = this.worldPosition.relative(facing, RADIUS).relative(facing.getClockWise(), RADIUS).above(RADIUS);
        } else {
            bottomClose = this.worldPosition.offset(-RADIUS, 0, -RADIUS);
            topFar = this.worldPosition.offset(RADIUS, 0, RADIUS).relative(facing, RADIUS);
        }
        AABB area = new AABB(Vec3.atCenterOf(bottomClose), Vec3.atCenterOf(topFar));
        String name = this.worldPosition.toShortString();
        for (ItemEntity item : attract(level, area, 0.75, source, Vec3.ZERO, name)) {
            if (item.distanceToSqr(source) <= 1.0) item.setAttached(MAGNET_LAST_PULLED, item.tickCount);
        }
    }

    /** {@code MAGNET_SOURCE_PREDICATE}: sem espera para apanhar, fora do descanso e sem marca de outro ímã. */
    public static boolean pullable(ItemEntity item, String sourceName) {
        if (item.hasPickUpDelay()) return false;
        int last = item.getAttachedOrElse(MAGNET_LAST_PULLED, 0);
        if (last > 0 && item.tickCount - last < 40) return false;
        String source = item.getAttachedOrElse(MAGNET_SOURCE, "");
        return source.isEmpty() || source.equals(sourceName);
    }

    /**
     * {@code performMagnetAttraction}: cada item mais longe que {@code minimumDistance} vai na direção da fonte a 0,2 da
     * distância por tique. Só a parte positiva da distância é limitada a 1 bloco, como no IE: do lado negativo o item
     * vem mais depressa.
     */
    public static List<ItemEntity> attract(Level level, AABB area, double minimumDistance, Vec3 source, Vec3 sourceMovement, String sourceName) {
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, area, item -> pullable(item, sourceName));
        for (ItemEntity item : items) {
            Vec3 dist = source.subtract(item.position());
            if (dist.length() <= minimumDistance) continue;
            if (!item.hasAttached(MAGNET_SOURCE)) {
                item.playSound(SOUND, (float) (0.125 + level.getRandom().nextDouble() * 0.25), 1.0F);
                item.setAttached(MAGNET_SOURCE, sourceName);
            }
            Vec3 required = new Vec3(Math.min(dist.x, 1.0), Math.min(dist.y, 1.0), Math.min(dist.z, 1.0)).subtract(sourceMovement);
            item.setDeltaMovement(required.scale(0.2));
        }
        return items;
    }

    /** A energia entra por todos os lados menos a frente. */
    public @Nullable EnergyNode node(@Nullable Direction side) {
        return side == facing() ? null : this.input;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("redstoneInverted", this.redstoneInverted);
        output.putLong("Energy", this.stored);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.redstoneInverted = input.getBooleanOr("redstoneInverted", false);
        this.stored = input.getLongOr("Energy", 0L);
    }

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
