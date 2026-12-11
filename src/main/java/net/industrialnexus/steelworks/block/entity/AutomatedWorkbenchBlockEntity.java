package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.item.BlueprintItem;
import net.industrialnexus.steelworks.menu.AutomatedWorkbenchMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Prancheta automática do engenheiro ({@code AutoWorkbenchLogic} do IE): com uma planta na mesa e uma das suas receitas
 * escolhida na tela, a cada 16 ticks tira das 16 casas de entrada o que a receita pede e põe na esteira, numa fila de até
 * três; cada peça leva 180 ticks e 23.040 Flux (128 por tick) — é furada no elevador, passa pela prensa de solda e sai
 * pela direita da última esteira, num inventário encostado ou solta. A próxima entra quando a última andou 43,75%.
 * Um sinal de redstone na engenharia da frente de baixo desliga; a chave de fenda inverte isso.
 *
 * <p>Guarda 32.000 Flux, que só entram por cima da engenharia leve da frente — a mesma casa onde canos põem os materiais.
 * O comparador na engenharia de redstone mostra quanto as casas de entrada estão cheias.
 */
public class AutomatedWorkbenchBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(1, 1, 1);
    public static final BlockPos INPUT = new BlockPos(0, 1, 2);
    public static final BlockPos ENERGY = new BlockPos(0, 1, 2);
    public static final BlockPos REDSTONE = new BlockPos(1, 0, 2);
    /** À direita da última esteira, fora da estrutura. */
    public static final BlockPos OUTPUT = new BlockPos(3, 1, 1);
    /** Onde tocam os sons do elevador e da prensa. */
    public static final BlockPos PROCESS_1 = new BlockPos(1, 0, 0);
    public static final BlockPos PROCESS_2 = new BlockPos(2, 1, 1);
    public static final int BLUEPRINT_SLOT = 0;
    public static final int FIRST_INPUT = 1;
    public static final int INPUTS = 16;
    public static final long CAPACITY = Voltages.energy(32_000);
    /** {@code BlueprintCraftingRecipe}: 180 ticks e 23.040 Flux por peça. */
    public static final int TIME = 180;
    public static final long PER_TICK = Voltages.energy(23_040 / TIME);
    public static final int MAX_QUEUE = 3;
    /** Quanto a última da fila tem de ter andado para outra entrar. */
    private static final float MIN_DELAY = 0.4375F;
    /** Depois disto a esteira mostra o resultado no lugar dos materiais. */
    public static final float TRANSFORMATION = 0.78F;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_SELECTED = 1;
    public static final int DATA_COUNT = 2;
    private static final SoundEvent PROCESS_1_SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("process_1"));
    private static final SoundEvent PROCESS_1_LIFT = SoundEvent.createVariableRangeEvent(Steelworks.id("process_1_lift"));
    private static final SoundEvent PROCESS_2_SOUND = SoundEvent.createVariableRangeEvent(Steelworks.id("process_2"));
    private static final SoundEvent PROCESS_2_LIFT = SoundEvent.createVariableRangeEvent(Steelworks.id("process_2_lift"));

    /** Uma peça na esteira: os materiais gastos (o que se vê até a solda), o resultado e quantos ticks andou. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.listOf().fieldOf("inputs").forGetter(p -> p.inputs),
                ItemStack.CODEC.fieldOf("output").forGetter(p -> p.output),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, Process::new));

        final List<ItemStack> inputs;
        final ItemStack output;
        int tick;

        Process(List<ItemStack> inputs, ItemStack output, int tick) {
            this.inputs = List.copyOf(inputs);
            this.output = output;
            this.tick = tick;
        }

        public int tick() {
            return this.tick;
        }

        /** {@code getDisplayItem}: os materiais até 78% do caminho, depois o resultado. */
        public List<ItemStack> display() {
            return (float) this.tick / TIME > TRANSFORMATION ? List.of(this.output) : this.inputs;
        }
    }

    private List<Process> queue = new ArrayList<>();
    private int selected = -1;
    private long stored;
    private boolean redstoneInverted;
    private boolean sync;
    private int lastComparator = -1;
    private final Input input = new Input();
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> (int) (stored / Voltages.energy(1));
                case DATA_SELECTED -> selected;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            if (index == DATA_SELECTED) selected = value;
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public AutomatedWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.AUTOMATED_WORKBENCH.get(), pos, state, 1 + INPUTS);
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean enabled = enabled();
        boolean worked = false;
        if (enabled) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                if (this.stored < PER_TICK) continue;
                this.stored -= PER_TICK;
                process.tick++;
                worked = true;
                if (process.tick >= TIME) {
                    output(process.output.copy());
                    iterator.remove();
                    this.sync = true;
                }
            }
        }
        if (worked) setChanged();
        if (worked != isActive()) {
            setActive(worked);
            this.sync = true;
        }
        if (enabled && server.getGameTime() % 16 == 0) queueCraft();
        int comparator = comparator(REDSTONE);
        if (comparator != this.lastComparator) {
            this.lastComparator = comparator;
            server.updateNeighbourForOutputSignal(world(REDSTONE), getBlockState().getBlock());
        }
        if (this.sync) {
            this.sync = false;
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** A receita escolhida da planta na mesa, se houver. */
    public @Nullable SWRecipes.Blueprint selectedRecipe() {
        List<SWRecipes.Blueprint> recipes = SWRecipes.Blueprint.of(this.inventory.getItem(BLUEPRINT_SLOT));
        return this.selected >= 0 && this.selected < recipes.size() ? recipes.get(this.selected) : null;
    }

    /** Põe uma peça na esteira se a receita escolhida cabe no que há nas entradas e a fila deixa. */
    private void queueCraft() {
        SWRecipes.Blueprint recipe = selectedRecipe();
        if (recipe == null || recipe.output().isEmpty() || !canQueue()) return;
        List<ItemStack> query = new ArrayList<>(INPUTS);
        for (int i = 0; i < INPUTS; i++) query.add(this.inventory.getItem(FIRST_INPUT + i).copy());
        if (recipe.maxCrafted(query) <= 0) return;
        List<ItemStack> consumed = recipe.consume(query, 1);
        for (int i = 0; i < INPUTS; i++) this.inventory.setItem(FIRST_INPUT + i, query.get(i));
        this.queue.add(new Process(consumed, recipe.output(), 0));
        this.sync = true;
        setChanged();
    }

    private boolean canQueue() {
        if (this.queue.size() >= MAX_QUEUE) return false;
        return this.queue.isEmpty() || (float) this.queue.getLast().tick / TIME >= MIN_DELAY;
    }

    /** {@code DroppingMultiblockOutput}: no inventário à direita da saída, ou solto ali seguindo para a direita. */
    private void output(ItemStack stack) {
        if (this.level == null) return;
        BlockPos pos = world(OUTPUT);
        Direction right = facing().getCounterClockWise();
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, pos, right.getOpposite());
        if (target != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
                stack.shrink((int) inserted);
            }
        }
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, stack.copy());
        item.setDeltaMovement(0.075 * right.getStepX(), 0.025, 0.075 * right.getStepZ());
        this.level.addFreshEntity(item);
    }

    public List<Process> queue() {
        return List.copyOf(this.queue);
    }

    public int selected() {
        return this.selected;
    }

    /** O botão da tela: a mesma receita de novo desmarca ({@code AutoWorkbenchScreen.makeSelectionButton}). */
    public void select(int recipe) {
        this.selected = recipe == this.selected ? -1 : recipe;
        this.sync = true;
        setChanged();
    }

    /** Para a cena de fotos e as provas: a receita sem passar pela tela. */
    public void setSelected(int recipe) {
        this.selected = recipe;
        this.sync = true;
        setChanged();
    }

    public ItemStack blueprint() {
        return this.inventory.getItem(BLUEPRINT_SLOT);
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

    /** {@code SimpleComparatorValue.inventory(1, 16)}: quanto as casas de entrada estão cheias, na engenharia de redstone. */
    @Override
    public int comparator(BlockPos local) {
        if (!local.equals(REDSTONE)) return 0;
        float fill = 0.0F;
        boolean any = false;
        for (int i = 0; i < INPUTS; i++) {
            ItemStack stack = this.inventory.getItem(FIRST_INPUT + i);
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

    // --- canos e tela ---

    /** O que canos põem na casa de entrada: só as 16 casas de materiais, sem tirar nada. */
    public Storage<ItemVariant> insertion() {
        int[] slots = new int[INPUTS];
        for (int i = 0; i < INPUTS; i++) slots[i] = FIRST_INPUT + i;
        return slots(slots);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return slot == BLUEPRINT_SLOT ? stack.getItem() instanceof BlueprintItem : slot < 1 + INPUTS;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutomatedWorkbenchMenu(id, inventory, this);
    }

    // --- cliente ---

    /**
     * {@code tickClient}: enquanto trabalha, cada peça anda um tick (para o desenho) e os sons tocam nos ticks do IE — o
     * elevador sobe e a broca fura, depois a prensa desce e solda.
     */
    @Override
    public void clientTick() {
        if (!isActive() || this.level == null) return;
        for (Process process : this.queue) {
            process.tick++;
            switch (process.tick) {
                case 39 -> play(PROCESS_1, PROCESS_1_SOUND, 0.25F);
                case 40, 78 -> play(PROCESS_1, PROCESS_1_LIFT, 0.64F);
                case 136, 163 -> play(PROCESS_2, PROCESS_2_LIFT, 1.0F);
                case 144 -> play(PROCESS_2, PROCESS_2_SOUND, 1.0F);
                default -> {
                }
            }
        }
    }

    private void play(BlockPos local, SoundEvent sound, float volume) {
        if (this.level == null) return;
        BlockPos at = world(local);
        this.level.playLocalSound(at, sound, SoundSource.BLOCKS, volume, 1.0F, false);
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
        output.putInt("Selected", this.selected);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.selected = input.getIntOr("Selected", -1);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, as casas de entrada e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.itemFill(this.inventory, 1, 1 + INPUTS)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
