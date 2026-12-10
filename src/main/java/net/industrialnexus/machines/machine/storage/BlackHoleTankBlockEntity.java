package net.industrialnexus.machines.machine.storage;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.industrialnexus.machines.registry.IMComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * Tanque de buraco negro ({@code BlackHoleTankTile}): um fluido só, até 2.147.483.647 CL. Quebrado, o item leva o
 * fluido junto. Não usa energia.
 */
public class BlackHoleTankBlockEntity extends MachineBlockEntity {
    private final MachineTank tank;
    private long shownAmount = -1;

    public BlackHoleTankBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.BLACK_HOLE_TANK.get(), pos, state, 0);
        this.tank = addTank("tank", Integer.MAX_VALUE, DyeColor.CYAN, 18, 25, variant -> true, true, true);
    }

    @Override
    public void serverTick() {
        // igual à unidade: as etiquetas precisam do conteúdo no cliente
        if (this.level != null && this.level.getGameTime() % 5 == 0 && this.shownAmount != this.tank.amount) {
            this.shownAmount = this.tank.amount;
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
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
    protected int extraData(int index) {
        return switch (index) {
            case 0 -> this.tank.isResourceBlank() ? 0 : BuiltInRegistries.FLUID.getId(this.tank.variant.getFluid()) + 1;
            case 1 -> (int) Math.min(Integer.MAX_VALUE, this.tank.amountMb());
            default -> 0;
        };
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(44, 28, menu -> menu.extra(0) == 0 ? Component.translatable("gui.industrialnexus.black_hole.empty")
                : FluidVariantAttributes.getName(FluidVariant.of(BuiltInRegistries.FLUID.byId(menu.extra(0) - 1))));
        gui.text(44, 40, menu -> Component.translatable("gui.industrialnexus.black_hole.fluid_amount", String.format(Locale.ROOT, "%,d", menu.extra(1))));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!this.tank.isResourceBlank() && this.tank.amount > 0) {
            components.set(IMComponents.BLACK_HOLE_TANK.get(), new BlackHoleContents.StoredFluid(this.tank.variant, this.tank.amount));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        BlackHoleContents.StoredFluid stored = components.get(IMComponents.BLACK_HOLE_TANK.get());
        if (stored != null && !stored.variant().isBlank()) {
            this.tank.variant = stored.variant();
            this.tank.amount = Math.min(stored.amount(), this.tank.capacity());
        }
    }

    public MachineTank tank() {
        return this.tank;
    }
}
