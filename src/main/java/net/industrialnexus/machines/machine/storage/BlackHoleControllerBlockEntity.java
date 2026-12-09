package net.industrialnexus.machines.machine.storage;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMComponents;
import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Controlador de buraco negro v2 ({@code BlackHoleControllerTileReworked}): guarda até 12 unidades e tanques de buraco
 * negro em forma de item e mostra o conteúdo deles aos canos como um armazenamento só, de qualquer lado. Não precisa de
 * alcance nem de ligação no mundo. Não usa energia.
 */
public class BlackHoleControllerBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 12;
    private static final long FLUID_CAPACITY = BlackHoleContents.CAPACITY * (FluidConstants.BUCKET / 1000);

    private final MachineInventory units;

    public BlackHoleControllerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLACK_HOLE_CONTROLLER.get(), pos, state, 0);
        this.units = addInventory("units", SLOTS, DyeColor.YELLOW, 60, 22, 4,
                stack -> stack.is(IMItems.BLACK_HOLE_UNIT.get()) || stack.is(IMItems.BLACK_HOLE_TANK.get()), true).setSlotLimit(1);
    }

    @Override
    public void serverTick() {
    }

    @Override
    public Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        List<Storage<ItemVariant>> parts = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (this.units.getItem(slot).is(IMItems.BLACK_HOLE_UNIT.get())) parts.add(new UnitSlot(slot));
        }
        return new CombinedStorage<>(parts);
    }

    @Override
    public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
        List<Storage<FluidVariant>> parts = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (this.units.getItem(slot).is(IMItems.BLACK_HOLE_TANK.get())) parts.add(new TankSlot(slot));
        }
        return new CombinedStorage<>(parts);
    }

    public MachineInventory units() {
        return this.units;
    }

    /** Uma unidade guardada: lê o componente do item e grava de volta quando a transação fecha. */
    private final class UnitSlot extends SingleVariantStorage<ItemVariant> {
        private final int slot;

        private UnitSlot(int slot) {
            this.slot = slot;
            BlackHoleContents.StoredItems stored = BlackHoleControllerBlockEntity.this.units.getItem(slot).get(IMComponents.BLACK_HOLE_UNIT.get());
            if (stored != null) {
                this.variant = stored.variant();
                this.amount = stored.amount();
            }
        }

        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant variant) {
            return BlackHoleContents.CAPACITY;
        }

        @Override
        protected void onFinalCommit() {
            ItemStack holder = BlackHoleControllerBlockEntity.this.units.getItem(this.slot);
            if (!holder.is(IMItems.BLACK_HOLE_UNIT.get())) return;
            if (this.amount <= 0 || this.variant.isBlank()) holder.remove(IMComponents.BLACK_HOLE_UNIT.get());
            else holder.set(IMComponents.BLACK_HOLE_UNIT.get(), new BlackHoleContents.StoredItems(this.variant, this.amount));
            BlackHoleControllerBlockEntity.this.units.container().setChanged();
        }
    }

    /** Um tanque guardado, do mesmo jeito. */
    private final class TankSlot extends SingleVariantStorage<FluidVariant> {
        private final int slot;

        private TankSlot(int slot) {
            this.slot = slot;
            BlackHoleContents.StoredFluid stored = BlackHoleControllerBlockEntity.this.units.getItem(slot).get(IMComponents.BLACK_HOLE_TANK.get());
            if (stored != null) {
                this.variant = stored.variant();
                this.amount = stored.amount();
            }
        }

        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return FLUID_CAPACITY;
        }

        @Override
        protected void onFinalCommit() {
            ItemStack holder = BlackHoleControllerBlockEntity.this.units.getItem(this.slot);
            if (!holder.is(IMItems.BLACK_HOLE_TANK.get())) return;
            if (this.amount <= 0 || this.variant.isBlank()) holder.remove(IMComponents.BLACK_HOLE_TANK.get());
            else holder.set(IMComponents.BLACK_HOLE_TANK.get(), new BlackHoleContents.StoredFluid(this.variant, this.amount));
            BlackHoleControllerBlockEntity.this.units.container().setChanged();
        }
    }
}
