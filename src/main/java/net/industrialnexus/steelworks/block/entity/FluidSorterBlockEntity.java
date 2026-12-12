package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.steelworks.menu.FluidSorterMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * O roteador de fluidos ({@code FluidSorterBlockEntity} do IE): como o de itens, mas só entrega. Cada lado tem oito
 * filtros de fluido; o fluido que entra sai pelos lados cujo filtro o aceita, sorteados, ou, se nenhum aceita, pelos
 * lados sem filtro. Cada lado escolhe se compara também os componentes do fluido (de fábrica, compara).
 */
public class FluidSorterBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int FILTER_SLOTS_PER_SIDE = 8;
    public static final int TOTAL_SLOTS = 48;
    /** Os roteadores no meio de uma entrega, para um não devolver ao outro sem fim ({@code usedRouters}). */
    private static @Nullable Set<BlockPos> usedRouters = null;

    private final boolean[] sortWithComponents = {true, true, true, true, true, true};
    private final FluidVariant[] filters = new FluidVariant[TOTAL_SLOTS];
    private final SideStorage[] storages = new SideStorage[6];

    public FluidSorterBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FLUID_SORTER.get(), pos, state);
        java.util.Arrays.fill(this.filters, FluidVariant.blank());
        for (Direction side : Direction.values()) this.storages[side.ordinal()] = new SideStorage(side);
    }

    public Storage<FluidVariant> storage(Direction side) {
        return this.storages[side.ordinal()];
    }

    public static int slotId(Direction side, int slotOnSide) {
        return side.ordinal() * FILTER_SLOTS_PER_SIDE + slotOnSide;
    }

    public FluidVariant filter(int slot) {
        return this.filters[slot];
    }

    public void setFilter(int slot, FluidVariant fluid) {
        this.filters[slot] = fluid;
        setChanged();
        // fatia 8w: a tela desenha o filtro com os componentes (a cor e o nome da poção), como a do IE
        if (this.level != null && !this.level.isClientSide()) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    public boolean sortWithComponents(Direction side) {
        return this.sortWithComponents[side.ordinal()];
    }

    public void setSortWithComponents(Direction side, boolean value) {
        this.sortWithComponents[side.ordinal()] = value;
        setChanged();
    }

    // ---------------------------------------------------------------- roteamento

    /** {@code routeFluid}: os lados filtrados que aceitam; sem nenhum, os lados sem filtro. */
    private long route(Direction inputSide, FluidVariant resource, long amount, TransactionContext transaction) {
        if (this.level == null || this.level.isClientSide() || !(usedRouters == null || !usedRouters.contains(this.worldPosition))) return 0;
        boolean first = usedRouters == null;
        if (first) usedRouters = new HashSet<>();
        usedRouters.add(this.worldPosition);
        try {
            List<Direction> filtered = new ArrayList<>(6);
            List<Direction> unfiltered = new ArrayList<>(6);
            for (Direction side : Direction.values()) {
                if (side == inputSide || !this.level.hasChunkAt(this.worldPosition.relative(side))) continue;
                boolean unmapped = true;
                boolean allowed = false;
                for (int i = 0; i < FILTER_SLOTS_PER_SIDE; i++) {
                    FluidVariant filter = this.filters[slotId(side, i)];
                    if (filter.isBlank()) continue;
                    unmapped = false;
                    if (filter.getFluid() == resource.getFluid()
                            && (!sortWithComponents(side) || filter.getComponentsPatch().equals(resource.getComponentsPatch()))) {
                        allowed = true;
                        break;
                    }
                }
                if (allowed) filtered.add(side);
                else if (unmapped) unfiltered.add(side);
            }
            long inserted = insert(resource, amount, filtered, transaction);
            if (filtered.isEmpty()) inserted += insert(resource, amount, unfiltered, transaction);
            return inserted;
        } finally {
            if (first) usedRouters = null;
        }
    }

    /** {@code doInsert}: os lados em ordem sorteada, até acabar o que veio. */
    private long insert(FluidVariant resource, long amount, List<Direction> sides, TransactionContext transaction) {
        long inserted = 0;
        List<Direction> left = new ArrayList<>(sides);
        for (int size = left.size(); size > 0 && inserted < amount; size--) {
            int pick = ThreadLocalRandom.current().nextInt(size);
            Direction side = left.get(pick);
            Storage<FluidVariant> target = FluidStorage.SIDED.find(this.level, this.worldPosition.relative(side), side.getOpposite());
            if (target != null) inserted += target.insert(resource, amount - inserted, transaction);
            left.set(pick, left.get(size - 1));
        }
        return inserted;
    }

    /** O lado de entrada ({@code SorterFluidHandler}): aceita e repassa; não se tira nada dele. */
    private final class SideStorage implements InsertionOnlyStorage<FluidVariant> {
        private final Direction side;

        SideStorage(Direction side) {
            this.side = side;
        }

        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.isBlank() || maxAmount <= 0 ? 0 : route(this.side, resource, maxAmount, transaction);
        }
    }

    // ---------------------------------------------------------------- item e salvamento

    /** Os filtros todos, como vão no item quebrado ({@code IBlockEntityDrop}) e no salvamento. */
    public record Filters(List<Boolean> components, List<Entry> slots) {
        public static final Codec<Filters> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.listOf().fieldOf("components").forGetter(Filters::components),
                Entry.CODEC.listOf().fieldOf("slots").forGetter(Filters::slots)).apply(i, Filters::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Filters> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL.apply(ByteBufCodecs.list()), Filters::components,
                Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Filters::slots, Filters::new);

        public record Entry(int slot, FluidVariant fluid) {
            public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.INT.fieldOf("slot").forGetter(Entry::slot), FluidVariant.CODEC.fieldOf("fluid").forGetter(Entry::fluid)).apply(i, Entry::new));
            public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, Entry::slot, FluidVariant.PACKET_CODEC, Entry::fluid, Entry::new);
        }
    }

    public Filters filters() {
        List<Boolean> components = new ArrayList<>(6);
        for (boolean value : this.sortWithComponents) components.add(value);
        List<Filters.Entry> slots = new ArrayList<>();
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) if (!this.filters[slot].isBlank()) slots.add(new Filters.Entry(slot, this.filters[slot]));
        return new Filters(components, slots);
    }

    private void loadFilters(Filters filters) {
        for (int i = 0; i < 6; i++) this.sortWithComponents[i] = i >= filters.components().size() || filters.components().get(i);
        java.util.Arrays.fill(this.filters, FluidVariant.blank());
        for (Filters.Entry entry : filters.slots()) {
            if (entry.slot() >= 0 && entry.slot() < TOTAL_SLOTS) this.filters[entry.slot()] = entry.fluid();
        }
    }

    private boolean isDefault() {
        for (boolean value : this.sortWithComponents) if (!value) return false;
        for (FluidVariant filter : this.filters) if (!filter.isBlank()) return false;
        return true;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!isDefault()) components.set(SWComponents.FLUID_SORTER_FILTER.get(), filters());
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Filters filters = components.get(SWComponents.FLUID_SORTER_FILTER.get());
        if (filters != null) loadFilters(filters);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("filters", Filters.CODEC, filters());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read("filters", Filters.CODEC).ifPresent(this::loadFilters);
    }

    // ---------------------------------------------------------------- tela

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new FluidSorterMenu(containerId, inventory, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }
}
