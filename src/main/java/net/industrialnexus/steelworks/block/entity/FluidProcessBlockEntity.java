package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * O corpo comum da espremedora e do fermentador de etanol ({@code SqueezerLogic} e {@code FermenterLogic} do IE): oito
 * casas de entrada, cada item com receita vira um processo de 80 ticks (até oito ao mesmo tempo); o fluido vai para o
 * tanque de 24 baldes e o item, para a casa de saída. A cada tick o tanque enche um balde vazio e empurra até um balde
 * para quem estiver à direita do cano de baixo; a cada 8 ticks um item da saída vai para o inventário no vão à direita
 * das cubas.
 */
public abstract class FluidProcessBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 1);
    public static final BlockPos REDSTONE = new BlockPos(2, 1, 2);
    public static final BlockPos ITEM_INPUT = new BlockPos(0, 1, 0);
    public static final BlockPos ENERGY = new BlockPos(0, 1, 2);
    /** Casa que dá a saída de itens pela direita, e o vão onde fica quem recebe. */
    public static final BlockPos ITEM_OUTPUT = new BlockPos(1, 1, 1);
    public static final BlockPos ITEM_TARGET = new BlockPos(2, 1, 1);
    /** O cano da direita, que dá o fluido pela direita, e a casa de fora onde fica quem recebe. */
    public static final BlockPos FLUID_OUTPUT = new BlockPos(2, 0, 1);
    public static final BlockPos FLUID_TARGET = new BlockPos(3, 0, 1);
    public static final int INPUTS = 8;
    public static final int OUTPUT_SLOT = 8;
    public static final int CONTAINER_IN = 9;
    public static final int CONTAINER_OUT = 10;
    public static final int SLOTS = 11;
    public static final long CAPACITY = Voltages.energy(16_000);
    public static final long TANK = 24 * FluidConstants.BUCKET;
    public static final int MAX_QUEUE = 8;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_FLUID = 1;
    public static final int DATA_AMOUNT = 2;
    public static final int DATA_COUNT = 3;

    /** Um processo na fila: a receita, a casa de onde sai a entrada e o tick em que está. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("recipe").forGetter(p -> p.recipe),
                Codec.INT.fieldOf("slot").forGetter(p -> p.slot),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, Process::new));

        final Identifier recipe;
        final int slot;
        int tick;

        Process(Identifier recipe, int slot, int tick) {
            this.recipe = recipe;
            this.slot = slot;
            this.tick = tick;
        }
    }

    private List<Process> queue = new ArrayList<>();
    private long stored;
    private boolean redstoneInverted;
    private int lastComparator = -1;
    private boolean lastActive;
    private final Input input = new Input();
    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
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
    private final Storage<FluidVariant> drainOnly = FilteringStorage.extractOnlyOf(this.tank);
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> (int) (stored / Voltages.energy(1));
                case DATA_FLUID -> tank.isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
                case DATA_AMOUNT -> (int) (tank.amount * 1000 / FluidConstants.BUCKET);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected FluidProcessBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, SLOTS);
    }

    /** A receita da máquina para o item da casa de entrada. */
    protected abstract SWRecipes.@Nullable Squeezer recipe(ItemStack stack);

    /** A receita de um processo guardado na fila. */
    protected abstract SWRecipes.@Nullable Squeezer recipe(Identifier id);

    /**
     * O fermentador só enfileira e despeja com a redstone deixando ({@code FermenterLogic.tickServer}); a espremedora
     * despeja sempre e só para os processos.
     */
    protected boolean outputsNeedRedstone() {
        return false;
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean active = false;
        if (enabled()) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                SWRecipes.Squeezer recipe = recipe(process.recipe);
                if (recipe == null) {
                    iterator.remove();
                    continue;
                }
                if (!canProcess(recipe)) continue;
                this.stored -= perTick(recipe);
                process.tick++;
                active = true;
                if (process.tick >= SWRecipes.Squeezer.TIME) {
                    finish(recipe, process.slot);
                    iterator.remove();
                }
            }
            if (active) setChanged();
        }
        if (!outputsNeedRedstone() || enabled()) {
            enqueue();
            if (server.getGameTime() % 8 == 0) pushItem(server);
            pushFluid(server);
        }
        int comparator = comparator(REDSTONE);
        if (comparator != this.lastComparator) {
            this.lastComparator = comparator;
            server.updateNeighbourForOutputSignal(world(REDSTONE), getBlockState().getBlock());
        }
        if (active != this.lastActive) {
            this.lastActive = active;
            setActive(active);
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private static long perTick(SWRecipes.Squeezer recipe) {
        return Voltages.energy(recipe.energy()) / SWRecipes.Squeezer.TIME;
    }

    /** {@code canProcess}: energia para o tick, lugar para o item na saída e para o fluido inteiro no tanque. */
    private boolean canProcess(SWRecipes.Squeezer recipe) {
        if (this.stored < perTick(recipe)) return false;
        if (recipe.result() != null) {
            ItemStack out = this.inventory.getItem(OUTPUT_SLOT);
            ItemStack made = recipe.result().stack();
            if (!out.isEmpty() && (!ItemStack.isSameItemSameComponents(out, made) || out.getCount() + made.getCount() > out.getMaxStackSize())) return false;
        }
        if (recipe.fluid() != null) {
            FluidVariant variant = FluidVariant.of(recipe.fluid());
            if (!this.tank.isResourceBlank() && !this.tank.variant.equals(variant)) return false;
            if (this.tank.amount + recipe.droplets() > TANK) return false;
        }
        return true;
    }

    /** {@code processFinish}: o item na saída, o fluido no tanque, e a entrada gasta da casa de onde veio. */
    private void finish(SWRecipes.Squeezer recipe, int slot) {
        if (recipe.result() != null) {
            ItemStack out = this.inventory.getItem(OUTPUT_SLOT);
            if (out.isEmpty()) this.inventory.setItem(OUTPUT_SLOT, recipe.result().stack());
            else out.grow(recipe.result().count());
        }
        if (recipe.fluid() != null) {
            this.tank.variant = FluidVariant.of(recipe.fluid());
            this.tank.amount = Math.min(TANK, this.tank.amount + recipe.droplets());
        }
        ItemStack in = this.inventory.getItem(slot);
        if (!in.isEmpty() && recipe.input().test().test(in)) in.shrink(recipe.input().count());
        setChanged();
    }

    /**
     * {@code enqueueProcesses}: com energia e lugar na fila, cada casa (das menos usadas para as mais usadas) com mais
     * itens do que processos dela já na fila põe mais um processo.
     */
    private void enqueue() {
        if (this.stored <= 0 || this.queue.size() >= MAX_QUEUE) return;
        int[] used = new int[INPUTS];
        for (Process process : this.queue) if (process.slot < INPUTS) used[process.slot]++;
        Integer[] preferred = {0, 1, 2, 3, 4, 5, 6, 7};
        Arrays.sort(preferred, Comparator.comparingInt(slot -> used[slot]));
        for (int slot : preferred) {
            if (this.queue.size() >= MAX_QUEUE) break;
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.getCount() <= used[slot]) continue;
            ItemStack rest = stack.copyWithCount(stack.getCount() - used[slot]);
            SWRecipes.Squeezer recipe = recipe(rest);
            if (recipe == null || !recipe.input().matches(rest)) continue;
            this.queue.add(new Process(recipe.id(), slot, 0));
            used[slot]++;
            setChanged();
        }
    }

    /** {@code handleItemOutput}: um item da saída para o inventário no vão à direita das cubas. */
    private void pushItem(ServerLevel server) {
        ItemStack out = this.inventory.getItem(OUTPUT_SLOT);
        if (out.isEmpty()) return;
        Direction right = facing().getCounterClockWise();
        Storage<ItemVariant> target = ItemStorage.SIDED.find(server, world(ITEM_TARGET), right.getOpposite());
        if (target == null) return;
        try (Transaction transaction = Transaction.openOuter()) {
            if (target.insert(ItemVariant.of(out), 1, transaction) == 1) {
                transaction.commit();
                out.shrink(1);
                setChanged();
            }
        }
    }

    /** {@code multiblockFluidOutput}: enche um balde vazio, depois empurra até um balde para quem está à direita. */
    private void pushFluid(ServerLevel server) {
        if (this.tank.amount <= 0) return;
        ItemStack empty = this.inventory.getItem(CONTAINER_IN);
        Fluid fluid = this.tank.variant.getFluid();
        var bucketKey = fluid.getBucket();
        net.minecraft.world.item.Item bucket = bucketKey == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(bucketKey);
        if (empty.is(Items.BUCKET) && this.tank.amount >= FluidConstants.BUCKET && bucket != Items.AIR
                && this.inventory.getItem(CONTAINER_OUT).isEmpty()) {
            empty.shrink(1);
            this.inventory.setItem(CONTAINER_OUT, new ItemStack(bucket));
            this.tank.amount -= FluidConstants.BUCKET;
            if (this.tank.amount <= 0) this.tank.variant = FluidVariant.blank();
            setChanged();
        }
        if (this.tank.amount <= 0) return;
        Direction right = facing().getCounterClockWise();
        Storage<FluidVariant> target = FluidStorage.SIDED.find(server, world(FLUID_TARGET), right.getOpposite());
        if (target == null) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = target.insert(this.tank.variant, Math.min(this.tank.amount, FluidConstants.BUCKET), transaction);
            if (moved > 0) {
                transaction.commit();
                this.tank.amount -= moved;
                if (this.tank.amount <= 0) this.tank.variant = FluidVariant.blank();
                setChanged();
            }
        }
    }

    public int queueSize() {
        return this.queue.size();
    }

    // --- redstone, comparador ---

    public boolean enabled() {
        return this.level != null && this.redstoneInverted == this.level.hasNeighborSignal(world(REDSTONE));
    }

    @Override
    public boolean isRedstonePart(BlockPos local) {
        return local.equals(REDSTONE);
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

    /** {@code calcRedstoneFromInventory(8, ...)}: quanto as casas de entrada estão cheias, na engenharia de redstone. */
    @Override
    public int comparator(BlockPos local) {
        if (!local.equals(REDSTONE)) return 0;
        float fill = 0.0F;
        boolean any = false;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack stack = this.inventory.getItem(i);
            if (stack.isEmpty()) continue;
            fill += (float) stack.getCount() / Math.min(this.inventory.getMaxStackSize(), stack.getMaxStackSize());
            any = true;
        }
        return Mth.floor(fill / INPUTS * 14.0F) + (any ? 1 : 0);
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
            stored = Math.min(CAPACITY, stored + power);
            setChanged();
        }
    }

    // --- canos, fluido e tela ---

    /** O que canos põem nos barris de trás: as oito casas de entrada. */
    public Storage<ItemVariant> insertion() {
        return slots(0, 1, 2, 3, 4, 5, 6, 7);
    }

    /** O que canos tiram pela direita dos barris: a casa de saída. */
    public Storage<ItemVariant> extraction() {
        return slots(OUTPUT_SLOT);
    }

    /** O tanque visto de fora: só sai. */
    public Storage<FluidVariant> fluidOutput() {
        return this.drainOnly;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long fluidAmount() {
        return this.tank.amount;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        if (slot < INPUTS) return true;
        return slot == CONTAINER_IN && stack.is(Items.BUCKET);
    }

    @Override
    protected boolean canExtract(int slot) {
        return slot == OUTPUT_SLOT || slot == CONTAINER_OUT;
    }

    public ContainerData data() {
        return this.data;
    }

    // --- cliente ---

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
        if (this.tank.amount > 0) output.store("Tank", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
        StoredFluid fluid = input.read("Tank", StoredFluid.CODEC).orElse(null);
        this.tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
        this.tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
    }

    /** Para as provas: o fluido já pronto no tanque. */
    public void setFluid(Fluid fluid, long amount) {
        this.tank.variant = amount <= 0 || fluid == Fluids.EMPTY ? FluidVariant.blank() : FluidVariant.of(fluid);
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, as casas de entrada, a de saída, o tanque e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, 0, OUTPUT_SLOT)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_OUTPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, OUTPUT_SLOT, OUTPUT_SLOT + 1)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.FLUID_OUTPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tank)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
