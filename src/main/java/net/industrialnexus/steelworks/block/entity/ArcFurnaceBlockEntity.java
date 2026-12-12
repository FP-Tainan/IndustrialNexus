package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.menu.ArcFurnaceMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.industrialnexus.steelworks.registry.SWItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Forno a arco ({@code ArcFurnaceLogic} e {@code ArcFurnaceProcess} do IE): doze casas de entrada, quatro de aditivos,
 * seis de saída, a da escória e as três dos eletrodos de grafite. Com energia, cada casa de entrada que, com os aditivos
 * ainda livres, faça uma receita põe um processo na fila (até doze, uma por casa), que guarda a semente das secundárias.
 * Cada processo gasta por tique a energia da receita dividida pelo tempo, e só anda com os três eletrodos, lugar para as
 * saídas e para a escória; no fim gasta a entrada e os aditivos que reservou e derrama o metal no caldeirão. Cada tique
 * de trabalho gasta um ponto de cada eletrodo.
 *
 * <p>Itens entram por cima da cuba, pelo tijolo do meio da borda esquerda (entradas) e pelo da direita (aditivos); de
 * oito em oito tiques uma unidade de cada saída vai para o inventário em frente ao caldeirão e até dezesseis de escória
 * para o de trás da parede. Energia entra pelas costas das três engenharias leves de baixo da parede; a de redstone
 * desliga.
 */
