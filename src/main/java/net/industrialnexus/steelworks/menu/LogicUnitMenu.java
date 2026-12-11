package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.LogicUnitBlockEntity;
import net.industrialnexus.steelworks.registry.SWItems;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Tela da unidade lógica ({@code LogicUnitMenu}): as dez casas de circuitos em duas linhas de cinco. */
public class LogicUnitMenu extends SWMenu {
    /** Cliente: inventário vazio, preenchido pela sincronização. */
    public LogicUnitMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(LogicUnitBlockEntity.SLOTS), pos);
    }

    public LogicUnitMenu(int containerId, Inventory inventory, LogicUnitBlockEntity unit) {
        this(containerId, inventory, unit.inventory(), unit.getBlockPos());
    }

    private LogicUnitMenu(int containerId, Inventory inventory, Container machine, BlockPos pos) {
        super(SWMenus.LOGIC_UNIT.get(), containerId, pos);
        for (int i = 0; i < LogicUnitBlockEntity.SLOTS; i++) addSlot(new CircuitSlot(machine, i, 44 + i % 5 * 18, 19 + i / 5 * 18));
        addPlayerInventory(inventory, 8, 85);
    }

    /** {@code IESlot.LogicCircuit}: só circuitos lógicos, um por casa. */
    public static class CircuitSlot extends Slot {
        public CircuitSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Section.CONTAINER);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(SWItems.LOGIC_CIRCUIT.get());
        }
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof LogicUnitBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
