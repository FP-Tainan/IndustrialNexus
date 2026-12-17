package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.network.NetworkFluidStorage;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Barramento de fluido: a cada passo move até um balde entre o tanque à frente e os discos de fluidos da rede. As
 * amostras são recipientes cheios (um balde de água vale "água"). O de importação com filtro vazio puxa qualquer
 * fluido; o de exportação só manda os fluidos das amostras.
 */
public class FluidBusBlockEntity extends BusBlockEntity {
    public static final long PER_STEP_FLUID = FluidConstants.BUCKET;

    private final boolean importing;

    public FluidBusBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, boolean importing) {
        super(type, pos, state, importing ? DyeColor.LIGHT_BLUE : DyeColor.YELLOW,
                importing ? "gui.industrialnexus.fluid_import_bus.filter" : "gui.industrialnexus.fluid_export_bus.filter", true);
        this.importing = importing;
    }

    /** Velocidade, redstone e capacidade; o difuso não tem o que fazer com fluido. */
    @Override
    public boolean acceptsAddon(net.industrialnexus.machines.item.AddonItem.Type type) {
        return type == net.industrialnexus.machines.item.AddonItem.Type.SPEED || type == net.industrialnexus.machines.item.AddonItem.Type.REDSTONE_CONTROL || type == net.industrialnexus.machines.item.AddonItem.Type.FILTER_CAPACITY;
    }

    /** Os fluidos dos recipientes de amostra. */
    public List<FluidVariant> fluidFilters() {
        List<FluidVariant> fluids = new ArrayList<>();
        for (int slot = 0, active = activeFilters(); slot < active; slot++) {
            ItemStack stack = this.filter.getItem(slot);
            if (stack.isEmpty()) continue;
            Storage<FluidVariant> held = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
            FluidVariant fluid = held == null ? null : StorageUtil.findStoredResource(held);
            if (fluid != null && !fluid.isBlank() && !fluids.contains(fluid)) fluids.add(fluid);
        }
        return fluids;
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel serverLevel) || (serverLevel.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) return;
        StorageNetwork network = StorageNetworks.find(serverLevel, this.worldPosition);
        if (network == null || !network.online() || network.fluidDisks().isEmpty() || !redstoneAllows()) return;
        Direction facing = getBlockState().getValue(BusBlock.FACING);
        Storage<FluidVariant> target = FluidStorage.SIDED.find(serverLevel, this.worldPosition.relative(facing), facing.getOpposite());
        if (target == null || target instanceof NetworkFluidStorage) return;
        List<FluidVariant> filters = fluidFilters();
        if (!this.importing && filters.isEmpty()) return;
        NetworkFluidStorage stored = new NetworkFluidStorage(serverLevel, this.worldPosition);
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = this.importing
                    ? StorageUtil.move(target, stored, fluid -> filters.isEmpty() || filters.contains(fluid), PER_STEP_FLUID * speedFactor(), transaction)
                    : StorageUtil.move(stored, target, filters::contains, PER_STEP_FLUID * speedFactor(), transaction);
            if (moved > 0) transaction.commit();
        }
    }

    @Override
    protected void step(StorageNetwork network, Storage<ItemVariant> target) {
    }
}
