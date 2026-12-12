package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorageUtil;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.fluid.MultiFluidTank;
import net.industrialnexus.steelworks.menu.MixerMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Misturador ({@code MixerLogic} e {@code MixingProcess} do IE): oito casas de itens e um tanque de 8 baldes que guarda
 * vários fluidos. Com energia e lugar na fila, cada fluido do tanque que, com os itens das casas livres, faça uma receita
 * põe um processo na fila (até oito); as casas dele ficam presas até o fim. A cada tique o processo troca 1 mB do fluido
 * pelo resultado, e no fim gasta os itens. Com energia sobrando o processo anda até 8 tiques de uma vez
 * ({@code getMultipleProcessTicks}).
 *
 * <p>O tanque despeja até um balde por tique pelo cano da frente, na casa de fora: só o fluido de baixo, e só quando há
 * mais de um fluido ou nenhuma receita a fazer; ou, com o botão da tela, todos. Fluido entra pelo cano da esquerda, de
 * fora; itens, pelas chapas de trás; energia, por cima da engenharia leve da frente; a de redstone desliga.
 */
public class MixerBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 1);
    public static final BlockPos REDSTONE = new BlockPos(2, 1, 2);
    public static final BlockPos ENERGY = new BlockPos(0, 1, 2);
    /** O cano da esquerda, que recebe o fluido pela face de fora (a RIGHT do molde, −x). */
    public static final BlockPos FLUID_INPUT = new BlockPos(0, 0, 1);
    /** O cano da frente, que deixa tirar pela face da frente (+z), e a casa de fora onde fica quem recebe. */
    public static final BlockPos FLUID_OUTPUT = new BlockPos(1, 0, 2);
    public static final BlockPos OUTPUT_TARGET = new BlockPos(1, 0, 3);
    /** A chapa de trás do meio, por onde os itens entram (de qualquer lado). */
    public static final BlockPos ITEM_INPUT = new BlockPos(1, 1, 0);
    public static final int SLOTS = 8;
    public static final long CAPACITY = Voltages.energy(16_000);
    public static final long TANK = 8 * FluidConstants.BUCKET;
    public static final int MAX_QUEUE = 8;
    /** {@code MixerRecipe.getMultipleProcessTicks}. */
    public static final int EXTRA_TICKS = 7;
    /** Quantos fluidos a tela recebe. */
    public static final int SHOWN_FLUIDS = 6;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_OUTPUT_ALL = 1;
    /** Por casa: quanto falta do processo que a prende, em milésimos, ou -1 livre. */
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_TYPES = DATA_PROGRESS + SLOTS;
    /** Por fluido, do primeiro ao de baixo: id e mB. */
    public static final int DATA_FLUIDS = DATA_TYPES + 1;
    public static final int DATA_COUNT = DATA_FLUIDS + SHOWN_FLUIDS * 2;
    /** O botão da tela que troca entre despejar só o de baixo e todos. */
    public static final int BUTTON_OUTPUT_ALL = 0;

    /** O ronco do misturador trabalhando ({@code MultiblockSound} do IE), ligado pelo cliente. */
    public static Consumer<MixerBlockEntity> clientSound = mixer -> {};

    /** Um processo na fila: a receita, as casas presas, o tique em que está e os tiques extras que pode dar. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("recipe").forGetter(p -> p.recipe),
                Codec.INT.listOf().fieldOf("slots").forGetter(p -> Arrays.stream(p.slots).boxed().toList()),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick),
                Codec.INT.optionalFieldOf("extra", -1).forGetter(p -> p.extra)
        ).apply(i, (recipe, slots, tick, extra) -> new Process(recipe, slots.stream().mapToInt(Integer::intValue).toArray(), tick, extra)));

        final Identifier recipe;
        final int[] slots;
        int tick;
        int extra;
        boolean done;

        Process(Identifier recipe, int[] slots, int tick, int extra) {
            this.recipe = recipe;
            this.slots = slots;
            this.tick = tick;
            this.extra = extra;
        }
    }

    private List<Process> queue = new ArrayList<>();
    private final MultiFluidTank tank = new MultiFluidTank(TANK, this::tankChanged);
    private long stored;
    /** {@code AveragingEnergyStorage}: o que foi oferecido e o que saiu neste tique, e as médias. */
    private long tickInsert, tickExtract, averageInsert, averageExtract;
    private boolean outputAll;
    private boolean redstoneInverted;
    private boolean lastActive;
    private boolean tankDirty;
    private float agitator;
    private final Input input = new Input();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_ENERGY) return (int) (stored / Voltages.energy(1));
            if (index == DATA_OUTPUT_ALL) return outputAll ? 1 : 0;
            if (index >= DATA_PROGRESS && index < DATA_TYPES) return progress(index - DATA_PROGRESS);
            List<MultiFluidTank.Entry> fluids = tank.fluids();
            if (index == DATA_TYPES) return Math.min(fluids.size(), SHOWN_FLUIDS);
            int fluid = (index - DATA_FLUIDS) / 2;
            if (index < DATA_FLUIDS || fluid >= fluids.size() || fluid >= SHOWN_FLUIDS) return 0;
            MultiFluidTank.Entry entry = fluids.get(fluid);
            if ((index - DATA_FLUIDS) % 2 == 0) return BuiltInRegistries.FLUID.getId(entry.variant().getFluid());
            return (int) (entry.amount() * 1000 / FluidConstants.BUCKET);
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public MixerBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.MIXER.get(), pos, state, SLOTS);
    }

    private void tankChanged() {
        this.tankDirty = true;
        setChanged();
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        // updateAverage
        this.averageInsert = Math.round(this.averageInsert * 0.5 + this.tickInsert * 0.5);
        this.averageExtract = Math.round(this.averageExtract * 0.5 + this.tickExtract * 0.5);
        this.tickInsert = this.tickExtract = 0;
        boolean active = false;
        if (enabled()) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                SWRecipes.Mixer recipe = SWRecipes.mixer(process.recipe);
                if (recipe == null) {
                    iterator.remove();
                    continue;
                }
                if (canProcess(recipe)) {
                    processTick(process, recipe);
                    active = true;
                }
                if (process.done) iterator.remove();
            }
            if (active) setChanged();
        }
        boolean found = enqueue();
        outputFluids(server, found);
        if (active != this.lastActive || (this.tankDirty && server.getGameTime() % 5 == 0)) {
            this.tankDirty = false;
            if (active != this.lastActive) {
                this.lastActive = active;
                setActive(active);
            }
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private static long perTick(SWRecipes.Mixer recipe) {
        return Voltages.energy(recipe.energyPerTick());
    }

    /** {@code MixingProcess.canProcess}: energia para o tique e pelo menos 1 mB do fluido no tanque. */
    private boolean canProcess(SWRecipes.Mixer recipe) {
        if (this.stored < perTick(recipe)) return false;
        StoredFluid some = this.tank.drain(fluid -> SWRecipes.fluidMatches(recipe.fluid(), fluid), mb(1), false);
        return some != null && some.amount() > 0;
    }

    private void extract(long energy) {
        this.stored -= energy;
        this.tickExtract += energy;
    }

    /** {@code MultiblockProcess.doProcessTick} e {@code MixingProcess.doProcessTick}. */
    private void processTick(Process process, SWRecipes.Mixer recipe) {
        int time = recipe.time();
        long perTick = perTick(recipe);
        int before = process.tick;
        extract(perTick);
        process.tick++;
        if (process.extra < 0) process.extra = EXTRA_TICKS;
        if (this.averageInsert < this.averageExtract) process.extra = Math.max(0, process.extra - 1);
        else if (this.averageInsert > this.averageExtract) process.extra = Math.min(EXTRA_TICKS, process.extra + 1);
        if (perTick > 0) {
            long possible = Math.min(Math.min(process.extra, time - process.tick), Math.min(this.averageInsert / perTick, this.stored / perTick));
            if (possible > 0) {
                extract(perTick * possible);
                process.tick += (int) possible;
            }
        }
        // a troca do fluido: a cada passo, a parte que cabe ao tique, com o que sobra da divisão espalhado
        int step = Math.max(time / recipe.resultAmount(), 1);
        for (; before < process.tick; before++) {
            if (before % step != 0) continue;
            int amount = recipe.resultAmount() / time;
            int leftover = recipe.resultAmount() % time;
            if (leftover > 0) {
                double between = (double) time / leftover;
                if (Math.floor(process.tick / between) != Math.floor((process.tick - 1) / between)) amount++;
            }
            StoredFluid drained = this.tank.drain(fluid -> SWRecipes.fluidMatches(recipe.fluid(), fluid), mb(amount), true);
            if (drained != null && drained.amount() > 0) this.tank.fillRecipe(recipe.result(), drained.amount());
        }
        if (process.tick >= time) finish(process, recipe);
    }

    /** {@code MultiblockProcessInMachine.processFinish}: gasta os itens de cada entrada das casas presas. */
    private void finish(Process process, SWRecipes.Mixer recipe) {
        for (SWRecipes.SizedInput input : recipe.inputs()) {
            int needed = input.count();
            for (int slot : process.slots) {
                ItemStack stack = this.inventory.getItem(slot);
                if (stack.isEmpty() || !input.test().test(stack)) continue;
                int taken = Math.min(stack.getCount(), needed);
                stack.shrink(taken);
                if (stack.isEmpty()) this.inventory.setItem(slot, ItemStack.EMPTY);
                needed -= taken;
                if (needed <= 0) break;
            }
        }
        process.done = true;
        this.inventory.setChanged();
    }

    /**
     * {@code enqueueNewRecipes}: com energia e lugar na fila, cada fluido do tanque que faça uma receita com os itens
     * das casas que nenhum processo prende põe um processo. Diz se achou receita (para a saída).
     */
    private boolean enqueue() {
        if (this.stored <= 0 || this.queue.size() >= MAX_QUEUE || this.tank.total() <= 0) return false;
        boolean[] used = lockedSlots();
        List<ItemStack> components = new ArrayList<>(SLOTS);
        for (int i = 0; i < SLOTS; i++) components.add(used[i] ? ItemStack.EMPTY : this.inventory.getItem(i));
        boolean found = false;
        for (MultiFluidTank.Entry entry : List.copyOf(this.tank.fluids())) {
            SWRecipes.Mixer recipe = SWRecipes.mixer(entry.variant(), entry.amount(), components);
            if (recipe == null) continue;
            found = true;
            if (this.queue.size() < MAX_QUEUE) {
                this.queue.add(new Process(recipe.id(), recipe.usedSlots(components), 0, -1));
                setChanged();
            }
        }
        return found;
    }

    /** As casas que algum processo da fila prende. */
    public boolean[] lockedSlots() {
        boolean[] used = new boolean[SLOTS];
        for (Process process : this.queue) for (int slot : process.slots) if (slot >= 0 && slot < SLOTS) used[slot] = true;
        return used;
    }

    /** Quanto falta do processo que prende a casa, em milésimos ({@code 1 - tick / maxTicks}), ou -1. */
    private int progress(int slot) {
        for (Process process : this.queue) {
            for (int locked : process.slots) {
                if (locked != slot) continue;
                SWRecipes.Mixer recipe = SWRecipes.mixer(process.recipe);
                int time = recipe == null ? 20 : recipe.time();
                return Math.clamp(Math.round(1000.0F * (1.0F - (float) process.tick / time)), 0, 1000);
            }
        }
        return -1;
    }

    /**
     * {@code outputFluids}: com mais de um fluido, ou sem receita, ou com o botão de todos, despeja até um balde por
     * tique na casa da frente — o de baixo; com o botão, todos, de cima para baixo, até somar um balde.
     */
    private void outputFluids(ServerLevel server, boolean found) {
        int types = this.tank.types();
        if (types <= 0 || !(types > 1 || !found || this.outputAll)) return;
        Storage<FluidVariant> target = FluidStorage.SIDED.find(server, world(OUTPUT_TARGET), facing().getOpposite());
        if (target == null) return;
        List<MultiFluidTank.Entry> order = this.outputAll ? List.copyOf(this.tank.fluids()) : List.of(this.tank.bottom());
        long total = 0;
        for (MultiFluidTank.Entry entry : order) {
            long max = Math.min(entry.amount(), FluidConstants.BUCKET - total);
            if (max <= 0) break;
            try (Transaction transaction = Transaction.openOuter()) {
                long moved = target.insert(entry.variant(), max, transaction);
                if (moved > 0) {
                    transaction.commit();
                    this.tank.remove(entry, moved);
                    total += moved;
                }
            }
            if (total >= FluidConstants.BUCKET) break;
        }
    }

    private static long mb(int millibuckets) {
        return SWRecipes.Refinery.droplets(millibuckets);
    }

    public int queueSize() {
        return this.queue.size();
    }

    public boolean outputAll() {
        return this.outputAll;
    }

    public void setOutputAll(boolean outputAll) {
        this.outputAll = outputAll;
        setChanged();
    }

    // --- balde e canos ---

    /** Com balde no cano da esquerda, enche o tanque; no cano da frente, tira o fluido de baixo. */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        Storage<FluidVariant> storage = local.equals(FLUID_INPUT) ? this.tank.fillOnly() : local.equals(FLUID_OUTPUT) ? this.tank.drainOnly() : null;
        if (storage == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return FluidStorageUtil.interactWithFluidStorage(storage, player, hand) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** O que o cano da esquerda põe: só entra. */
    public Storage<FluidVariant> fluidInput() {
        return this.tank.fillOnly();
    }

    /** O cano da frente visto de fora: só sai, o de baixo primeiro. */
    public Storage<FluidVariant> fluidOutput() {
        return this.tank.drainOnly();
    }

    /** O que as chapas de trás recebem e deixam tirar: as oito casas (as presas, não). */
    public Storage<ItemVariant> items() {
        return slots(0, 1, 2, 3, 4, 5, 6, 7);
    }

    public MultiFluidTank tank() {
        return this.tank;
    }

    /** Para as provas e a cena: um fluido a mais no tanque, como entraria por fora. */
    public void addFluid(Fluid fluid, long amount) {
        this.tank.fill(FluidVariant.of(fluid), amount);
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

    /** {@code ComparatorManager.makeSimple(inventory(0, 8))}: quanto as oito casas estão cheias. */
    @Override
    public int comparator(BlockPos local) {
        if (!local.equals(REDSTONE)) return 0;
        float fill = 0.0F;
        boolean any = false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = this.inventory.getItem(i);
            if (stack.isEmpty()) continue;
            fill += (float) stack.getCount() / Math.min(this.inventory.getMaxStackSize(), stack.getMaxStackSize());
            any = true;
        }
        return Mth.floor(fill / SLOTS * 14.0F) + (any ? 1 : 0);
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
            long accepted = Math.min(power, CAPACITY - stored);
            stored += accepted;
            // como o {@code AveragingEnergyStorage.receiveEnergy}: a média conta o oferecido, mesmo com o buffer cheio
            tickInsert += power;
            setChanged();
        }
    }

    // --- tela ---

    /** Canos põem em qualquer casa, presa ou não ({@code IOConstraint.NO_CONSTRAINT}); a tela trava as presas. */
    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return slot >= 0 && slot < SLOTS;
    }

    /** Desvio: no IE os canos também tiram das casas presas, e o processo acabaria sem os itens; aqui não. */
    @Override
    protected boolean canExtract(int slot) {
        return slot >= 0 && slot < SLOTS && !lockedSlots()[slot];
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new MixerMenu(id, inventory, this);
    }

    // --- cliente ---

    /** {@code tickClient}: a pá gira 9° por tique, borbulha e espirra na superfície do fluido de cima. */
    @Override
    public void clientTick() {
        if (!working() || this.level == null) return;
        this.agitator = (this.agitator + 9.0F) % 360.0F;
        clientSound.accept(this);
        List<MultiFluidTank.Entry> fluids = this.tank.fluids();
        if (fluids.isEmpty()) return;
        MultiFluidTank.Entry top = fluids.getFirst();
        float level = (float) top.amount() / TANK * 1.125F;
        Vec3 surface = block().structure().toWorld(this.worldPosition, facing(), new Vec3(2.0, 0.9375 + level, 1.0));
        RandomSource random = this.level.getRandom();
        float r = random.nextFloat() * 0.8125F;
        double angle = Math.toRadians(this.agitator);
        double x = surface.x + r * Math.cos(angle), z = surface.z + r * Math.sin(angle);
        BlockParticleOption splash = new BlockParticleOption(ParticleTypes.BLOCK, top.variant().getFluid().defaultFluidState().createLegacyBlock());
        for (int i = 0; i < 2; i++) {
            if (random.nextBoolean()) this.level.addParticle(ParticleTypes.BUBBLE_POP, x, surface.y, z, 0.0, 0.0, 0.0);
            else this.level.addParticle(splash, x, surface.y, z, 0.0, 0.0, 0.0);
        }
    }

    /** A pá, em graus, entre um tique e o outro. */
    public float agitatorRotation(float partialTick) {
        return this.agitator - (working() ? (1.0F - partialTick) * 9.0F : 0.0F);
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

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.putBoolean("OutputAll", this.outputAll);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
        output.store("Tank", StoredFluid.CODEC.listOf(), this.tank.save());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.outputAll = input.getBooleanOr("OutputAll", false);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
        this.tank.load(input.read("Tank", StoredFluid.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligado, as casas, o tanque e a energia. No tanque, como no IE, a média por fluido: dois fluidos enchendo tudo dão 50%; vazio dá 0 (no IE, uma divisão por zero). */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, 0, SLOTS)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("mixer/tank", () -> this.tank.types() == 0 ? 0.0 : (double) this.tank.total() / this.tank.capacity() / this.tank.types()),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
