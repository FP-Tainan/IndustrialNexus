package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.network.StorageNetwork;
import net.industrialnexus.storage.network.StorageNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Base dos barramentos: nove espaços de filtro (um item de amostra em cada; dezoito com o Cartão de Capacidade) e um
 * passo a cada {@link #INTERVAL} tiques, movendo até {@link #PER_STEP} itens entre a rede e o inventário à frente.
 * Os que aceitam melhoria têm quatro casas: velocidade, redstone (só trabalha com sinal), capacidade e difuso
 * (a amostra vale para o item, sem olhar dano, encantamento ou nome).
 */
public abstract class BusBlockEntity extends MachineBlockEntity {
    public static final int FILTER_SLOTS = 18;
    public static final int INTERVAL = 10;
    public static final int PER_STEP = 64;

    protected final MachineInventory filter;
    private final String hint;
    private final boolean upgradable;

    protected BusBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, DyeColor color, String hint) {
        this(type, pos, state, color, hint, false);
    }

    public static final int BASE_FILTERS = 9;
    public static final int UPGRADE_SLOTS = 4;

    /** Com {@code upgradable}, o barramento ganha as casas de melhoria. */
    protected BusBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, DyeColor color, String hint, boolean upgradable) {
        super(type, pos, state, upgradable ? UPGRADE_SLOTS : 0);
        this.upgradable = upgradable;
        this.hint = hint;
        // o filtro é amostra, não estoque: só o jogador mexe nele (espaço -1 é cano)
        this.filter = addInventory("filter", FILTER_SLOTS, color, 7, 28, 9,
                (MachineInventory.SlotFilter) (slot, stack) -> slot >= 0, false).setSlotLimit(1);
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/storagebus.png", 176, 253);
        gui.text(8, 17, menu -> Component.translatable(this.hint));
    }

    @Override
    public void serverTick() {
        if (this.level == null || (this.level.getGameTime() + this.worldPosition.asLong()) % INTERVAL != 0) return;
        StorageNetwork network = StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.online() || !redstoneAllows()) return;
        Direction facing = getBlockState().getValue(BusBlock.FACING);
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, this.worldPosition.relative(facing), facing.getOpposite());
        if (target != null) step(network, target);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return this.upgradable && (type == AddonItem.Type.SPEED || type == AddonItem.Type.REDSTONE_CONTROL
                || type == AddonItem.Type.FILTER_CAPACITY || type == AddonItem.Type.FUZZY_MATCH);
    }

    /** Com o Cartão de Redstone, o barramento só trabalha com sinal; sem ele, sempre. */
    public boolean redstoneAllows() {
        return addonTier(AddonItem.Type.REDSTONE_CONTROL) == 0 || (this.level != null && this.level.hasNeighborSignal(this.worldPosition));
    }

    /** Quantas casas do filtro valem: a segunda fileira é do Cartão de Capacidade. */
    public int activeFilters() {
        return !this.upgradable || addonTier(AddonItem.Type.FILTER_CAPACITY) > 0 ? FILTER_SLOTS : BASE_FILTERS;
    }

    public boolean fuzzy() {
        return addonTier(AddonItem.Type.FUZZY_MATCH) > 0;
    }

    public boolean inverted() {
        return addonTier(AddonItem.Type.FILTER_INVERTER) > 0;
    }

    /** A amostra casa com o item? Com o cartão difuso, basta ser o mesmo item. */
    protected boolean sameAs(ItemVariant sample, ItemVariant variant) {
        return fuzzy() ? sample.getItem() == variant.getItem() : sample.equals(variant);
    }

    /** Este item passa pelo filtro? Filtro vazio deixa tudo; o Cartão Inversor troca "só estes" por "menos estes". */
    public boolean passes(ItemVariant variant) {
        List<ItemVariant> filters = filters();
        if (filters.isEmpty()) return true;
        boolean listed = false;
        for (ItemVariant sample : filters) {
            if (sameAs(sample, variant)) {
                listed = true;
                break;
            }
        }
        return listed != inverted();
    }

    /** Quanto mais por passo a melhoria instalada dá: 1, 4 ou 16 vezes. */
    public int speedFactor() {
        return 1 << (2 * addonTier(AddonItem.Type.SPEED));
    }

    /** Itens movidos num passo, contando a melhoria. */
    public long perStep() {
        return (long) PER_STEP * speedFactor();
    }

    /** Um passo de transferência. */
    protected abstract void step(StorageNetwork network, Storage<ItemVariant> target);

    /** Os itens de amostra do filtro. */
    protected List<ItemVariant> filters() {
        List<ItemVariant> filters = new ArrayList<>();
        for (int slot = 0, active = activeFilters(); slot < active; slot++) {
            ItemStack stack = this.filter.getItem(slot);
            if (!stack.isEmpty()) filters.add(ItemVariant.of(stack));
        }
        return filters;
    }

    public MachineInventory filterSlots() {
        return this.filter;
    }

    /** Os barramentos não oferecem nada aos canos: o filtro não é estoque. */
    @Override
    public @Nullable Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        return null;
    }
}
