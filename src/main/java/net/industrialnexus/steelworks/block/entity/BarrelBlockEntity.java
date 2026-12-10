package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.ic2.registry.IC2Components;
import net.industrialnexus.steelworks.block.BarrelBlock;
import net.industrialnexus.steelworks.block.CapacitorBlock.SideConfig;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/** O tanque do barril e o que cada lado deixa passar ({@code WoodenBarrelBlockEntity.SidedFluidHandler}). */
public class BarrelBlockEntity extends BlockEntity {
    public static final long CAPACITY = 12 * FluidConstants.BUCKET;
    /** {@code IGNITION_TEMPERATURE}: daqui para cima, a madeira não segura. */
    public static final int IGNITION_TEMPERATURE = 573;
    private int comparator = -1;
    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return CAPACITY;
        }

        @Override
        protected boolean canInsert(FluidVariant variant) {
            return valid(variant);
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final Map<Direction, Storage<FluidVariant>> sided = new EnumMap<>(Direction.class);

    public BarrelBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BARREL.get(), pos, state);
        for (Direction side : new Direction[]{Direction.UP, Direction.DOWN}) {
            this.sided.put(side, new FilteringStorage<>(this.tank) {
                @Override
                protected boolean canInsert(FluidVariant resource) {
                    return BarrelBlock.config(getBlockState(), side) == SideConfig.INPUT;
                }

                @Override
                protected boolean canExtract(FluidVariant resource) {
                    return BarrelBlock.config(getBlockState(), side) == SideConfig.OUTPUT;
                }
            });
        }
    }

    private boolean metal() {
        return getBlockState().getBlock() instanceof BarrelBlock barrel && barrel.metal();
    }

    /** Por que o barril de madeira recusa {@code variant} ({@code no_gas} ou {@code too_hot}), ou nada. */
    public static @Nullable String woodenProblem(FluidVariant variant) {
        if (variant.isBlank()) return null;
        if (FluidVariantAttributes.isLighterThanAir(variant)) return "no_gas";
        if (FluidVariantAttributes.getTemperature(variant) >= IGNITION_TEMPERATURE) return "too_hot";
        return null;
    }

    private boolean valid(FluidVariant variant) {
        return !variant.isBlank() && (metal() || woodenProblem(variant) == null);
    }

    /** O que se vê por {@code side}: cima e baixo conforme a configuração, sem lado tudo, pelos lados nada. */
    public @Nullable Storage<FluidVariant> storage(@Nullable Direction side) {
        if (side == null) return this.tank;
        return this.sided.get(side);
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    public void setFluid(FluidVariant variant, long amount) {
        this.tank.variant = amount <= 0 ? FluidVariant.blank() : variant;
        this.tank.amount = Math.clamp(amount, 0, CAPACITY);
        setChanged();
    }

    public int comparator() {
        return (int) (15.0F * ((float) this.tank.amount / CAPACITY));
    }

    /**
     * {@code tickServer}: pelos lados de saída (cima ou baixo), até um balde por tique para quem está encostado. O de
     * metal para com sinal de redstone.
     */
    public void serverTick() {
        if (this.level == null) return;
        if (!(metal() && this.level.hasNeighborSignal(this.worldPosition)) && this.tank.amount > 0) {
            for (Direction side : new Direction[]{Direction.UP, Direction.DOWN}) {
                if (BarrelBlock.config(getBlockState(), side) != SideConfig.OUTPUT) continue;
                Storage<FluidVariant> target = FluidStorage.SIDED.find(this.level, this.worldPosition.relative(side), side.getOpposite());
                if (target == null) continue;
                StorageUtil.move(this.tank, target, variant -> true, FluidConstants.BUCKET, null);
            }
        }
        int now = comparator();
        if (now != this.comparator) {
            this.comparator = now;
            this.level.updateNeighbourForOutputSignal(this.worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (this.tank.amount > 0) components.set(IC2Components.STORED_FLUID.get(), new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        StoredFluid fluid = components.get(IC2Components.STORED_FLUID.get());
        if (fluid != null) setFluid(fluid.variant(), fluid.amount());
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.tank.amount > 0) output.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        StoredFluid fluid = input.read("Fluid", StoredFluid.CODEC).orElse(null);
        if (fluid == null) setFluid(FluidVariant.blank(), 0);
        else setFluid(fluid.variant(), fluid.amount());
    }
}
