package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.block.entity.GardenClocheBlockEntity;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tela da redoma de cultivo ({@code ClocheMenu} do IE): o solo embaixo da semente, no meio; o fertilizante embaixo do
 * tanque, à esquerda; as quatro casas de colheita em dois por dois, à direita. Solo e semente só entram um de cada e só
 * se combinarem com alguma receita ({@code IESlot.Cloche}).
 */
public class GardenClocheMenu extends SWMenu {
    private final ContainerData data;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public GardenClocheMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(GardenClocheBlockEntity.SLOTS),
                new SimpleContainerData(GardenClocheBlockEntity.DATA_COUNT), pos);
    }

    public GardenClocheMenu(int containerId, Inventory inventory, GardenClocheBlockEntity cloche) {
        this(containerId, inventory, cloche.inventory(), cloche.data(), cloche.getBlockPos());
    }

    private GardenClocheMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos) {
        super(SWMenus.GARDEN_CLOCHE.get(), containerId, pos);
        this.data = data;
        addSlot(new PlantSlot(machine, GardenClocheBlockEntity.SLOT_SOIL, 62, 54));
        addSlot(new PlantSlot(machine, GardenClocheBlockEntity.SLOT_SEED, 62, 34));
        addMachineSlot(machine, GardenClocheBlockEntity.SLOT_FERTILIZER, 8, 59, stack -> SWRecipes.fertilizer(stack) > 0.0F);
        for (int i = 0; i < 4; i++) {
            addMachineSlot(machine, GardenClocheBlockEntity.FIRST_OUTPUT + i, 116 + i % 2 * 18, 34 + i / 2 * 18, stack -> false);
        }
        addPlayerInventory(inventory, 8, 85);
        addDataSlots(data);
    }

    /** Solo ou semente: um só, e só o que forma par com o que está na outra casa em alguma receita. */
    private static final class PlantSlot extends Slot {
        PlantSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y, Section.CONTAINER);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (stack.isEmpty()) return false;
            boolean soil = getContainerSlot() == GardenClocheBlockEntity.SLOT_SOIL;
            ItemStack other = this.container.getItem(soil ? GardenClocheBlockEntity.SLOT_SEED : GardenClocheBlockEntity.SLOT_SOIL);
            return soil ? SWRecipes.clocheCombination(other, stack) : SWRecipes.clocheCombination(stack, other);
        }
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof GardenClocheBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    /** Flux guardados. */
    public int energy() {
        return this.data.get(GardenClocheBlockEntity.DATA_ENERGY);
    }

    /** Id do fluido no registro, ou -1 com o tanque vazio. */
    public int fluid() {
        return this.data.get(GardenClocheBlockEntity.DATA_FLUID);
    }

    /** mB no tanque. */
    public int amount() {
        return this.data.get(GardenClocheBlockEntity.DATA_AMOUNT);
    }

    /** Ticks que restam da dose de fertilizante. */
    public int fertilizerAmount() {
        return this.data.get(GardenClocheBlockEntity.DATA_FERTILIZER);
    }

    public float fertilizerMod() {
        return this.data.get(GardenClocheBlockEntity.DATA_FERTILIZER_MOD) / 1000.0F;
    }

    public float progress() {
        return this.data.get(GardenClocheBlockEntity.DATA_PROGRESS) / 1000.0F;
    }
}
