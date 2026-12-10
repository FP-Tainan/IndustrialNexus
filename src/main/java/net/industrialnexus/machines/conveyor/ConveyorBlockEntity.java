package net.industrialnexus.machines.conveyor;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.storage.BlackHoleContents;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Estado da esteira ({@code TileEntityConveyor}): cor, se está grudenta, tanque de 250 CL que escorre para a esteira da
 * frente, os upgrades de cada lado e a lista de entidades que um upgrade está movendo (o empurrão normal ignora).
 */
public class ConveyorBlockEntity extends BlockEntity {
    public static final long TANK_CAPACITY = 250 * MachineTank.MB;
    public static final double SPEED = 0.2;
    private static final int WHITE = net.minecraft.util.CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.WHITE) & 0xFFFFFF;

    private final SingleFluidStorage tank = new SingleFluidStorage() {
        @Override
        protected long getCapacity(FluidVariant variant) {
            return TANK_CAPACITY;
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final Map<Direction, ConveyorUpgrade> upgrades = new EnumMap<>(Direction.class);
    private final Set<Integer> entityFilter = new HashSet<>();
    private int color = WHITE;
    private boolean sticky;
    private int lastPower;

    public ConveyorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.CONVEYOR.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(ConveyorBlock.FACING);
    }

    public ConveyorType type() {
        return getBlockState().getValue(ConveyorBlock.TYPE);
    }

    public boolean fast() {
        return getBlockState().getValue(ConveyorBlock.FAST);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        // rampas não seguram upgrades
        if (state.getValue(ConveyorBlock.TYPE).isVertical()) {
            if (!level.isClientSide() && !this.upgrades.isEmpty()) {
                for (Direction side : List.copyOf(this.upgrades.keySet())) removeUpgrade(side, true);
            }
            return;
        }
        for (ConveyorUpgrade upgrade : List.copyOf(this.upgrades.values())) upgrade.tick(level);
        if (level.isClientSide()) return;
        if (level.getGameTime() % 10 == 0) updateRamp(level, pos, state);
        int power = redstonePower();
        if (power != this.lastPower) {
            this.lastPower = power;
            notifyRedstone();
        }
        if (this.tank.amount > 0 && level.getGameTime() % 3 == 0) flowForward(level, pos, state);
    }

    /** Vira rampa (ou volta a ser plana) conforme as esteiras vizinhas, como um trilho que se ajusta sozinho. */
    private void updateRamp(Level level, BlockPos pos, BlockState state) {
        if (!this.upgrades.isEmpty()) return;
        ConveyorType type = ConveyorBlock.computeType(level, pos, state.getValue(ConveyorBlock.FACING), ConveyorType.FLAT);
        if (type != state.getValue(ConveyorBlock.TYPE)) level.setBlockAndUpdate(pos, state.setValue(ConveyorBlock.TYPE, type));
    }

    /** O fluido escorre para a esteira da frente, se ela for plana. */
    private void flowForward(Level level, BlockPos pos, BlockState state) {
        BlockPos next = pos.relative(state.getValue(ConveyorBlock.FACING));
        BlockState nextState = level.getBlockState(next);
        if (!(nextState.getBlock() instanceof ConveyorBlock) || nextState.getValue(ConveyorBlock.TYPE).isVertical()) return;
        if (!(level.getBlockEntity(next) instanceof ConveyorBlockEntity other)) return;
        long amount = Math.max(this.tank.amount - MachineTank.MB, MachineTank.MB);
        try (Transaction transaction = Transaction.openOuter()) {
            if (StorageUtil.move(this.tank, other.tank, variant -> true, amount, transaction) > 0) transaction.commit();
        }
    }

    public void handleEntity(Entity entity, BlockState state) {
        for (ConveyorUpgrade upgrade : List.copyOf(this.upgrades.values())) upgrade.handleEntity(entity);
        if (entity.isRemoved() || this.entityFilter.contains(entity.getId())) return;
        Direction facing = state.getValue(ConveyorBlock.FACING);
        ConveyorType type = state.getValue(ConveyorBlock.TYPE);
        ConveyorSides sides = state.getValue(ConveyorBlock.SIDES);
        boolean fast = state.getValue(ConveyorBlock.FAST);
        if (sides.curve() && type == ConveyorType.FLAT) {
            moveCurve(entity, this.worldPosition, facing, sides.inbound(facing), fast);
        } else {
            move(entity, facing, this.worldPosition, type, fast);
        }
        if (this.sticky && entity instanceof ItemEntity item) item.setPickUpDelay(5);
    }

    /** Empurrão da esteira ({@code MovementUtils.handleConveyorMovement}). */
    public static void move(Entity entity, Direction direction, BlockPos pos, ConveyorType type, boolean fast) {
        if (entity instanceof Player player && player.isShiftKeyDown()) return;
        boolean vertical = type.isVertical();
        if (!vertical && entity.getY() - pos.getY() > 0.3) return;
        double speed = fast ? SPEED * 2 : SPEED;
        double x = speed * direction.getStepX();
        double y = 0;
        double z = speed * direction.getStepZ();
        if (vertical) {
            y = type == ConveyorType.UP ? 0.258 : -0.05;
            entity.setOnGround(false);
        }
        // puxa para o meio da esteira
        if (direction.getAxis() == Direction.Axis.Z) {
            double offset = entity.getX() - pos.getX();
            if (offset < 0.45) x += 0.08;
            else if (offset > 0.55) x -= 0.08;
        } else {
            double offset = entity.getZ() - pos.getZ();
            if (offset < 0.45) z += 0.08;
            else if (offset > 0.55) z -= 0.08;
        }
        entity.setDeltaMovement(new Vec3(x, y != 0 ? y : entity.getDeltaMovement().y, z));
    }

    /**
     * Empurrão da curva: o item dá a volta em torno do canto de dentro (onde a entrada encontra a saída),
     * andando pela tangente do arco e sendo puxado de volta para o raio do meio da esteira.
     */
    public static void moveCurve(Entity entity, BlockPos pos, Direction facing, Direction inbound, boolean fast) {
        if (entity instanceof Player player && player.isShiftKeyDown()) return;
        if (entity.getY() - pos.getY() > 0.3) return;
        Direction from = inbound.getOpposite();
        double pivotX = 0.5 + 0.5 * (from.getStepX() + facing.getStepX());
        double pivotZ = 0.5 + 0.5 * (from.getStepZ() + facing.getStepZ());
        double radiusX = entity.getX() - pos.getX() - pivotX;
        double radiusZ = entity.getZ() - pos.getZ() - pivotZ;
        double radius = Math.sqrt(radiusX * radiusX + radiusZ * radiusZ);
        double speed = fast ? SPEED * 2 : SPEED;
        if (radius < 0.05) {
            move(entity, facing, pos, ConveyorType.FLAT, fast);
            return;
        }
        // tangente do arco, virada para o lado em que o item anda
        double tangentX = radiusZ / radius;
        double tangentZ = -radiusX / radius;
        double towards = tangentX * (inbound.getStepX() + facing.getStepX()) + tangentZ * (inbound.getStepZ() + facing.getStepZ());
        if (towards < 0) {
            tangentX = -tangentX;
            tangentZ = -tangentZ;
        }
        // volta para o meio da curva (raio de meio bloco)
        double pull = Math.clamp((0.5 - radius) * 0.3, -0.08, 0.08);
        double x = speed * tangentX + pull * radiusX / radius;
        double z = speed * tangentZ + pull * radiusZ / radius;
        entity.setDeltaMovement(new Vec3(x, entity.getDeltaMovement().y, z));
    }

    // ── upgrades ──────────────────────────────────────────────────────────
    public boolean hasUpgrades() {
        return !this.upgrades.isEmpty();
    }

    public boolean hasUpgrade(Direction side) {
        return this.upgrades.containsKey(side);
    }

    public @Nullable ConveyorUpgrade upgrade(Direction side) {
        return this.upgrades.get(side);
    }

    public Collection<ConveyorUpgrade> upgrades() {
        return this.upgrades.values();
    }

    public boolean addUpgrade(ConveyorUpgradeType type, Direction side) {
        if (this.upgrades.containsKey(side) || type().isVertical()) return false;
        this.upgrades.put(side, type.factory.create(this, side));
        syncUpgrades();
        return true;
    }

    public void removeUpgrade(Direction side, boolean drop) {
        ConveyorUpgrade upgrade = this.upgrades.get(side);
        if (upgrade == null) return;
        if (drop && this.level != null && !this.level.isClientSide()) {
            BlockPos pos = this.worldPosition;
            for (ItemStack stack : upgrade.drops()) Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        }
        upgrade.onRemoved();
        this.upgrades.remove(side);
        syncUpgrades();
    }

    public void syncUpgrades() {
        sync();
    }

    public void notifyRedstone() {
        if (this.level == null) return;
        this.level.updateNeighborsAt(this.worldPosition, getBlockState().getBlock(), null);
        this.level.updateNeighborsAt(this.worldPosition.below(), getBlockState().getBlock(), null);
    }

    public int redstonePower() {
        int power = 0;
        for (ConveyorUpgrade upgrade : this.upgrades.values()) power = Math.max(power, upgrade.redstone());
        return power;
    }

    /** Entidades que a esteira não empurra (usado pelo upgrade divisor). */
    public Set<Integer> entityFilter() {
        return this.entityFilter;
    }

    public SingleFluidStorage tank() {
        return this.tank;
    }

    public int color() {
        return this.color;
    }

    public void setColor(int color) {
        this.color = color & 0xFFFFFF;
        sync();
    }

    public boolean sticky() {
        return this.sticky;
    }

    public void setSticky(boolean sticky) {
        this.sticky = sticky;
        sync();
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("color", this.color);
        output.putBoolean("sticky", this.sticky);
        if (!this.tank.isResourceBlank()) output.store("tank", BlackHoleContents.StoredFluid.CODEC, new BlackHoleContents.StoredFluid(this.tank.variant, this.tank.amount));
        List<ConveyorUpgrade.Data> data = new ArrayList<>();
        for (ConveyorUpgrade upgrade : this.upgrades.values()) data.add(upgrade.save());
        output.store("upgrades", ConveyorUpgrade.Data.CODEC.listOf(), data);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.color = input.getIntOr("color", WHITE);
        this.sticky = input.getBooleanOr("sticky", false);
        input.read("tank", BlackHoleContents.StoredFluid.CODEC).ifPresentOrElse(stored -> {
            this.tank.variant = stored.variant();
            this.tank.amount = Math.min(stored.amount(), TANK_CAPACITY);
        }, () -> {
            this.tank.variant = FluidVariant.blank();
            this.tank.amount = 0;
        });
        this.upgrades.clear();
        input.read("upgrades", ConveyorUpgrade.Data.CODEC.listOf()).ifPresent(list -> {
            for (ConveyorUpgrade.Data data : list) {
                ConveyorUpgradeType type = ConveyorUpgradeType.byId(data.type());
                if (type == null) continue;
                ConveyorUpgrade upgrade = type.factory.create(this, data.side());
                upgrade.load(data);
                this.upgrades.put(data.side(), upgrade);
            }
        });
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(DataComponents.DYED_COLOR, new DyedItemColor(this.color));
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        DyedItemColor dyed = components.get(DataComponents.DYED_COLOR);
        if (dyed != null) this.color = dyed.rgb() & 0xFFFFFF;
    }

    /** Plástico da esteira grudenta e os upgrades voltam ao quebrar (a cor e o pó luminoso vêm pela loot table). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null || this.level.isClientSide()) return;
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        if (this.sticky) Containers.dropItemStack(this.level, x, y, z, new ItemStack(IMItems.PLASTIC.get()));
        for (ConveyorUpgrade upgrade : this.upgrades.values()) {
            for (ItemStack stack : upgrade.drops()) Containers.dropItemStack(this.level, x, y, z, stack);
        }
    }
}
