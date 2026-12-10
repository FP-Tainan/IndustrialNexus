package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.AutomatedWorkbenchBlockEntity;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da prancheta automática ({@code AutoWorkbenchMenu}): a planta na mesa, as 16 casas de materiais em quatro por
 * quatro e a energia. Os botões das receitas mandam o índice da receita como clique de botão do menu.
 */
public class AutomatedWorkbenchMenu extends SWMenu {
    private final ContainerData data;
    private final @Nullable AutomatedWorkbenchBlockEntity workbench;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public AutomatedWorkbenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(1 + AutomatedWorkbenchBlockEntity.INPUTS),
                new SimpleContainerData(AutomatedWorkbenchBlockEntity.DATA_COUNT), pos, null);
    }

    public AutomatedWorkbenchMenu(int containerId, Inventory inventory, AutomatedWorkbenchBlockEntity workbench) {
        this(containerId, inventory, workbench.inventory(), workbench.data(), workbench.getBlockPos(), workbench);
    }

    private AutomatedWorkbenchMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos,
                                   @Nullable AutomatedWorkbenchBlockEntity workbench) {
        super(SWMenus.AUTOMATED_WORKBENCH.get(), containerId, pos);
        this.data = data;
        this.workbench = workbench;
        addMachineSlot(machine, AutomatedWorkbenchBlockEntity.BLUEPRINT_SLOT, 102, 69, stack -> stack.getItem() instanceof BlueprintItem);
        for (int i = 0; i < AutomatedWorkbenchBlockEntity.INPUTS; i++) {
            addMachineSlot(machine, AutomatedWorkbenchBlockEntity.FIRST_INPUT + i, 7 + i % 4 * 18, 24 + i / 4 * 18, stack -> true);
        }
        addPlayerInventory(inventory, 8, 103);
        addDataSlots(data);
    }

    public ItemStack blueprint() {
        return getSlot(AutomatedWorkbenchBlockEntity.BLUEPRINT_SLOT).getItem();
    }

    /** Flux guardados. */
    public int energy() {
        return this.data.get(AutomatedWorkbenchBlockEntity.DATA_ENERGY);
    }

    public int selected() {
        return this.data.get(AutomatedWorkbenchBlockEntity.DATA_SELECTED);
    }

    /** O botão {@code id} é a receita de mesmo índice; repetir a escolhida desmarca. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.workbench == null || id < 0) return false;
        this.workbench.select(id);
        return true;
    }
}