public class ArcFurnaceBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(2, 1, 2);
    public static final BlockPos REDSTONE = new BlockPos(0, 1, 4);
    public static final BlockPos ELECTRODE_COMPARATOR = new BlockPos(2, 4, 2);
    /** As três engenharias leves de trás, que recebem energia pela face de fora (a FRONT do molde, −z). */
    public static final List<BlockPos> ENERGY = List.of(new BlockPos(1, 1, 0), new BlockPos(2, 1, 0), new BlockPos(3, 1, 0));
    /** O tijolo do meio da borda esquerda do alto da cuba, onde entram as entradas, e o da direita, dos aditivos. */
    public static final BlockPos INPUT = new BlockPos(1, 3, 2);
    public static final BlockPos ADDITIVES = new BlockPos(3, 3, 2);
    /** O caldeirão (as saídas saem pela face da frente, +z) e a casa de fora onde fica quem recebe. */
    public static final BlockPos OUTPUT = new BlockPos(2, 0, 4);
    public static final BlockPos OUTPUT_TARGET = new BlockPos(2, 0, 5);
    /** A chapa do meio de trás (a escória sai pela face de trás, −z) e a casa de fora. */
    public static final BlockPos SLAG = new BlockPos(2, 0, 0);
    public static final BlockPos SLAG_TARGET = new BlockPos(2, 0, -1);
    public static final int FIRST_IN_SLOT = 0, IN_SLOT_COUNT = 12;
    public static final int FIRST_ADDITIVE_SLOT = 12, ADDITIVE_SLOT_COUNT = 4;
    public static final int FIRST_OUT_SLOT = 16, OUT_SLOT_COUNT = 6;
    public static final int SLAG_SLOT = 22;
    public static final int FIRST_ELECTRODE_SLOT = 23, ELECTRODE_COUNT = 3;
    public static final int SLOTS = 26;
    public static final long CAPACITY = Voltages.energy(64_000);
    public static final int MAX_QUEUE = 12;
    /** Os tiques que o metal fica escorrendo para o caldeirão depois de cada processo. */
    public static final int POUR_TIME = 40;
    public static final int DATA_ENERGY = 0;
    /** Por casa de entrada: o quanto o processo dela andou, em milésimos, ou -1 sem processo. */
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_COUNT = DATA_PROGRESS + IN_SLOT_COUNT;
    /** As pontas dos três eletrodos e o meio, de onde saem as faíscas e a fumaça. */
    private static final List<Vec3> ELECTRODE_OFFSETS = List.of(new Vec3(2.5, 3.9, 2.75), new Vec3(2.125, 3.9, 2.25), new Vec3(2.875, 3.9, 2.25));
    private static final Vec3 SMOKE_OFFSET = new Vec3(2.5, 3.9, 2.5);
    private static final double[] PARTICLE_Y_SPEEDS = {0.025, 0.05};

    /** O som em laço e as faíscas, ligados pelo cliente. */
    public static Consumer<ArcFurnaceBlockEntity> clientSound = furnace -> {};
    public static SparkSpawner sparks = (furnace, x, y, z, xd, yd, zd) -> {};

    @FunctionalInterface
    public interface SparkSpawner {
        void spawn(ArcFurnaceBlockEntity furnace, double x, double y, double z, double xd, double yd, double zd);
    }

    /**
     * Um processo na fila: a receita, a semente das secundárias, a casa de entrada, o quanto ele reservou da entrada e
     * de cada aditivo ({@code inputAmounts}) e o tique em que está.
     */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("recipe").forGetter(p -> p.recipe),
                Codec.LONG.fieldOf("seed").forGetter(p -> p.seed),
                Codec.INT.fieldOf("slot").forGetter(p -> p.slot),
                Codec.INT.listOf().fieldOf("amounts").forGetter(p -> Arrays.stream(p.amounts).boxed().toList()),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, (recipe, seed, slot, amounts, tick) -> new Process(recipe, seed, slot,
                amounts.stream().mapToInt(Integer::intValue).toArray(), tick)));

        final Identifier recipe;
        final long seed;
        final int slot;
        /** Entrada e os quatro aditivos, na ordem das casas {@code slot, 12, 13, 14, 15}. */
        final int[] amounts;
        int tick;
        boolean done;

        Process(Identifier recipe, long seed, int slot, int[] amounts, int tick) {
            this.recipe = recipe;
            this.seed = seed;
            this.slot = slot;
            this.amounts = amounts;
            this.tick = tick;
        }

        int[] slots() {
            return new int[]{this.slot, FIRST_ADDITIVE_SLOT, FIRST_ADDITIVE_SLOT + 1, FIRST_ADDITIVE_SLOT + 2, FIRST_ADDITIVE_SLOT + 3};
        }
    }

    private List<Process> queue = new ArrayList<>();
    private long stored;
    private boolean redstoneInverted;
    private boolean lastActive;
    private byte electrodePresence;
    /** Tiques que faltam do metal escorrendo (os dois lados contam para baixo). */
    private int pouring;
    private final Input input = new Input();
    private final Insertion insertion = new Insertion();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_ENERGY) return (int) (stored / Voltages.energy(1));
            if (index >= DATA_PROGRESS && index < DATA_COUNT) return progress(index - DATA_PROGRESS);
            return 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ArcFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.ARC_FURNACE.get(), pos, state, SLOTS);
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        // desvio: o IE deixa os 40 no servidor, e cada sincronização seguinte recomeçava o despejo no cliente
        if (this.pouring > 0) this.pouring--;
        boolean canWork = enabled();
        boolean tickedAny = false;
        if (canWork) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                SWRecipes.ArcFurnace recipe = SWRecipes.arcFurnace(process.recipe);
                if (recipe == null) {
                    iterator.remove();
                    continue;
                }
                if (canProcess(process, recipe)) {
                    processTick(process, recipe);
                    tickedAny = true;
                }
                if (process.done) iterator.remove();
            }
            if (tickedAny) setChanged();
        }
        boolean sync = updateElectrodePresence();
        if (tickedAny != this.lastActive) {
            this.lastActive = tickedAny;
            setActive(tickedAny);
            sync = true;
        }
        if (canWork && this.stored > 0) {
            if (tickedAny) {
                for (int i = FIRST_ELECTRODE_SLOT; i < FIRST_ELECTRODE_SLOT + ELECTRODE_COUNT; i++) {
                    ItemStack electrode = this.inventory.getItem(i);
                    if (!electrode.isEmpty()) electrode.hurtAndBreak(1, server, null, item -> {});
                }
                this.inventory.setChanged();
            }
            if (this.queue.size() < MAX_QUEUE && enqueue()) sync = true;
            if (server.getGameTime() % 8 == 0) outputItems(server);
            if (tickedAny && server.getRandom().nextInt(10) == 0) {
                Vec3 sound = block().structure().toWorld(this.worldPosition, facing(), new Vec3(1.5, 1.5, 1.5));
                server.playSound(null, sound.x, sound.y, sound.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS,
                        0.6F + server.getRandom().nextFloat() * 0.4F, 1.0F);
            }
        }
        if (sync) {
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    private static long perTick(SWRecipes.ArcFurnace recipe) {
        return Voltages.energy(recipe.perTick());
    }

    /**
     * {@code MultiblockProcess.canProcess} e {@code additionalCanProcessCheck}: energia para o tique, lugar para cada
     * saída que a semente dá, os três eletrodos e lugar para a escória.
     */
    private boolean canProcess(Process process, SWRecipes.ArcFurnace recipe) {
        if (this.stored < perTick(recipe)) return false;
        for (ItemStack output : recipe.outputs(this.inventory.getItem(process.slot), process.seed)) {
            if (!output.isEmpty() && !canOutput(output)) return false;
        }
        if (!hasElectrodes()) return false;
        if (recipe.slag() == null) return true;
        ItemStack slag = this.inventory.getItem(SLAG_SLOT);
        ItemStack made = recipe.slag().stack();
        return slag.isEmpty() || ItemStack.isSameItemSameComponents(slag, made) && slag.getCount() + made.getCount() <= limit(slag);
    }

    /** O limite da casa: 64 no IE, sem passar da pilha do item. */
    private static int limit(ItemStack stack) {
        return Math.min(64, stack.getMaxStackSize());
    }

    /** {@code canOutputItem}: alguma casa de saída vazia, ou com o mesmo item e lugar para tudo. */
    private boolean canOutput(ItemStack output) {
        for (int slot = FIRST_OUT_SLOT; slot < FIRST_OUT_SLOT + OUT_SLOT_COUNT; slot++) {
            ItemStack here = this.inventory.getItem(slot);
            if (here.isEmpty()) return true;
            if (ItemStack.isSameItemSameComponents(here, output) && here.getCount() + output.getCount() <= limit(here)) return true;
        }
        return false;
    }

    /** {@code outputItem}: na primeira casa vazia, ou na primeira com o mesmo item e lugar. */
    private void output(ItemStack output) {
        for (int slot = FIRST_OUT_SLOT; slot < FIRST_OUT_SLOT + OUT_SLOT_COUNT; slot++) {
            ItemStack here = this.inventory.getItem(slot);
            if (here.isEmpty()) {
                this.inventory.setItem(slot, output.copy());
                return;
            }
            if (ItemStack.isSameItemSameComponents(here, output) && here.getCount() + output.getCount() <= limit(here)) {
                here.grow(output.getCount());
                return;
            }
        }
    }

    private List<ItemStack> additives() {
        List<ItemStack> additives = new ArrayList<>(ADDITIVE_SLOT_COUNT);
        for (int i = 0; i < ADDITIVE_SLOT_COUNT; i++) additives.add(this.inventory.getItem(FIRST_ADDITIVE_SLOT + i));
        return additives;
    }

    /**
     * {@code MultiblockProcessInMachine.doProcessTick}: se a entrada e os aditivos não fazem mais a receita, o processo
     * some; senão gasta a energia do tique e, no fim, termina.
     */
    private void processTick(Process process, SWRecipes.ArcFurnace recipe) {
        if (!recipe.matches(this.inventory.getItem(process.slot), additives())) {
            process.done = true;
            return;
        }
        this.stored -= perTick(recipe);
        process.tick++;
        if (process.tick >= recipe.time()) finish(process, recipe);
    }

    /**
     * {@code processFinish}: as saídas da semente nas casas, a entrada e os aditivos reservados gastos, a escória na casa
     * dela, e o metal escorrendo para o caldeirão.
     */
    private void finish(Process process, SWRecipes.ArcFurnace recipe) {
        for (ItemStack output : recipe.outputs(this.inventory.getItem(process.slot), process.seed)) output(output);
        int[] slots = process.slots();
        if (process.amounts.length == slots.length) {
            for (int i = 0; i < slots.length; i++) {
                if (process.amounts[i] <= 0) continue;
                ItemStack stack = this.inventory.getItem(slots[i]);
                stack.shrink(process.amounts[i]);
                if (stack.isEmpty()) this.inventory.setItem(slots[i], ItemStack.EMPTY);
            }
        }
        if (recipe.slag() != null) {
            ItemStack slag = this.inventory.getItem(SLAG_SLOT);
            ItemStack made = recipe.slag().stack();
            if (slag.isEmpty()) this.inventory.setItem(SLAG_SLOT, made);
            else if (ItemStack.isSameItemSameComponents(slag, made)) slag.grow(made.getCount());
        }
        this.pouring = POUR_TIME;
        process.done = true;
        this.inventory.setChanged();
        if (this.level instanceof ServerLevel server) {
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * {@code enqueueProcesses}: os aditivos que os processos da fila já reservaram ficam de fora; cada casa de entrada
     * sem processo que, com o resto, faça uma receita põe um processo, que reserva a entrada e os aditivos que gasta.
     * Diz se pôs algum.
     */
    private boolean enqueue() {
        Map<Integer, Integer> used = new HashMap<>();
        for (Process process : this.queue) {
            int[] slots = process.slots();
            for (int i = 0; i < slots.length && i < process.amounts.length; i++) {
                if (process.amounts[i] > 0) used.merge(slots[i], process.amounts[i], Integer::sum);
            }
        }
        List<ItemStack> additives = new ArrayList<>(ADDITIVE_SLOT_COUNT);
        for (int i = 0; i < ADDITIVE_SLOT_COUNT; i++) {
            ItemStack additive = this.inventory.getItem(FIRST_ADDITIVE_SLOT + i).copy();
            additive.shrink(used.getOrDefault(FIRST_ADDITIVE_SLOT + i, 0));
            additives.add(additive);
        }
        boolean added = false;
        RandomSource random = this.level == null ? RandomSource.create() : this.level.getRandom();
        for (int slot = FIRST_IN_SLOT; slot < FIRST_IN_SLOT + IN_SLOT_COUNT && this.queue.size() < MAX_QUEUE; slot++) {
            if (used.containsKey(slot)) continue;
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            SWRecipes.ArcFurnace recipe = SWRecipes.arcFurnace(stack, additives);
            if (recipe == null) continue;
            int[] consumed = recipe.consumedAdditives(additives);
            if (consumed == null) continue;
            for (int i = 0; i < consumed.length; i++) additives.get(i).shrink(consumed[i]);
            int[] amounts = new int[1 + ADDITIVE_SLOT_COUNT];
            amounts[0] = recipe.input().count();
            System.arraycopy(consumed, 0, amounts, 1, ADDITIVE_SLOT_COUNT);
            this.queue.add(new Process(recipe.id(), random.nextLong(), slot, amounts, 0));
            added = true;
        }
        if (added) setChanged();
        return added;
    }

    /**
     * {@code outputItems}: uma unidade de cada casa de saída para o inventário em frente ao caldeirão; até dezesseis de
     * escória para o de trás. Sem inventário, nada sai.
     */
    private void outputItems(ServerLevel server) {
        Storage<ItemVariant> target = ItemStorage.SIDED.find(server, world(OUTPUT_TARGET), facing().getOpposite());
        if (target != null) {
            for (int slot = FIRST_OUT_SLOT; slot < FIRST_OUT_SLOT + OUT_SLOT_COUNT; slot++) {
                ItemStack stack = this.inventory.getItem(slot);
                if (stack.isEmpty()) continue;
                try (Transaction transaction = Transaction.openOuter()) {
                    if (target.insert(ItemVariant.of(stack), 1, transaction) == 1) {
                        transaction.commit();
                        stack.shrink(1);
                        if (stack.isEmpty()) this.inventory.setItem(slot, ItemStack.EMPTY);
                        this.inventory.setChanged();
                    }
                }
            }
        }
        ItemStack slag = this.inventory.getItem(SLAG_SLOT);
        if (slag.isEmpty()) return;
        Storage<ItemVariant> slagTarget = ItemStorage.SIDED.find(server, world(SLAG_TARGET), facing());
        if (slagTarget == null) return;
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = slagTarget.insert(ItemVariant.of(slag), Math.min(slag.getCount(), 16), transaction);
            if (moved > 0) {
                transaction.commit();
                slag.shrink((int) moved);
                if (slag.isEmpty()) this.inventory.setItem(SLAG_SLOT, ItemStack.EMPTY);
                this.inventory.setChanged();
            }
        }
    }

    private boolean updateElectrodePresence() {
        byte presence = 0;
        for (int i = 0; i < ELECTRODE_COUNT; i++) {
            if (!this.inventory.getItem(FIRST_ELECTRODE_SLOT + i).isEmpty()) presence |= (byte) (1 << i);
        }
        if (presence == this.electrodePresence) return false;
        this.electrodePresence = presence;
        return true;
    }

    public boolean hasElectrodes() {
        for (int i = 0; i < ELECTRODE_COUNT; i++) if (this.inventory.getItem(FIRST_ELECTRODE_SLOT + i).isEmpty()) return false;
        return true;
    }

    /** Se o eletrodo {@code index} (0 a 2) está no lugar, como o cliente sabe. */
    public boolean hasElectrode(int index) {
        return (this.electrodePresence & (1 << index)) != 0;
    }

    /** O quanto o processo da casa andou, em milésimos ({@code processTick / maxTicks}), ou -1. */
    private int progress(int slot) {
        for (Process process : this.queue) {
            if (process.slot != slot) continue;
            SWRecipes.ArcFurnace recipe = SWRecipes.arcFurnace(process.recipe);
            int time = recipe == null ? 20 : recipe.time();
            return Math.clamp(Math.round(1000.0F * process.tick / time), 0, 1000);
        }
        return -1;
    }

    public int queueSize() {
        return this.queue.size();
    }

    // --- itens ---

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        if (slot >= FIRST_IN_SLOT && slot < FIRST_IN_SLOT + IN_SLOT_COUNT) return SWRecipes.arcFurnaceInput(stack);
        if (slot >= FIRST_ADDITIVE_SLOT && slot < FIRST_ADDITIVE_SLOT + ADDITIVE_SLOT_COUNT) return SWRecipes.arcFurnaceAdditive(stack);
        if (slot >= FIRST_ELECTRODE_SLOT && slot < FIRST_ELECTRODE_SLOT + ELECTRODE_COUNT) return stack.is(SWItems.GRAPHITE_ELECTRODE.get());
        return false;
    }

    /** Canos só tiram das saídas e da escória. */
    @Override
    protected boolean canExtract(int slot) {
        return slot >= FIRST_OUT_SLOT && slot <= SLAG_SLOT;
    }

    /** O que entra pelo tijolo de cima da esquerda: as entradas, do jeito do {@code ArcFurnaceInputHandler}. */
    public Storage<ItemVariant> insertion() {
        return this.insertion;
    }

    /** O que entra pelo tijolo de cima da direita: os quatro aditivos. */
    public Storage<ItemVariant> additiveStorage() {
        return slots(12, 13, 14, 15);
    }

    /** O que sai pelo caldeirão: as seis saídas. */
    public Storage<ItemVariant> outputStorage() {
        return slots(16, 17, 18, 19, 20, 21);
    }

    /** O que sai pela chapa de trás: a escória. */
    public Storage<ItemVariant> slagStorage() {
        return slots(SLAG_SLOT);
    }

    /**
     * {@code ArcFurnaceInputHandler}: a primeira casa de entrada vazia recebe a pilha toda; sem nenhuma vazia, enche as
     * casas do mesmo item, das menores para as maiores. Desvio: no IE entra qualquer item; aqui, só o que é entrada de
     * alguma receita, como na tela (senão um item estranho trancaria a casa para sempre).
     */
    private final class Insertion extends SnapshotParticipant<List<ItemStack>> implements InsertionOnlyStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack stack = resource.toStack((int) Math.min(maxAmount, resource.getItem().getDefaultMaxStackSize()));
            if (stack.isEmpty() || !SWRecipes.arcFurnaceInput(stack)) return 0;
            List<Integer> possible = new ArrayList<>(IN_SLOT_COUNT);
            for (int slot = FIRST_IN_SLOT; slot < FIRST_IN_SLOT + IN_SLOT_COUNT; slot++) {
                ItemStack here = inventory.getItem(slot);
                if (here.isEmpty()) {
                    updateSnapshots(transaction);
                    inventory.setItem(slot, stack);
                    return stack.getCount();
                }
                if (ItemStack.isSameItemSameComponents(stack, here) && here.getCount() < here.getMaxStackSize()) possible.add(slot);
            }
            possible.sort(Comparator.comparingInt(slot -> inventory.getItem(slot).getCount()));
            int left = stack.getCount();
            for (int slot : possible) {
                ItemStack here = inventory.getItem(slot);
                int fill = Math.min(here.getMaxStackSize() - here.getCount(), left);
                if (fill <= 0) continue;
                updateSnapshots(transaction);
                here.grow(fill);
                left -= fill;
                if (left <= 0) break;
            }
            return stack.getCount() - left;
        }

        @Override
        protected List<ItemStack> createSnapshot() {
            List<ItemStack> copy = new ArrayList<>(IN_SLOT_COUNT);
            for (int slot = FIRST_IN_SLOT; slot < FIRST_IN_SLOT + IN_SLOT_COUNT; slot++) copy.add(inventory.getItem(slot).copy());
            return copy;
        }

        @Override
        protected void readSnapshot(List<ItemStack> snapshot) {
            for (int i = 0; i < snapshot.size(); i++) inventory.setItem(FIRST_IN_SLOT + i, snapshot.get(i));
        }

        @Override
        protected void onFinalCommit() {
            inventory.setChanged();
        }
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

    /**
     * Dois comparadores: no painel de redstone, o quanto as doze entradas estão cheias ({@code calcRedstoneFromInventory});
     * no topo da torre, a integridade do eletrodo mais gasto ({@code makeElectrodeComparator}).
     */
    @Override
    public int comparator(BlockPos local) {
        if (local.equals(REDSTONE)) {
            float fill = 0.0F;
            boolean any = false;
            for (int i = FIRST_IN_SLOT; i < FIRST_IN_SLOT + IN_SLOT_COUNT; i++) {
                ItemStack stack = this.inventory.getItem(i);
                if (stack.isEmpty()) continue;
                fill += (float) stack.getCount() / limit(stack);
                any = true;
            }
            return Mth.floor(fill / IN_SLOT_COUNT * 14.0F) + (any ? 1 : 0);
        }
        if (local.equals(ELECTRODE_COMPARATOR)) return Mth.ceil(Math.max(electrodeIntegrity(), 0.0F) * 15.0F);
        return 0;
    }

    /** A integridade do eletrodo mais gasto, de 0 a 1 (sem algum dos três, 0). */
    public float electrodeIntegrity() {
        float min = 1.0F;
        for (int i = 0; i < ELECTRODE_COUNT; i++) {
            ItemStack electrode = this.inventory.getItem(FIRST_ELECTRODE_SLOT + i);
            float integrity = electrode.isEmpty() ? 0.0F : 1.0F - (float) electrode.getDamageValue() / electrode.getMaxDamage();
            min = Math.min(min, integrity);
        }
        return min;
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
        return new ArcFurnaceMenu(id, inventory, this);
    }

    // --- cliente ---

    /**
     * {@code tickClient}: o metal escorre por {@link #POUR_TIME} tiques depois de cada processo; trabalhando, o som em
     * laço, as faíscas nas pontas dos eletrodos (mais com a fila cheia) e a fumaça subindo do meio.
     */
    @Override
    public void clientTick() {
        if (this.pouring > 0) this.pouring--;
        if (this.level == null || !isActive()) return;
        clientSound.accept(this);
        RandomSource random = this.level.getRandom();
        for (int i = 0; i < Math.max(1.0, this.queue.size() * 0.51); i++) {
            if (random.nextInt(6) == 0) {
                for (Vec3 offset : ELECTRODE_OFFSETS) {
                    Vec3 at = block().structure().toWorld(this.worldPosition, facing(), offset);
                    for (double ySpeed : PARTICLE_Y_SPEEDS) {
                        sparks.spawn(this, at.x, at.y, at.z, speed(random, 0.025), ySpeed, speed(random, 0.025));
                    }
                }
            }
            Vec3 smoke = block().structure().toWorld(this.worldPosition, facing(), SMOKE_OFFSET);
            this.level.addAlwaysVisibleParticle(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, smoke.x, smoke.y, smoke.z,
                    speed(random, 0.009375), 0.0625, speed(random, 0.009375));
        }
    }

    private static double speed(RandomSource random, double max) {
        return (random.nextDouble() * 2.0 - 1.0) * max;
    }

    public boolean working() {
        return isActive();
    }

    /** De onde sai o zumbido: o alto da cuba, entre os eletrodos ({@code toAbsolute(2.5, 3, 2.5)}). */
    public Vec3 soundPosition() {
        return block().structure().toWorld(this.worldPosition, facing(), new Vec3(2.5, 3.0, 2.5));
    }

    /** Tiques que faltam do metal escorrendo para o caldeirão. */
    public int pouring() {
        return this.pouring;
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    // --- salvar ---

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.putInt("Pouring", this.pouring);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = input.getLongOr("Energy", 0L);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.pouring = input.getIntOr("Pouring", 0);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
        byte presence = 0;
        for (int i = 0; i < ELECTRODE_COUNT; i++) {
            if (!this.inventory.getItem(FIRST_ELECTRODE_SLOT + i).isEmpty()) presence |= (byte) (1 << i);
        }
        this.electrodePresence = presence;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligado, as entradas, os aditivos, as saídas, a escória, a energia e o eletrodo mais gasto. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, FIRST_IN_SLOT, FIRST_IN_SLOT + IN_SLOT_COUNT)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("arc_furnace/additives", () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, FIRST_ADDITIVE_SLOT, FIRST_ADDITIVE_SLOT + ADDITIVE_SLOT_COUNT)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_OUTPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, FIRST_OUT_SLOT, FIRST_OUT_SLOT + OUT_SLOT_COUNT)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("arc_furnace/slag", () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, SLAG_SLOT, SLAG_SLOT + 1)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("arc_furnace/electrodes", () -> {
                    double least = Double.MAX_VALUE;
                    for (int i = 0; i < ELECTRODE_COUNT; i++) {
                        ItemStack electrode = this.inventory.getItem(FIRST_ELECTRODE_SLOT + i);
                        least = Math.min(least, electrode.isEmpty() ? 0.0 : 1.0 - (double) electrode.getDamageValue() / electrode.getMaxDamage());
                    }
                    return least;
                }));
    }
}
