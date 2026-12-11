package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.menu.AssemblerMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Montadora ({@code AssemblerLogic}, {@code CrafterPatternInventory} e {@code DefaultAssemblerAdapter} do IE): três
 * moldes de bancada, dezoito casas de ingredientes, uma casa de saída por molde e três tanques de 8.000 CL.
 *
 * <p>De dezesseis em dezesseis tiques, com a redstone deixando, cada molde com receita, lugar na casa de saída, os
 * ingredientes e 80 Flux faz a receita uma vez. Cada ingrediente da receita vira uma consulta: a do rótulo que casou
 * com o item do molde (tábuas de qualquer madeira, por exemplo), ou, numa receita especial, o próprio item. Um balde
 * cheio que volta vazio vira consulta de 1.000 CL do fluido, que os tanques atendem antes das casas. Os ingredientes
 * vêm das casas, das saídas e do que os moldes de antes acabaram de fazer na mesma rodada.
 *
 * <p>O que sai e não serve de ingrediente ao próprio molde nem aos seguintes (ou, no uso recursivo, a nenhum) vai para o
 * inventário atrás da esteira de trás; o que sobra fica na casa de saída. Itens entram pela face de fora da esteira da
 * frente (a do martelo), fluido pela do andaime debaixo dela e energia por cima do teto; as duas engenharias de redstone
 * desligam.
 */
