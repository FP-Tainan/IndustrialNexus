package net.industrialnexus.steelworks.menu;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.industrialnexus.steelworks.block.entity.FluidSorterBlockEntity;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

/**
 * Tela do roteador de fluidos ({@code FluidSorterMenu} do IE): só o inventário do jogador; as casas de filtro não são
 * casas de item, e o fluido de cada uma viaja como número (o do registro, ou -1 vazio). Clicar numa casa com um balde
 * (ou outro recipiente) põe o fluido dele no filtro; com outra coisa ou a mão vazia, limpa.
 */
public class FluidSorterMenu extends SWMenu {
    /** Botões: 0 a 47 põem no filtro o fluido do que o jogador segura; 48 a 53 trocam os componentes de um lado. */
    public static final int BUTTON_COMPONENTS = FluidSorterBlockEntity.TOTAL_SLOTS;
    private static final int DATA_FLUIDS = 0, DATA_COMPONENTS = FluidSorterBlockEntity.TOTAL_SLOTS, DATA_COUNT = DATA_COMPONENTS + 6;

    private final ContainerData data;
    private final @Nullable FluidSorterBlockEntity sorter;

    /** Cliente: tudo vazio, preenchido pela sincronização. */
    public FluidSorterMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainerData(DATA_COUNT), pos, null);
    }

    public FluidSorterMenu(int containerId, Inventory inventory, FluidSorterBlockEntity sorter) {
        this(containerId, inventory, new ContainerData() {
            @Override
            public int get(int index) {
                if (index < DATA_COMPONENTS) {
                    FluidVariant filter = sorter.filter(index);
                    return filter.isBlank() ? -1 : BuiltInRegistries.FLUID.getId(filter.getFluid());
                }
                return sorter.sortWithComponents(Direction.from3DDataValue(index - DATA_COMPONENTS)) ? 1 : 0;
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        }, sorter.getBlockPos(), sorter);
    }

    private FluidSorterMenu(int containerId, Inventory inventory, ContainerData data, BlockPos pos, @Nullable FluidSorterBlockEntity sorter) {
        super(SWMenus.FLUID_SORTER.get(), containerId, pos);
        this.data = data;
        this.sorter = sorter;
        addPlayerInventory(inventory, 8, 163);
        addDataSlots(data);
    }

    /** O fluido de uma casa, como a tela o vê (sem os componentes). */
    public @Nullable Fluid filter(int slot) {
        int id = this.data.get(DATA_FLUIDS + slot);
        return id < 0 ? null : BuiltInRegistries.FLUID.byId(id);
    }

    public boolean sortWithComponents(Direction side) {
        return this.data.get(DATA_COMPONENTS + side.get3DDataValue()) != 0;
    }

    /** O IE não move nada com shift-clique nesta tela. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    /**
     * {@code Utils.deriveFluidStack}: o fluido de dentro do que o jogador segura, ou nada. O que tem poção (frascos,
     * balde de poção, cartucho de frasco) vira a poção líquida do frasco dele.
     */
    private static FluidVariant fluidOf(ItemStack stack) {
        if (stack.isEmpty()) return FluidVariant.blank();
        var potion = net.industrialnexus.steelworks.fluid.PotionFluid.fromItem(stack);
        if (potion.isPresent()) return potion.get();
        Storage<FluidVariant> contents = ContainerItemContext.withConstant(stack).find(FluidStorage.ITEM);
        if (contents == null) return FluidVariant.blank();
        FluidVariant found = StorageUtil.findStoredResource(contents);
        return found == null ? FluidVariant.blank() : found;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.sorter == null) return false;
        if (id >= 0 && id < FluidSorterBlockEntity.TOTAL_SLOTS) {
            this.sorter.setFilter(id, fluidOf(getCarried()));
            return true;
        }
        int side = id - BUTTON_COMPONENTS;
        if (side < 0 || side >= 6) return false;
        Direction direction = Direction.from3DDataValue(side);
        this.sorter.setSortWithComponents(direction, !this.sorter.sortWithComponents(direction));
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof FluidSorterBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
