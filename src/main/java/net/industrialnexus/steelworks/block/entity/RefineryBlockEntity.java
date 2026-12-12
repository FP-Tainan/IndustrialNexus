package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.menu.RefineryMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * Refinaria ({@code RefineryLogic} do IE): dois tanques de entrada de 24 baldes, enchidos pelos canos das pontas da
 * fileira de baixo, e um de saída. A cada tique, com uma receita que case os dois tanques e o catalisador na tela, gasta
 * os fluidos e a energia da receita e enche a saída; o catalisador não se gasta. A saída despeja até um balde por tique
 * para quem estiver na frente da engenharia pesada de baixo (a fileira z 2 é a frente), e enche um balde vazio na tela.
 */
public class RefineryBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(2, 1, 2);
    public static final BlockPos REDSTONE = new BlockPos(4, 1, 2);
    public static final BlockPos ENERGY = new BlockPos(2, 1, 0);
    /** Os canos das pontas: o da esquerda (x 0) põe no tanque da esquerda pelo balde, o da direita no da direita. */
    public static final BlockPos LEFT_INPUT = new BlockPos(0, 0, 1);
    public static final BlockPos RIGHT_INPUT = new BlockPos(4, 0, 1);
    /** A engenharia pesada de baixo dá a saída pela face da frente (+z), para a casa de fora. */
    public static final BlockPos OUTPUT = new BlockPos(2, 0, 2);
    public static final BlockPos OUTPUT_TARGET = new BlockPos(2, 0, 3);
    public static final int CATALYST = 0;
    public static final int CONTAINER_IN = 1;
    public static final int CONTAINER_OUT = 2;
    public static final int SLOTS = 3;
    public static final long CAPACITY = Voltages.energy(16_000);
    public static final long TANK = 24 * FluidConstants.BUCKET;
    public static final int DATA_ENERGY = 0;
    /** Por tanque (esquerda, direita, saída): id do fluido e mB. */
    public static final int DATA_TANKS = 1;
    public static final int DATA_COUNT = 7;

    /** O ronco da refinaria trabalhando ({@code MultiblockSound} do IE), ligado pelo cliente. */
    public static Consumer<RefineryBlockEntity> clientSound = refinery -> {};

    private final SingleVariantStorage<FluidVariant> left = tank(), right = tank(), output = tank();
    private final List<SingleVariantStorage<FluidVariant>> tanks = List.of(this.left, this.right, this.output);
    private final Storage<FluidVariant> inputs = FilteringStorage.insertOnlyOf(new CombinedStorage<>(List.of(this.left, this.right)));
    private final Storage<FluidVariant> drainOnly = FilteringStorage.extractOnlyOf(this.output);
    private long stored;
    private boolean redstoneInverted;
    private boolean lastActive;
    private final Input input = new Input();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_ENERGY) return (int) (stored / Voltages.energy(1));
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

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.REFINERY.get(), pos, state, SLOTS);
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
        boolean active = false;
        if (enabled() && this.stored > 0) {
            SWRecipes.Refinery recipe = SWRecipes.refinery(fluidOf(this.left), fluidOf(this.right), this.inventory.getItem(CATALYST));
            if (recipe != null && canProcess(recipe)) {
                process(recipe);
                active = true;
            }
        }
        pushFluid(server);
        if (active != this.lastActive) {
            this.lastActive = active;
            setActive(active);
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private static @Nullable FluidVariant fluidOf(SingleVariantStorage<FluidVariant> tank) {
        return tank.isResourceBlank() || tank.amount <= 0 ? null : tank.variant;
    }

    /** O tanque de entrada que tem o fluido (com os componentes da receita), com pelo menos a quantidade pedida. */
    private @Nullable SingleVariantStorage<FluidVariant> holding(FluidVariant fluid, int millibuckets) {
        long needed = SWRecipes.Refinery.droplets(millibuckets);
        for (SingleVariantStorage<FluidVariant> tank : List.of(this.left, this.right)) {
            if (SWRecipes.fluidMatches(fluid, tank.variant) && tank.amount >= needed) return tank;
        }
        return null;
    }

    /** {@code canProcess}: energia para o tique, os fluidos nas quantidades da receita e lugar na saída. */
    private boolean canProcess(SWRecipes.Refinery recipe) {
        if (this.stored < Voltages.energy(recipe.energy())) return false;
        SingleVariantStorage<FluidVariant> first = holding(recipe.input0(), recipe.amount0());
        if (first == null) return false;
        if (recipe.input1() != null) {
            SingleVariantStorage<FluidVariant> second = holding(recipe.input1(), recipe.amount1());
            if (second == null || second == first) return false;
        }
        FluidVariant made = recipe.result();
        if (!this.output.isResourceBlank() && !this.output.variant.equals(made)) return false;
        return this.output.amount + SWRecipes.Refinery.droplets(recipe.resultAmount()) <= TANK;
    }

    private void process(SWRecipes.Refinery recipe) {
        this.stored -= Voltages.energy(recipe.energy());
        drain(holding(recipe.input0(), recipe.amount0()), recipe.amount0());
        if (recipe.input1() != null) drain(holding(recipe.input1(), recipe.amount1()), recipe.amount1());
        this.output.variant = recipe.result();
        this.output.amount += SWRecipes.Refinery.droplets(recipe.resultAmount());
        setChanged();
    }

    private static void drain(@Nullable SingleVariantStorage<FluidVariant> tank, int millibuckets) {
        if (tank == null) return;
        tank.amount -= SWRecipes.Refinery.droplets(millibuckets);
        if (tank.amount <= 0) {
            tank.amount = 0;
            tank.variant = FluidVariant.blank();
        }
    }

    /** {@code multiblockFluidOutput}: enche um balde vazio, depois empurra até um balde para quem está na frente. */
    private void pushFluid(ServerLevel server) {
        if (this.output.amount <= 0) return;
        ItemStack empty = this.inventory.getItem(CONTAINER_IN);
        Fluid fluid = this.output.variant.getFluid();
        var bucketKey = fluid.getBucket();
        net.minecraft.world.item.Item bucket = bucketKey == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(bucketKey);
        if (empty.is(Items.BUCKET) && this.output.amount >= FluidConstants.BUCKET && bucket != Items.AIR
                && this.inventory.getItem(CONTAINER_OUT).isEmpty()) {
            empty.shrink(1);
            this.inventory.setItem(CONTAINER_OUT, new ItemStack(bucket));
            drain(this.output, 1000);
            setChanged();
        }
        if (this.output.amount <= 0) return;
        Storage<FluidVariant> target = FluidStorage.SIDED.find(server, world(OUTPUT_TARGET), facing().getOpposite());
        if (target == null) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = target.insert(this.output.variant, Math.min(this.output.amount, FluidConstants.BUCKET), transaction);
            if (moved > 0) {
                transaction.commit();
                this.output.amount -= moved;
                if (this.output.amount <= 0) this.output.variant = FluidVariant.blank();
                setChanged();
            }
        }
    }

    // --- balde e canos ---

    /** {@code click}: com balde ou célula no cano de uma ponta, o tanque daquele lado; na engenharia pesada, a saída. */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        SingleVariantStorage<FluidVariant> tank = local.equals(LEFT_INPUT) ? this.left : local.equals(RIGHT_INPUT) ? this.right
                : local.equals(OUTPUT) ? this.output : null;
        if (tank == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return FluidStorageUtil.interactWithFluidStorage(tank, player, hand) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** O que os canos das pontas põem: o primeiro tanque de entrada que aceitar. */
    public Storage<FluidVariant> fluidInput() {
        return this.inputs;
    }

    /** A saída vista de fora: só sai. */
    public Storage<FluidVariant> fluidOutput() {
        return this.drainOnly;
    }

    public FluidVariant fluid(int tank) {
        return this.tanks.get(tank).variant;
    }

    public long fluidAmount(int tank) {
        return this.tanks.get(tank).amount;
    }

    /** Para as provas: um tanque já cheio de um fluido com componentes (a poção). */
    public void setFluid(int tank, FluidVariant variant, long amount) {
        SingleVariantStorage<FluidVariant> storage = this.tanks.get(tank);
        storage.variant = amount <= 0 ? FluidVariant.blank() : variant;
        storage.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    /** Para as provas e a cena: um tanque (0 esquerda, 1 direita, 2 saída) já cheio. */
    public void setFluid(int tank, Fluid fluid, long amount) {
        SingleVariantStorage<FluidVariant> storage = this.tanks.get(tank);
        storage.variant = amount <= 0 || fluid == Fluids.EMPTY ? FluidVariant.blank() : FluidVariant.of(fluid);
        storage.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    // --- redstone ---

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

    // --- tela ---

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return slot == CATALYST || (slot == CONTAINER_IN && stack.is(Items.BUCKET));
    }

    @Override
    protected boolean canExtract(int slot) {
        return slot == CONTAINER_OUT;
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RefineryMenu(id, inventory, this);
    }

    // --- cliente ---

    @Override
    public void clientTick() {
        clientSound.accept(this);
    }

    public boolean working() {
        return isActive();
    }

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

    private static final String[] TANK_KEYS = {"LeftIn", "RightIn", "Out"};

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        for (int i = 0; i < 3; i++) {
            SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
            if (tank.amount > 0) output.store(TANK_KEYS[i], StoredFluid.CODEC, new StoredFluid(tank.variant, tank.amount));
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        for (int i = 0; i < 3; i++) {
            SingleVariantStorage<FluidVariant> tank = this.tanks.get(i);
            StoredFluid fluid = input.read(TANK_KEYS[i], StoredFluid.CODEC).orElse(null);
            tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
            tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
        }
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, os dois tanques de entrada, o de saída e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("refinery/tank_left", () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.left)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("refinery/tank_right", () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.right)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.FLUID_OUTPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.output)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
