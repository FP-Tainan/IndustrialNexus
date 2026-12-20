package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.disk.DiskInventory;
import net.industrialnexus.storage.disk.DiskItem;
import net.industrialnexus.storage.disk.FluidDiskInventory;
import net.industrialnexus.storage.disk.FluidDiskItem;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Map;

/**
 * Porta de E/S de Discos: passa o conteúdo entre um disco e a rede sem o disco fazer parte dela. No modo de esvaziar,
 * o que está no disco vai para a rede; no de encher, o que está na rede vai para o disco. Quando o serviço acaba, o
 * disco passa para as casas de saída, de onde canos podem tirar.
 */
public class DiskPortBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 6;
    public static final int INTERVAL = 10;
    /** Itens movidos por passo, somando todos os discos. */
    public static final long ITEMS_PER_STEP = 8_192;
    /** Gotas de fluido movidas por passo. */
    public static final long FLUID_PER_STEP = 64 * FluidConstants.BUCKET;

    private final MachineInventory input;
    private final MachineInventory output;
    private boolean fill;

    public DiskPortBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.DISK_PORT.get(), pos, state, 0);
        this.input = addInventory("input", SLOTS, DyeColor.BLUE, 18, 16, 2,
                stack -> stack.getItem() instanceof DiskItem || stack.getItem() instanceof FluidDiskItem, false).setSlotLimit(1);
        this.output = addInventory("output", SLOTS, DyeColor.ORANGE, 121, 16, 2, stack -> false, true);
    }

    public MachineInventory inputSlots() {
        return this.input;
    }

    public MachineInventory outputSlots() {
        return this.output;
    }

    /** Verdadeiro: enche o disco com o que a rede tem. Falso: esvazia o disco na rede. */
    public boolean filling() {
        return this.fill;
    }

    public void setFilling(boolean fill) {
        this.fill = fill;
        setChanged();
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/io_port.png", 176, 168);
        // o botão diz o modo de agora; apertar troca
        gui.button(0, 58, 53, 60, 14, menu -> Component.translatable(menu.extra(0) == 1
                ? "gui.industrialnexus.disk_io_port.filling" : "gui.industrialnexus.disk_io_port.emptying"));
    }

    @Override
    public boolean handleButton(int id, Player player) {
        if (id != 0) return false;
        setFilling(!this.fill);
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 && this.fill ? 1 : 0;
    }

    @Override
    public void serverTick() {
        if (this.level == null || (this.level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) return;
        if (this.input.isEmpty()) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.online()) return;
        long items = ITEMS_PER_STEP;
        long fluid = FLUID_PER_STEP;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.input.getItem(slot);
            boolean itemDisk = stack.getItem() instanceof DiskItem;
            if (!itemDisk && !(stack.getItem() instanceof FluidDiskItem)) continue;
            // acabou a cota do passo: este disco fica para o próximo
            if ((itemDisk ? items : fluid) <= 0) continue;
            boolean done;
            if (itemDisk) {
                DiskInventory disk = new DiskInventory(stack, this::setChanged);
                long moved = this.fill ? fillItems(network, disk, items) : emptyItems(network, disk, items);
                items -= moved;
                done = this.fill ? moved == 0 || disk.total() >= disk.capacity() : disk.total() == 0;
            } else {
                FluidDiskInventory disk = new FluidDiskInventory(stack, this::setChanged);
                long moved = this.fill ? fillFluids(network, disk, fluid) : emptyFluids(network, disk, fluid);
                fluid -= moved;
                done = this.fill ? moved == 0 : disk.fluids().isEmpty();
            }
            if (done) eject(slot);
        }
    }

    private static long emptyItems(StorageNetwork network, DiskInventory disk, long budget) {
        long left = budget;
        for (ItemVariant variant : new ArrayList<>(disk.items().keySet())) {
            if (left <= 0) break;
            long stored = network.insert(variant, Math.min(disk.amount(variant), left), false);
            if (stored > 0) left -= disk.extract(variant, stored, false);
        }
        return budget - left;
    }

    private static long fillItems(StorageNetwork network, DiskInventory disk, long budget) {
        long left = budget;
        for (Map.Entry<ItemVariant, Long> entry : network.contents().entrySet()) {
            if (left <= 0) break;
            long fits = disk.insert(entry.getKey(), Math.min(entry.getValue(), left), true);
            if (fits <= 0) continue;
            long got = network.extract(entry.getKey(), fits, false);
            if (got > 0) left -= disk.insert(entry.getKey(), got, false);
        }
        return budget - left;
    }

    private static long emptyFluids(StorageNetwork network, FluidDiskInventory disk, long budget) {
        long left = budget;
        for (FluidVariant variant : new ArrayList<>(disk.fluids().keySet())) {
            if (left <= 0) break;
            long stored = network.insertFluid(variant, Math.min(disk.amount(variant), left), false);
            if (stored > 0) left -= disk.extract(variant, stored, false);
        }
        return budget - left;
    }

    private static long fillFluids(StorageNetwork network, FluidDiskInventory disk, long budget) {
        long left = budget;
        for (Map.Entry<FluidVariant, Long> entry : network.fluidContents().entrySet()) {
            if (left <= 0) break;
            long fits = disk.insert(entry.getKey(), Math.min(entry.getValue(), left), true);
            if (fits <= 0) continue;
            long got = network.extractFluid(entry.getKey(), fits, false);
            if (got > 0) left -= disk.insert(entry.getKey(), got, false);
        }
        return budget - left;
    }

    /** Passa o disco pronto para a primeira casa de saída livre; sem casa livre, ele espera onde está. */
    private void eject(int slot) {
        for (int out = 0; out < SLOTS; out++) {
            if (!this.output.getItem(out).isEmpty()) continue;
            this.output.container().setItem(out, this.input.getItem(slot));
            this.input.container().setItem(slot, ItemStack.EMPTY);
            setChanged();
            return;
        }
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putBoolean("Fill", this.fill);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.fill = input.getBooleanOr("Fill", false);
    }
}
