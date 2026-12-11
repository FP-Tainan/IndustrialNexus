package net.industrialnexus.steelworks.block.entity;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.loader.api.FabricLoader;
import net.industrialnexus.steelworks.menu.SorterMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Predicate;

/**
 * O roteador de itens ({@code SorterBlockEntity} do IE). Cada um dos seis lados tem oito casas de filtro, que só guardam
 * cópias. O item que entra por um lado sai por outro: primeiro pelos lados cujo filtro o aceita, sorteados; se nenhum
 * o aceita, pelos lados sem filtro nenhum. Puxado por um lado, o roteador tira dos vizinhos dos outros lados o que
 * passa pelos dois filtros. Cada lado escolhe se compara por rótulo, se olha os componentes e se ignora o desgaste.
 */
public class SorterBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int FILTER_SLOTS_PER_SIDE = 8;
    public static final int TOTAL_SLOTS = 48;
    private static final String COMMON_NAMESPACE = "c";
    private static final String MOD_NAMESPACE = "modid";
    /** Os rótulos comuns ({@code c:}) primeiro, depois os outros em ordem ({@code TAG_SORTER}). */
    private static final Comparator<TagKey<Item>> TAG_SORTER = (a, b) -> {
        boolean ca = COMMON_NAMESPACE.equals(a.location().getNamespace());
        boolean cb = COMMON_NAMESPACE.equals(b.location().getNamespace());
        if (ca != cb) return ca ? -1 : 1;
        int namespace = a.location().getNamespace().compareTo(b.location().getNamespace());
        return namespace != 0 ? namespace : a.location().getPath().compareTo(b.location().getPath());
    };
    /** Os roteadores no meio de uma entrega, para um não devolver ao outro sem fim ({@code routed}). */
    private static @Nullable Set<BlockPos> routed = null;

    private final FilterConfig[] sideFilter = new FilterConfig[6];
    private final FilterTag[] selectedTags = new FilterTag[TOTAL_SLOTS];
    private final SimpleContainer filter = new SimpleContainer(TOTAL_SLOTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            ItemStack previous = getItem(slot);
            super.setItem(slot, stack);
            if (!ItemStack.isSameItem(previous, stack)) selectedTags[slot] = null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            SorterBlockEntity.this.changed();
        }
    };
    private final SideStorage[] storages = new SideStorage[6];

    public SorterBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SORTER.get(), pos, state);
        for (Direction side : Direction.values()) {
            this.sideFilter[side.ordinal()] = FilterConfig.DEFAULT;
            this.storages[side.ordinal()] = new SideStorage(side);
        }
    }

    public Storage<ItemVariant> storage(Direction side) {
        return this.storages[side.ordinal()];
    }

    public SimpleContainer filter() {
        return this.filter;
    }

    public FilterConfig config(Direction side) {
        return this.sideFilter[side.ordinal()];
    }

    public void setConfig(Direction side, FilterConfig config) {
        this.sideFilter[side.ordinal()] = config;
        changed();
    }

    public @Nullable Identifier selectedTag(int slot) {
        return this.selectedTags[slot] == null ? null : this.selectedTags[slot].serialize();
    }

    public void setSelectedTag(int slot, @Nullable Identifier location) {
        this.selectedTags[slot] = FilterTag.deserialize(this.filter.getItem(slot), location);
        changed();
    }

    private void changed() {
        setChanged();
    }

    // ---------------------------------------------------------------- roteamento

    private boolean canRoute() {
        return routed == null || !routed.contains(this.worldPosition);
    }

    /** Marca este roteador; devolve se foi o primeiro da cadeia (o que limpa a marca no fim). */
    private boolean startRouting() {
        boolean first = routed == null;
        if (first) routed = new HashSet<>();
        routed.add(this.worldPosition);
        return first;
    }

    private @Nullable Storage<ItemVariant> neighbor(Direction side) {
        if (this.level == null) return null;
        return ItemStorage.SIDED.find(this.level, this.worldPosition.relative(side), side.getOpposite());
    }

    /** {@code routeItem}: entrega pelos lados filtrados que aceitam, sorteados; sem nenhum, pelos lados sem filtro. */
    private long route(Direction inputSide, ItemVariant resource, long amount, TransactionContext transaction) {
        if (this.level == null || this.level.isClientSide() || !canRoute()) return 0;
        boolean first = startRouting();
        try {
            ItemStack stack = resource.toStack();
            List<Direction> filtered = new ArrayList<>(6);
            List<Direction> unfiltered = new ArrayList<>(6);
            for (Direction side : Direction.values()) {
                if (side == inputSide) continue;
                switch (checkStackAgainstFilter(stack, side)) {
                    case VALID_FILTERED -> filtered.add(side);
                    case VALID_UNFILTERED -> unfiltered.add(side);
                    case INVALID -> {}
                }
            }
            return insert(resource, amount, filtered.isEmpty() ? unfiltered : filtered, transaction);
        } finally {
            if (first) routed = null;
        }
    }

    /** {@code doInsert}: tenta os lados em ordem sorteada até acabar o que entrar. */
    private long insert(ItemVariant resource, long amount, List<Direction> sides, TransactionContext transaction) {
        long inserted = 0;
        for (int left = sides.size(); left > 0 && inserted < amount; left--) {
            int pick = ThreadLocalRandom.current().nextInt(left);
            Storage<ItemVariant> target = neighbor(sides.get(pick));
            if (target != null) inserted += target.insert(resource, amount - inserted, transaction);
            sides.set(pick, sides.get(left - 1));
        }
        return inserted;
    }

    /** {@code pullItem}: tira dos vizinhos dos outros lados o que passa pelo filtro dos dois lados. */
    private long pull(Direction outputSide, ItemVariant resource, long amount, TransactionContext transaction) {
        if (this.level == null || this.level.isClientSide() || !canRoute()) return 0;
        boolean first = startRouting();
        try {
            ItemStack stack = resource.toStack();
            long extracted = 0;
            for (Direction side : Direction.values()) {
                if (side == outputSide || extracted >= amount) continue;
                Storage<ItemVariant> source = neighbor(side);
                if (source == null || !concatFilters(side, outputSide).test(stack)) continue;
                extracted += source.extract(resource, amount - extracted, transaction);
            }
            return extracted;
        } finally {
            if (first) routed = null;
        }
    }

    /** O que se pode puxar por {@code outputSide}: o conteúdo dos vizinhos dos outros lados que passa pelos filtros. */
    private List<StorageView<ItemVariant>> pullable(Direction outputSide) {
        if (this.level == null || this.level.isClientSide() || !canRoute()) return List.of();
        boolean first = startRouting();
        try {
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (Direction side : Direction.values()) {
                if (side == outputSide) continue;
                Storage<ItemVariant> source = neighbor(side);
                if (source == null) continue;
                Predicate<ItemStack> filter = null;
                for (StorageView<ItemVariant> view : source.nonEmptyViews()) {
                    if (filter == null) filter = concatFilters(side, outputSide);
                    if (filter.test(view.getResource().toStack())) views.add(view);
                }
            }
            return views;
        } finally {
            if (first) routed = null;
        }
    }

    private enum FilterResult { INVALID, VALID_FILTERED, VALID_UNFILTERED }

    private FilterResult checkStackAgainstFilter(ItemStack stack, Direction side) {
        boolean unmapped = true;
        FilterConfig config = config(side);
        for (int i = 0; i < FILTER_SLOTS_PER_SIDE; i++) {
            int slot = slotId(side, i);
            ItemStack filterStack = this.filter.getItem(slot);
            if (filterStack.isEmpty()) continue;
            unmapped = false;
            if (config.compareStackToFilterstack(stack, filterStack, this.selectedTags[slot])) return FilterResult.VALID_FILTERED;
        }
        return unmapped ? FilterResult.VALID_UNFILTERED : FilterResult.INVALID;
    }

    private record FilterEntry(ItemStack stack, @Nullable FilterTag tag) {}

    private List<FilterEntry> filterStacks(Direction side) {
        List<FilterEntry> list = new ArrayList<>();
        for (int i = 0; i < FILTER_SLOTS_PER_SIDE; i++) {
            int slot = slotId(side, i);
            if (!this.filter.getItem(slot).isEmpty()) list.add(new FilterEntry(this.filter.getItem(slot), this.selectedTags[slot]));
        }
        return list;
    }

    /**
     * {@code concatFilters}: sem filtro nos dois lados, tudo passa; com filtro num só, vale o dele; com filtro nos dois,
     * só os pares em que o filtro de saída cabe no de entrada, e o item tem de passar pelos dois.
     */
    private Predicate<ItemStack> concatFilters(Direction sideFrom, Direction sideTo) {
        FilterConfig filterFrom = config(sideFrom);
        FilterConfig filterTo = config(sideTo);
        List<FilterEntry> stacksFrom = filterStacks(sideFrom);
        List<FilterEntry> stacksTo = filterStacks(sideTo);
        if (stacksFrom.isEmpty() && stacksTo.isEmpty()) return stack -> true;
        if (stacksTo.isEmpty()) return stack -> stacksFrom.stream().anyMatch(e -> filterFrom.compareStackToFilterstack(stack, e.stack(), e.tag()));
        if (stacksFrom.isEmpty()) return stack -> stacksTo.stream().anyMatch(e -> filterTo.compareStackToFilterstack(stack, e.stack(), e.tag()));
        List<Predicate<ItemStack>> combined = new ArrayList<>();
        for (FilterEntry from : stacksFrom) {
            for (FilterEntry to : stacksTo) {
                if (filterFrom.compareStackToFilterstack(to.stack(), from.stack(), from.tag())) {
                    combined.add(stack -> filterFrom.compareStackToFilterstack(stack, from.stack(), from.tag())
                            && filterTo.compareStackToFilterstack(stack, to.stack(), to.tag()));
                }
            }
        }
        return stack -> combined.stream().anyMatch(p -> p.test(stack));
    }

    public static int slotId(Direction side, int slotOnSide) {
        return side.ordinal() * FILTER_SLOTS_PER_SIDE + slotOnSide;
    }

    /** O lado de entrada ou de saída: entregar e puxar passam pelo roteador ({@code SorterInventoryHandler}). */
    private final class SideStorage implements Storage<ItemVariant> {
        private final Direction side;

        SideStorage(Direction side) {
            this.side = side;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.isBlank() || maxAmount <= 0 ? 0 : route(this.side, resource, maxAmount, transaction);
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            return resource.isBlank() || maxAmount <= 0 ? 0 : pull(this.side, resource, maxAmount, transaction);
        }

        @Override
        public java.util.Iterator<StorageView<ItemVariant>> iterator() {
            return pullable(this.side).iterator();
        }
    }

    // ---------------------------------------------------------------- filtros

    /** A configuração de um lado ({@code FilterConfig}): rótulo, componentes e desgaste. */
    public record FilterConfig(boolean allowTags, boolean considerComponents, boolean ignoreDamage) {
        public static final FilterConfig DEFAULT = new FilterConfig(false, false, false);
        public static final Codec<FilterConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.BOOL.optionalFieldOf("allowTags", false).forGetter(FilterConfig::allowTags),
                Codec.BOOL.optionalFieldOf("considerComponents", false).forGetter(FilterConfig::considerComponents),
                Codec.BOOL.optionalFieldOf("ignoreDamage", false).forGetter(FilterConfig::ignoreDamage)).apply(i, FilterConfig::new));
        public static final StreamCodec<ByteBuf, FilterConfig> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, FilterConfig::allowTags, ByteBufCodecs.BOOL, FilterConfig::considerComponents,
                ByteBufCodecs.BOOL, FilterConfig::ignoreDamage, FilterConfig::new);

        /** Os três botões num número só, para a tela: rótulo 1, desgaste 2, componentes 4. */
        public int bits() {
            return (allowTags ? 1 : 0) | (ignoreDamage ? 2 : 0) | (considerComponents ? 4 : 0);
        }

        public static FilterConfig fromBits(int bits) {
            return new FilterConfig((bits & 1) != 0, (bits & 4) != 0, (bits & 2) != 0);
        }

        public boolean compareStackToFilterstack(ItemStack stack, ItemStack filterStack, @Nullable FilterTag tag) {
            if (this.allowTags && tag != null) {
                if (!tag.test(stack)) return false;
            } else if (!ItemStack.isSameItem(filterStack, stack)) {
                return false;
            }
            if (!this.ignoreDamage && (stack.isDamageableItem() || filterStack.isDamageableItem())
                    && stack.getDamageValue() != filterStack.getDamageValue()) {
                return false;
            }
            return !this.considerComponents || withoutDamage(stack).equals(withoutDamage(filterStack));
        }

        private static DataComponentMap withoutDamage(ItemStack stack) {
            return stack.getComponents().filter(type -> type != DataComponents.DAMAGE);
        }
    }

    /** O rótulo escolhido numa casa ({@code FilterTag}): um rótulo do item, ou o mod que o trouxe. */
    public record FilterTag(Either<TagKey<Item>, String> inner) implements Predicate<ItemStack> {
        @Override
        public boolean test(ItemStack stack) {
            return this.inner.map(stack::is, modId -> modId.equals(modId(stack)));
        }

        public Component component() {
            return this.inner.map(tag -> Component.translatableWithFallback("tag.item." + tag.location().getNamespace() + "."
                            + tag.location().getPath().replace('/', '.'), "#" + tag.location()),
                    modId -> Component.translatable("gui.industrialnexus.steelworks.sorter.from_mod", modName(modId)));
        }

        public Identifier serialize() {
            return this.inner.map(TagKey::location, modId -> Identifier.fromNamespaceAndPath(MOD_NAMESPACE, modId));
        }

        public static @Nullable FilterTag deserialize(ItemStack stack, @Nullable Identifier location) {
            if (location == null) return null;
            if (location.getNamespace().equals(MOD_NAMESPACE)) return new FilterTag(Either.right(location.getPath()));
            return stack.typeHolder().tags().filter(t -> t.location().equals(location)).findFirst()
                    .map(t -> new FilterTag(Either.left(t))).orElse(null);
        }

        /** Os rótulos do item, os comuns primeiro, e no fim o mod dele ({@code getAvailableForItem}). */
        public static List<Identifier> availableFor(ItemStack stack) {
            List<Identifier> list = new ArrayList<>(stack.typeHolder().tags().sorted(TAG_SORTER).map(TagKey::location).toList());
            list.add(Identifier.fromNamespaceAndPath(MOD_NAMESPACE, modId(stack)));
            return list;
        }

        private static String modId(ItemStack stack) {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace();
        }

        private static String modName(String modId) {
            return FabricLoader.getInstance().getModContainer(modId).map(c -> c.getMetadata().getName()).orElse(modId);
        }
    }

    /** Os filtros todos, como vão no item quebrado ({@code IBlockEntityDrop}) e no salvamento. */
    public record Filters(List<FilterConfig> sides, List<Entry> slots) {
        public static final Codec<Filters> CODEC = RecordCodecBuilder.create(i -> i.group(
                FilterConfig.CODEC.listOf().fieldOf("sides").forGetter(Filters::sides),
                Entry.CODEC.listOf().fieldOf("slots").forGetter(Filters::slots)).apply(i, Filters::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Filters> STREAM_CODEC = StreamCodec.composite(
                FilterConfig.STREAM_CODEC.apply(ByteBufCodecs.list()), Filters::sides,
                Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Filters::slots, Filters::new);

        public record Entry(int slot, ItemStack stack, Optional<Identifier> tag) {
            public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                    Codec.INT.fieldOf("slot").forGetter(Entry::slot), ItemStack.CODEC.fieldOf("item").forGetter(Entry::stack),
                    Identifier.CODEC.optionalFieldOf("tag").forGetter(Entry::tag)).apply(i, Entry::new));
            public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, Entry::slot, ItemStack.STREAM_CODEC, Entry::stack,
                    ByteBufCodecs.optional(Identifier.STREAM_CODEC), Entry::tag, Entry::new);
        }
    }

    public Filters filters() {
        List<FilterConfig> sides = List.of(this.sideFilter);
        List<Filters.Entry> slots = new ArrayList<>();
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) {
            ItemStack stack = this.filter.getItem(slot);
            if (!stack.isEmpty()) slots.add(new Filters.Entry(slot, stack.copy(), Optional.ofNullable(selectedTag(slot))));
        }
        return new Filters(sides, slots);
    }

    private void loadFilters(Filters filters) {
        for (int i = 0; i < 6; i++) this.sideFilter[i] = i < filters.sides().size() ? filters.sides().get(i) : FilterConfig.DEFAULT;
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) {
            this.filter.getItems().set(slot, ItemStack.EMPTY);
            this.selectedTags[slot] = null;
        }
        for (Filters.Entry entry : filters.slots()) {
            if (entry.slot() < 0 || entry.slot() >= TOTAL_SLOTS) continue;
            this.filter.getItems().set(entry.slot(), entry.stack());
            this.selectedTags[entry.slot()] = FilterTag.deserialize(entry.stack(), entry.tag().orElse(null));
        }
    }

    private boolean isDefault() {
        for (FilterConfig config : this.sideFilter) if (!config.equals(FilterConfig.DEFAULT)) return false;
        return this.filter.isEmpty();
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!isDefault()) components.set(SWComponents.SORTER_FILTER.get(), filters());
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Filters filters = components.get(SWComponents.SORTER_FILTER.get());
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
        return new SorterMenu(containerId, inventory, this);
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