public class AssemblerBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 1);
    /** As duas engenharias de redstone de baixo ({@code REDSTONE_PORTS}). */
    public static final List<BlockPos> REDSTONE = List.of(new BlockPos(0, 0, 1), new BlockPos(2, 0, 1));
    /** A esteira da frente, onde vai o martelo: os itens entram pela face de fora (a BACK do molde, +z). */
    public static final BlockPos ITEM_INPUT = new BlockPos(1, 1, 2);
    /** O andaime do meio debaixo dela: o fluido entra pela face de fora. */
    public static final BlockPos FLUID_INPUT = new BlockPos(1, 0, 2);
    /** A chapa do meio do teto: a energia entra por cima. */
    public static final BlockPos ENERGY = new BlockPos(1, 2, 1);
    /** A casa de fora atrás da esteira de trás, para onde vai o que sai. */
    public static final BlockPos OUTPUT_TARGET = new BlockPos(1, 1, -1);
    public static final int PATTERNS = 3, GRID = 9, PATTERN_SIZE = GRID + 1;
    public static final int BUFFER_SLOTS = 18, FIRST_OUTPUT_SLOT = 18, SLOTS = 21;
    public static final long CAPACITY = Voltages.energy(32_000);
    public static final long TANK = 8 * FluidConstants.BUCKET;
    /** O que cada receita feita gasta ({@code assembler_consumption}). */
    public static final int CONSUMPTION = 80;
    public static final int DATA_ENERGY = 0, DATA_RECURSIVE = 1;
    /** Por tanque: o id do fluido (ou -1) e os CL. */
    public static final int DATA_TANKS = 2;
    public static final int DATA_COUNT = DATA_TANKS + 2 * PATTERNS;

    /** O som em laço, ligado pelo cliente. */
    public static Consumer<AssemblerBlockEntity> clientSound = assembler -> {};

    /** As cópias dos moldes: nove casas da grade e o resultado ({@code CrafterPatternInventory}), por molde. */
    private final SimpleContainer patterns = new SimpleContainer(PATTERNS * PATTERN_SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            AssemblerBlockEntity.this.setChanged();
        }
    };
    @SuppressWarnings("unchecked")
    private final @Nullable RecipeHolder<CraftingRecipe>[] recipes = new RecipeHolder[PATTERNS];
    /** Se a receita do molde já foi procurada desde que o mundo carregou ou o molde mudou. */
    private final boolean[] known = new boolean[PATTERNS];
    private final List<SingleVariantStorage<FluidVariant>> tanks = List.of(tank(), tank(), tank());
    private long stored;
    private boolean recursive;
    private boolean redstoneInverted;
    private final Input input = new Input();
    private final FluidInput fluidInput = new FluidInput();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_ENERGY) return (int) (stored / Voltages.energy(1));
            if (index == DATA_RECURSIVE) return recursive ? 1 : 0;
            if (index < DATA_TANKS || index >= DATA_COUNT) return 0;
            SingleVariantStorage<FluidVariant> tank = tanks.get((index - DATA_TANKS) / 2);
            if ((index - DATA_TANKS) % 2 == 0) return tank.isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
            return (int) (tank.amount * 1000 / FluidConstants.BUCKET);
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public AssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ASSEMBLER.get(), pos, state, SLOTS);
    }

    private SingleVariantStorage<FluidVariant> tank() {
        return new SingleVariantStorage<>() {
            @Override
            protected FluidVariant getBlankVariant() {
                return FluidVariant.blank();
            }

            @Override
            protected long getCapacity(FluidVariant variant) {
                return TANK;
            }

            @Override
            protected void onFinalCommit() {
                setChanged();
            }
        };
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean enabled = enabled();
        boolean working = isActive();
        if (!enabled && working) {
            setActive(false);
            sync(server);
        }
        if (server.getGameTime() % 16 != 0 || !enabled) return;
        List<Buffer> buffers = craft(server);
        for (Buffer buffer : buffers) {
            for (int i = 0; i < buffer.results().size(); i++) output(server, buffer.results().get(i), buffer.pattern(), i == 0);
        }
        for (int pattern = 0; pattern < PATTERNS; pattern++) {
            ItemStack stack = this.inventory.getItem(FIRST_OUTPUT_SLOT + pattern);
            if (!stack.isEmpty() && !isRecipeIngredient(stack, pattern)) {
                this.inventory.setItem(FIRST_OUTPUT_SLOT + pattern, insertOutside(server, stack));
            }
        }
        // o que os moldes gastaram ficou com zero na casa
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.isEmpty() && stack != ItemStack.EMPTY) this.inventory.setItem(slot, ItemStack.EMPTY);
        }
        boolean nowWorking = !buffers.isEmpty();
        if (nowWorking != working) {
            setActive(nowWorking);
            sync(server);
        }
    }

    private void sync(ServerLevel server) {
        BlockState state = getBlockState();
        server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    /** O que um molde fez numa rodada: o resultado primeiro, depois o que a receita devolve ({@code OutputBuffer}). */
    private record Buffer(List<ItemStack> results, int pattern) {}

    /** {@code craftRecipes}: cada molde, na ordem, faz a receita uma vez se puder. */
    private List<Buffer> craft(ServerLevel server) {
        List<Buffer> buffers = new ArrayList<>();
        long cost = Voltages.energy(CONSUMPTION);
        for (int pattern = 0; pattern < PATTERNS; pattern++) {
            List<Query> queries = queries(server, pattern);
            ItemStack output = this.patterns.getItem(pattern * PATTERN_SIZE + GRID).copy();
            if (output.isEmpty() || !canInsertOnto(FIRST_OUTPUT_SLOT + pattern, output) || queries == null) continue;
            List<ItemStack> available = new ArrayList<>();
            for (Buffer buffer : buffers) available.addAll(buffer.results());
            for (int slot = 0; slot < SLOTS; slot++) {
                ItemStack stack = this.inventory.getItem(slot);
                if (!stack.isEmpty()) available.add(stack);
            }
            if (!consume(queries, available, false, null) || this.stored < cost) continue;
            this.stored -= cost;
            Sources sources = new Sources(grid(pattern));
            consume(queries, available, true, sources);
            List<ItemStack> results = new ArrayList<>();
            results.add(output);
            RecipeHolder<CraftingRecipe> recipe = this.recipes[pattern];
            if (recipe != null) {
                CraftingInput.Positioned positioned = CraftingInput.ofPositioned(3, 3, sources.grid());
                CraftingInput grid = positioned.input();
                NonNullList<ItemStack> remaining = recipe.value().getRemainingItems(grid);
                for (int i = 0; i < remaining.size(); i++) {
                    // desvio: o IE compara a casa recortada com a da grade inteira; aqui a casa volta para a grade
                    int slot = (positioned.top() + i / grid.width()) * 3 + positioned.left() + i % grid.width();
                    if (!sources.fromFluid()[slot] && !remaining.get(i).isEmpty()) results.add(remaining.get(i));
                }
            }
            buffers.add(new Buffer(results, pattern));
            setChanged();
        }
        return buffers;
    }

    /**
     * {@code outputStack}: o que não serve de ingrediente vai primeiro para fora; o resultado fica (o que sobrou dele)
     * na casa de saída do molde, e o que a receita devolve, na primeira casa onde couber.
     */
    private void output(ServerLevel server, ItemStack output, int pattern, boolean main) {
        if (output.isEmpty()) return;
        if (!isRecipeIngredient(output, pattern)) {
            output = insertOutside(server, output);
            if (output.isEmpty()) return;
        }
        if (main) {
            tryInsertOnto(FIRST_OUTPUT_SLOT + pattern, output);
            return;
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            if (tryInsertOnto(slot, output)) return;
        }
    }

    /** {@code isRecipeIngredient}: se algum item da grade do molde {@code pattern} em diante (ou de todos) é do mesmo item. */
    public boolean isRecipeIngredient(ItemStack stack, int pattern) {
        if (stack.isEmpty()) return false;
        for (int p = this.recursive ? 0 : pattern; p < PATTERNS; p++) {
            for (int i = 0; i < GRID; i++) {
                ItemStack ghost = this.patterns.getItem(p * PATTERN_SIZE + i);
                if (!ghost.isEmpty() && ItemStack.isSameItem(ghost, stack)) return true;
            }
        }
        return false;
    }

    private boolean tryInsertOnto(int slot, ItemStack stack) {
        if (!canInsertOnto(slot, stack)) return false;
        ItemStack present = this.inventory.getItem(slot);
        if (present.isEmpty()) this.inventory.setItem(slot, stack);
        else present.grow(stack.getCount());
        this.inventory.setChanged();
        return true;
    }

    private boolean canInsertOnto(int slot, ItemStack stack) {
        ItemStack existing = this.inventory.getItem(slot);
        if (existing.isEmpty()) return true;
        return ItemStack.isSameItemSameComponents(stack, existing) && existing.getCount() + stack.getCount() <= existing.getMaxStackSize();
    }

    /** Põe no que estiver atrás da esteira de trás; devolve o que não coube (sem nada lá, tudo). */
    private ItemStack insertOutside(ServerLevel server, ItemStack stack) {
        if (stack.isEmpty()) return stack;
        Storage<ItemVariant> target = ItemStorage.SIDED.find(server, world(OUTPUT_TARGET), facing().getOpposite());
        if (target == null) return stack;
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            transaction.commit();
            if (moved <= 0) return stack;
            return moved >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - (int) moved);
        }
    }

    // --- moldes e consultas ---

    /** As nove casas da grade do molde (cópias). */
    private List<ItemStack> grid(int pattern) {
        List<ItemStack> grid = new ArrayList<>(GRID);
        for (int i = 0; i < GRID; i++) grid.add(this.patterns.getItem(pattern * PATTERN_SIZE + i).copy());
        return grid;
    }

    /** {@code recalculateOutput}: procura a receita da grade e põe o resultado na décima casa do molde. */
    public void recalculate(int pattern) {
        if (!(this.level instanceof ServerLevel server)) return;
        CraftingInput input = CraftingInput.of(3, 3, grid(pattern));
        Optional<RecipeHolder<CraftingRecipe>> recipe = input.isEmpty() ? Optional.empty()
                : server.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, server);
        this.recipes[pattern] = recipe.orElse(null);
        this.known[pattern] = true;
        this.patterns.setItem(pattern * PATTERN_SIZE + GRID, recipe.map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY));
    }

    /** Limpa a grade do molde (o botão pequeno debaixo dela). */
    public void clearPattern(int pattern) {
        for (int i = 0; i < PATTERN_SIZE; i++) this.patterns.setItem(pattern * PATTERN_SIZE + i, ItemStack.EMPTY);
        recalculate(pattern);
    }

    /**
     * Uma consulta: o ingrediente (de rótulo), o item exato da grade, ou fluido de um tanque ({@code RecipeQuery} e as
     * do IE: {@code IngredientRecipeQuery}, {@code ItemStackRecipeQuery}, {@code FluidStackRecipeQuery}).
     */
    record Query(@Nullable Ingredient ingredient, ItemStack stack, @Nullable FluidVariant fluid, long fluidAmount) {
        boolean isFluid() {
            return this.fluid != null;
        }

        int count() {
            return this.fluid != null || this.ingredient != null ? 1 : this.stack.getCount();
        }

        boolean matches(ItemStack candidate) {
            if (this.fluid != null) return containsFluid(candidate, this.fluid, this.fluidAmount);
            if (this.ingredient != null) return this.ingredient.test(candidate);
            return ItemStack.isSameItemSameComponents(this.stack, candidate);
        }
    }

    /** As consultas do molde ({@code DefaultAssemblerAdapter.getQueriedInputs}), ou nada se ele não tem receita. */
    private @Nullable List<Query> queries(ServerLevel server, int pattern) {
        if (!this.known[pattern]) recalculate(pattern);
        RecipeHolder<CraftingRecipe> holder = this.recipes[pattern];
        if (holder == null) return null;
        CraftingRecipe recipe = holder.value();
        CraftingInput input = CraftingInput.of(3, 3, grid(pattern));
        List<ItemStack> items = input.items();
        NonNullList<ItemStack> remains = recipe.getRemainingItems(input);
        PlacementInfo placement = recipe.placementInfo();
        int[] assignment = placement.isImpossibleToPlace() ? null : assign(items, placement.ingredients());
        List<Query> queries = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            ItemStack remain = i < remains.size() ? remains.get(i) : ItemStack.EMPTY;
            Query query;
            if (assignment != null) query = assignment[i] < 0 ? null : fromIngredient(placement.ingredients().get(assignment[i]), remain);
            else query = fromStack(items.get(i), remain);
            if (query != null) queries.add(query);
        }
        return queries;
    }

    /**
     * {@code RecipeMatcher.findMatches}: a que ingrediente cada item da grade corresponde (-1 nas casas vazias), ou nada se
     * não há um para cada.
     */
    static int @Nullable [] assign(List<ItemStack> items, List<Ingredient> ingredients) {
        int filled = 0;
        for (ItemStack item : items) if (!item.isEmpty()) filled++;
        if (filled != ingredients.size()) return null;
        int[] ownerOf = new int[ingredients.size()];
        Arrays.fill(ownerOf, -1);
        for (int i = 0; i < items.size(); i++) {
            if (!items.get(i).isEmpty() && !augment(i, items, ingredients, ownerOf, new boolean[ingredients.size()])) return null;
        }
        int[] assignment = new int[items.size()];
        Arrays.fill(assignment, -1);
        for (int ingredient = 0; ingredient < ownerOf.length; ingredient++) assignment[ownerOf[ingredient]] = ingredient;
        return assignment;
    }

    private static boolean augment(int item, List<ItemStack> items, List<Ingredient> ingredients, int[] ownerOf, boolean[] seen) {
        for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
            if (seen[ingredient] || !ingredients.get(ingredient).test(items.get(item))) continue;
            seen[ingredient] = true;
            if (ownerOf[ingredient] < 0 || augment(ownerOf[ingredient], items, ingredients, ownerOf, seen)) {
                ownerOf[ingredient] = item;
                return true;
            }
        }
        return false;
    }

    /**
     * {@code createQueryFromIngredient}: um balde cheio que a receita devolve vazio vira 1.000 CL do fluido dele; o resto,
     * o próprio ingrediente.
     */
    private static @Nullable Query fromIngredient(Ingredient ingredient, ItemStack remain) {
        if (ingredient.isEmpty()) return null;
        if (remain.is(Items.BUCKET)) {
            Optional<Item> bucket = ingredient.items().map(Holder::value).filter(item -> item instanceof BucketItem).findFirst();
            if (bucket.isPresent()) {
                ItemStackTemplate back = bucket.get().getCraftingRemainder();
                if (back != null && back.typeHolder().value() == Items.BUCKET && ((BucketItem) bucket.get()).getContent() != Fluids.EMPTY) {
                    return new Query(null, ItemStack.EMPTY, FluidVariant.of(((BucketItem) bucket.get()).getContent()), FluidConstants.BUCKET);
                }
            }
        }
        return new Query(ingredient, ItemStack.EMPTY, null, 0);
    }

    /** {@code createQueryFromItemStack}: o que tem fluido dentro vira consulta do fluido; o resto, o item exato. */
    private static @Nullable Query fromStack(ItemStack stack, ItemStack remain) {
        if (stack.isEmpty()) return null;
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        if (storage != null) {
            for (StorageView<FluidVariant> view : storage) {
                if (!view.isResourceBlank() && view.getAmount() > 0) return new Query(null, ItemStack.EMPTY, view.getResource(), view.getAmount());
            }
        }
        return new Query(null, stack.copy(), null, 0);
    }

    /** Se o item tem pelo menos {@code amount} do fluido dentro ({@code FluidUtil.getFluidContained(...).containsFluid}). */
    private static boolean containsFluid(ItemStack stack, FluidVariant fluid, long amount) {
        if (stack.isEmpty()) return false;
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        if (storage == null) return false;
        for (StorageView<FluidVariant> view : storage) {
            if (view.getResource().equals(fluid) && view.getAmount() >= amount) return true;
        }
        return false;
    }

    /** De onde veio cada casa da grade numa receita feita: o item gasto, ou fluido ({@code RecipeInputSources}). */
    private record Sources(List<ItemStack> grid, boolean[] fromFluid) {
        Sources(List<ItemStack> grid) {
            this(grid, new boolean[GRID]);
        }

        /** A casa da grade da consulta {@code query}: a de mesma ordem entre as casas cheias. */
        int slotFor(int query) {
            for (int slot = 0; slot < this.grid.size(); slot++) {
                if (!this.grid.get(slot).isEmpty() && --query < 0) return slot;
            }
            return 0;
        }
    }

    /**
     * {@code consumeIngredients}: cada consulta, na ordem, de fluido nos tanques ou de itens das pilhas. Sem
     * {@code doConsume}, só conta, em cópias.
     */
    private boolean consume(List<Query> queries, List<ItemStack> stacks, boolean doConsume, @Nullable Sources sources) {
        if (!doConsume) {
            List<ItemStack> copies = new ArrayList<>(stacks.size());
            for (ItemStack stack : stacks) copies.add(stack.copy());
            stacks = copies;
        }
        long[] amounts = new long[this.tanks.size()];
        for (int i = 0; i < amounts.length; i++) amounts[i] = this.tanks.get(i).amount;
        for (int i = 0; i < queries.size(); i++) {
            Query query = queries.get(i);
            if (query.isFluid() && consumeFluid(amounts, i, query, sources)) continue;
            int left = query.count();
            for (ItemStack next : stacks) left -= consumeItem(left, i, next, query, sources);
            if (left > 0) return false;
        }
        if (doConsume) {
            for (int i = 0; i < amounts.length; i++) {
                SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
                tank.amount = amounts[i];
                if (tank.amount <= 0) {
                    tank.amount = 0;
                    tank.variant = FluidVariant.blank();
                }
            }
        }
        return true;
    }

    private boolean consumeFluid(long[] amounts, int index, Query query, @Nullable Sources sources) {
        for (int i = 0; i < amounts.length; i++) {
            SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
            if (tank.isResourceBlank() || !tank.variant.equals(query.fluid()) || amounts[i] < query.fluidAmount()) continue;
            amounts[i] -= query.fluidAmount();
            if (sources != null) sources.fromFluid()[sources.slotFor(index)] = true;
            return true;
        }
        return false;
    }

    private static int consumeItem(int max, int index, ItemStack next, Query query, @Nullable Sources sources) {
        if (max <= 0 || next.isEmpty() || !query.matches(next)) return 0;
        int taken = Math.min(max, next.getCount());
        ItemStack forGrid = next.split(taken);
        if (sources != null) sources.grid().set(sources.slotFor(index), forGrid);
        return taken;
    }

    // --- itens e fluidos ---

    /** Canos e o shift-clique só põem nas dezoito casas de ingredientes. */
    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return slot < BUFFER_SLOTS;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    /**
     * O que entra pela esteira da frente. Desvio: no IE entra em qualquer das 21 casas, saídas inclusive, e um item
     * estranho numa saída trava o molde dela; aqui, só nas dezoito de ingredientes.
     */
    public Storage<ItemVariant> insertion() {
        return slots(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17);
    }

    /** O que entra pelo andaime de baixo da frente: os tanques. */
    public Storage<FluidVariant> fluidInput() {
        return this.fluidInput;
    }

    /**
     * {@code ArrayFluidHandler.fill}: o fluido vai só para o tanque que já tem o mesmo; sem nenhum, para o primeiro que
     * aceitar.
     */
    private final class FluidInput implements InsertionOnlyStorage<FluidVariant> {
        @Override
        public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            for (SingleVariantStorage<FluidVariant> tank : tanks) {
                if (!tank.isResourceBlank() && tank.variant.equals(resource)) return tank.insert(resource, maxAmount, transaction);
            }
            for (SingleVariantStorage<FluidVariant> tank : tanks) {
                long filled = tank.insert(resource, maxAmount, transaction);
                if (filled > 0) return filled;
            }
            return 0;
        }
    }

    public FluidVariant fluid(int tank) {
        return this.tanks.get(tank).variant;
    }

    public long fluidAmount(int tank) {
        return this.tanks.get(tank).amount;
    }

    /** Para as provas e a cena: enche o tanque. */
    public void setFluid(int tank, FluidVariant fluid, long amount) {
        SingleVariantStorage<FluidVariant> storage = this.tanks.get(tank);
        storage.variant = amount <= 0 ? FluidVariant.blank() : fluid;
        storage.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    public SimpleContainer patterns() {
        return this.patterns;
    }

    public boolean recursive() {
        return this.recursive;
    }

    public void toggleRecursive() {
        this.recursive = !this.recursive;
        setChanged();
    }

    // --- redstone, comparador ---

    public boolean enabled() {
        if (this.level == null) return false;
        boolean signal = false;
        for (BlockPos port : REDSTONE) signal |= this.level.hasNeighborSignal(world(port));
        return this.redstoneInverted == signal;
    }

    @Override
    public boolean isRedstonePart(BlockPos local) {
        return REDSTONE.contains(local);
    }

    @Override
    public boolean redstoneEnables() {
        return this.redstoneInverted;
    }

    @Override
    public void toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
    }

    /** Nas engenharias de redstone, o quanto as dezoito casas de ingredientes estão cheias. */
    @Override
    public int comparator(BlockPos local) {
        if (!REDSTONE.contains(local)) return 0;
        float fill = 0.0F;
        boolean any = false;
        for (int slot = 0; slot < BUFFER_SLOTS; slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            fill += (float) stack.getCount() / Math.min(64, stack.getMaxStackSize());
            any = true;
        }
        return Mth.floor(fill / BUFFER_SLOTS * 14.0F) + (any ? 1 : 0);
    }

    // --- energia ---

    public EnergySink energy() {
        return this.input;
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.clamp(energy, 0L, CAPACITY);
        setChanged();
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, CAPACITY - stored);
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power <= 0) return;
            stored += Math.min(power, CAPACITY - stored);
            setChanged();
        }
    }

    // --- tela ---

    public ContainerData data() {
        return this.data;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AssemblerMenu(id, inventory, this);
    }

    // --- cliente ---

    @Override
    public void clientTick() {
        if (isActive()) clientSound.accept(this);
    }

    public boolean working() {
        return isActive();
    }

    /** De onde sai o som: o meio da estrutura ({@code toAbsolute(1.5, 1.5, 1.5)}). */
    public Vec3 soundPosition() {
        return block().structure().toWorld(this.worldPosition, facing(), new Vec3(1.5, 1.5, 1.5));
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    // --- salvar ---

    private static final String[] TANK_KEYS = {"Tank0", "Tank1", "Tank2"};

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("Recursive", this.recursive);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        for (int slot = 0; slot < this.patterns.getContainerSize(); slot++) {
            ItemStack stack = this.patterns.getItem(slot);
            if (!stack.isEmpty()) output.store("Pattern" + slot, ItemStack.CODEC, stack);
        }
        for (int i = 0; i < this.tanks.size(); i++) {
            SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
            if (tank.amount > 0) output.store(TANK_KEYS[i], StoredFluid.CODEC, new StoredFluid(tank.variant, tank.amount));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.recursive = input.getBooleanOr("Recursive", false);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        for (int slot = 0; slot < this.patterns.getContainerSize(); slot++) {
            this.patterns.setItem(slot, input.read("Pattern" + slot, ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
        Arrays.fill(this.known, false);
        for (int i = 0; i < this.tanks.size(); i++) {
            SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
            StoredFluid fluid = input.read(TANK_KEYS[i], StoredFluid.CODEC).orElse(null);
            tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
            tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** Interface de máquina ({@code mifHandler} do IE): as casas, os três tanques, o que está no armazém que recebe a saída (como no IE) e a energia; sem "ligada". */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, 0, SLOTS)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("assembler/tank_0", () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tanks.get(0))),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("assembler/tank_1", () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tanks.get(1))),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("assembler/tank_2", () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tanks.get(2))),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_OUTPUT, () -> this.level == null ? 0.0
                    : net.industrialnexus.steelworks.logic.MachineInterface.itemFill(net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(this.level, world(OUTPUT_TARGET), facing().getOpposite()))),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
