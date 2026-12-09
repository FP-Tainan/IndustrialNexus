package net.industrialnexus.machines.conveyor;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.industrialnexus.machines.item.MobImprisonmentToolItem;
import net.industrialnexus.machines.machine.processing.FluidCrafterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Upgrade instalado num lado da esteira ({@code ConveyorUpgrade}). Todos têm o mesmo formato de dados: filtro, lista
 * branca/negra e até 6 valores inteiros que cada tipo usa do seu jeito (velocidade, distância, proporção...).
 * Lista negra com filtro vazio aceita tudo; lista branca com filtro vazio não aceita nada.
 */
public abstract class ConveyorUpgrade {
    public static final int VALUES = 6;
    /** Lista branca + os valores, na ordem do menu. */
    public static final int DATA_COUNT = 1 + VALUES;
    public static final int BUTTON_WHITELIST = 100;

    public record Data(String type, Direction side, List<ItemStack> filter, boolean whitelist, List<Integer> values) {
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("type").forGetter(Data::type),
                Direction.CODEC.fieldOf("side").forGetter(Data::side),
                ItemStack.OPTIONAL_CODEC.listOf().fieldOf("filter").forGetter(Data::filter),
                Codec.BOOL.fieldOf("whitelist").forGetter(Data::whitelist),
                Codec.INT.listOf().fieldOf("values").forGetter(Data::values)).apply(instance, Data::new));
    }

    protected final ConveyorBlockEntity conveyor;
    protected final Direction side;
    protected final int[] values = new int[VALUES];
    protected boolean whitelist;
    private final ConveyorUpgradeType type;
    private final SimpleContainer filter;

    protected ConveyorUpgrade(ConveyorUpgradeType type, ConveyorBlockEntity conveyor, Direction side) {
        this.type = type;
        this.conveyor = conveyor;
        this.side = side;
        this.filter = new SimpleContainer(Math.max(1, type.filterSize)) {
            @Override
            public void setChanged() {
                super.setChanged();
                conveyor.syncUpgrades();
            }
        };
    }

    public ConveyorUpgradeType type() {
        return this.type;
    }

    public Direction side() {
        return this.side;
    }

    public SimpleContainer filter() {
        return this.filter;
    }

    protected Level level() {
        return this.conveyor.getLevel();
    }

    protected BlockPos pos() {
        return this.conveyor.getBlockPos();
    }

    // ── comportamento ─────────────────────────────────────────────────────
    public void tick(Level level) {
    }

    public void handleEntity(Entity entity) {
    }

    public int redstone() {
        return 0;
    }

    /** Clique com item no upgrade (pó luminoso na extração...). */
    public boolean activate(Player player, ItemStack stack) {
        return false;
    }

    public List<ItemStack> drops() {
        List<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(this.type.item()));
        return drops;
    }

    public void onRemoved() {
    }

    public boolean hasGui() {
        return true;
    }

    /** Botão da GUI (no servidor); 100 alterna lista branca/negra. */
    public void handleButton(int id) {
        if (id == BUTTON_WHITELIST && this.type.filterSize > 0) this.whitelist = !this.whitelist;
    }

    /** Campo do menu: 0 = lista branca, depois os valores. */
    public int data(int index) {
        if (index == 0) return this.whitelist ? 1 : 0;
        return index <= VALUES ? this.values[index - 1] : 0;
    }

    // ── filtro ────────────────────────────────────────────────────────────
    private boolean filterEmpty() {
        for (int slot = 0; slot < this.type.filterSize; slot++) {
            if (!this.filter.getItem(slot).isEmpty()) return false;
        }
        return true;
    }

    private boolean matchesItem(ItemStack stack) {
        if (filterEmpty()) return false;
        for (int slot = 0; slot < this.type.filterSize; slot++) {
            ItemStack entry = this.filter.getItem(slot);
            if (!entry.isEmpty() && ItemStack.isSameItem(entry, stack)) return true;
        }
        return false;
    }

    private boolean matchesEntity(Entity entity) {
        if (entity instanceof ItemEntity item) return matchesItem(item.getItem());
        String id = EntityType.getKey(entity.getType()).toString();
        for (int slot = 0; slot < this.type.filterSize; slot++) {
            if (id.equalsIgnoreCase(MobImprisonmentToolItem.entityId(this.filter.getItem(slot)))) return true;
        }
        return false;
    }

    private boolean matchesFluid(FluidVariant fluid) {
        for (int slot = 0; slot < this.type.filterSize; slot++) {
            FluidVariant entry = FluidCrafterBlockEntity.containedFluid(this.filter.getItem(slot));
            if (entry != null && entry.getFluid() == fluid.getFluid()) return true;
        }
        return false;
    }

    public boolean acceptsItem(ItemStack stack) {
        return this.whitelist == matchesItem(stack);
    }

    public boolean acceptsEntity(Entity entity) {
        return this.whitelist == matchesEntity(entity);
    }

    public boolean acceptsFluid(FluidVariant fluid) {
        return this.whitelist == matchesFluid(fluid);
    }

    // ── salvar ────────────────────────────────────────────────────────────
    public Data save() {
        List<ItemStack> stacks = new ArrayList<>();
        for (int slot = 0; slot < this.type.filterSize; slot++) stacks.add(this.filter.getItem(slot).copy());
        List<Integer> saved = new ArrayList<>();
        for (int value : this.values) saved.add(value);
        return new Data(this.type.id, this.side, stacks, this.whitelist, saved);
    }

    public void load(Data data) {
        for (int slot = 0; slot < this.type.filterSize && slot < data.filter().size(); slot++) {
            this.filter.getItems().set(slot, data.filter().get(slot).copy());
        }
        this.whitelist = data.whitelist();
        for (int i = 0; i < VALUES && i < data.values().size(); i++) this.values[i] = data.values().get(i);
    }
}
