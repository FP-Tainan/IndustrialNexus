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
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Prensa de metal ({@code MetalPressLogic} do IE): o item que chega pela esteira da esquerda (ou por cano nessa casa)
 * entra numa fila de até três; cada um anda 20 ticks até o pistão, é prensado no molde e sai pela direita, ao fim de
 * 60 ticks, gastando a energia da receita por igual. A saída vai para o inventário (ou esteira) encostado ali, ou cai.
 * Sem molde, nada entra. Clique com um molde troca o molde; agachado com a mão vazia, tira. Um sinal de redstone na
 * engenharia de baixo desliga; a chave de fenda inverte isso.
 *
 * <p>Guarda 16.000 Flux (1,6 milhão de CW·tick) e só recebe energia por cima da engenharia pesada, na tensão baixa.
 * O cliente recebe a fila e anda os ticks sozinho para desenhar o pistão e os itens ({@code tickClient}).
 */
public class MetalPressBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos REDSTONE = new BlockPos(1, 0, 0);
    public static final BlockPos INPUT = new BlockPos(0, 1, 0);
    /** À direita da esteira de saída, fora da estrutura. */
    public static final BlockPos OUTPUT = new BlockPos(3, 1, 0);
    public static final BlockPos ENERGY = new BlockPos(1, 2, 0);
    public static final long CAPACITY = Voltages.energy(16_000);
    public static final int MAX_QUEUE = 3;
    public static final float TRANSPORT_TIME = 20.0F;
    public static final float PRESS_TIME = 3.75F;
    /** Quanto o último da fila tem de ter andado para outro entrar ({@code minDelayAfter}). */
    private static final float MIN_DELAY = 1.0F - (TRANSPORT_TIME + PRESS_TIME) / SWRecipes.MetalPress.TIME;
    private static final net.minecraft.sounds.SoundEvent PISTON = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
            net.industrialnexus.steelworks.Steelworks.id("metal_press_piston"));
    private static final net.minecraft.sounds.SoundEvent SMASH = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
            net.industrialnexus.steelworks.Steelworks.id("metal_press_smash"));

    /** Um item na esteira: o que entrou (o que se vê), o que vai sair, a energia por tick e quantos ticks andou. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.fieldOf("input").forGetter(p -> p.input),
                ItemStack.CODEC.fieldOf("output").forGetter(p -> p.output),
                Codec.LONG.fieldOf("per_tick").forGetter(p -> p.perTick),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, Process::new));

        final ItemStack input;
        final ItemStack output;
        final long perTick;
        int tick;

        Process(ItemStack input, ItemStack output, long perTick, int tick) {
            this.input = input;
            this.output = output;
            this.perTick = perTick;
            this.tick = tick;
        }

        Process copy() {
            return new Process(this.input.copy(), this.output.copy(), this.perTick, this.tick);
        }

        public ItemStack input() {
            return this.input;
        }

        public int tick() {
            return this.tick;
        }
    }

    private List<Process> queue = new ArrayList<>();
    private ItemStack mold = ItemStack.EMPTY;
    private long stored;
    private boolean redstoneInverted;
    private boolean sync;
    private final Input input = new Input();
    private final Insertion insertion = new Insertion();

    public MetalPressBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.METAL_PRESS.get(), pos, state, 0);
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean worked = false;
        if (enabled()) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                if (this.stored < process.perTick) continue;
                this.stored -= process.perTick;
                process.tick++;
                worked = true;
                if (process.tick >= SWRecipes.MetalPress.TIME) {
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
        if (this.sync) {
            this.sync = false;
            BlockState state = getBlockState();
            server.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** {@code DroppingMultiblockOutput}: no inventário à direita da saída, ou solto ali seguindo para a direita. */
    private void output(ItemStack stack) {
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

    /**
     * Põe o item na fila ({@code addProcessToQueue}): precisa de molde e receita, de vaga na fila e de o último ter
     * andado o bastante. Devolve quantos itens da pilha foram usados (os da receita, ou nenhum).
     */
    public int accept(ItemStack stack, boolean simulate) {
        if (this.level == null || this.mold.isEmpty() || stack.isEmpty()) return 0;
        SWRecipes.MetalPress recipe = SWRecipes.metalPress(this.mold, stack, this.level);
        if (recipe == null || this.queue.size() >= MAX_QUEUE) return 0;
        if (!this.queue.isEmpty() && (float) this.queue.getLast().tick / SWRecipes.MetalPress.TIME < MIN_DELAY) return 0;
        int count = recipe.input().count();
        if (!simulate) {
            long perTick = Voltages.energy(Math.max(1, recipe.energy() / SWRecipes.MetalPress.TIME));
            this.queue.add(new Process(stack.copyWithCount(count), recipe.output().copy(), perTick, 0));
            this.sync = true;
            setChanged();
        }
        return count;
    }

    public List<Process> queue() {
        return List.copyOf(this.queue);
    }

    public ItemStack mold() {
        return this.mold;
    }

    /** Para a cena de fotos e as provas: o molde sem passar pelo jogador. */
    public void setMold(ItemStack mold) {
        this.mold = mold.copyWithCount(1);
        this.sync = true;
        setChanged();
    }

    // --- molde ---

    /** {@code MetalPressLogic.click}: um molde na mão entra (o velho volta para a mão ou cai); agachado sem nada, sai. */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack newMold;
        if (player.isShiftKeyDown() && !this.mold.isEmpty() && held.isEmpty()) newMold = ItemStack.EMPTY;
        else if (SWRecipes.isMold(held)) newMold = held;
        else return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (this.level == null || this.level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack old = this.mold;
        this.mold = newMold.copyWithCount(1);
        newMold.shrink(1);
        if (!old.isEmpty()) {
            if (player.getItemInHand(hand).isEmpty()) player.setItemInHand(hand, old);
            else if (!player.getInventory().add(old)) player.drop(old, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        this.sync = true;
        setChanged();
        return InteractionResult.SUCCESS;
    }

    // --- redstone, entidades ---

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

    /** O item que a esteira leva até a casa de entrada ({@code onEntityCollision}). */
    @Override
    public void onEntityInside(BlockPos local, Entity entity) {
        if (!local.equals(INPUT) || !(entity instanceof ItemEntity item) || !entity.isAlive()) return;
        ItemStack stack = item.getItem();
        int taken = accept(stack, false);
        if (taken <= 0) return;
        if (taken >= stack.getCount()) item.discard();
        else item.setItem(stack.copyWithCount(stack.getCount() - taken));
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

    // --- canos ---

    /** O que canos e esteiras veem na casa de entrada ({@code DirectProcessingItemHandler}): só entrada, direto na fila. */
    public Storage<ItemVariant> insertion() {
        return this.insertion;
    }

    private final class Insertion extends SnapshotParticipant<List<Process>> implements InsertionOnlyStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack stack = resource.toStack((int) Math.min(maxAmount, resource.getItem().getDefaultMaxStackSize()));
            if (accept(stack, true) <= 0) return 0;
            updateSnapshots(transaction);
            return accept(stack, false);
        }

        @Override
        protected List<Process> createSnapshot() {
            List<Process> copy = new ArrayList<>(queue.size());
            for (Process process : queue) copy.add(process.copy());
            return copy;
        }

        @Override
        protected void readSnapshot(List<Process> snapshot) {
            queue = snapshot;
        }

        @Override
        protected void onFinalCommit() {
            sync = true;
            setChanged();
        }
    }

    // --- cliente ---

    /**
     * {@code tickClient}: enquanto trabalha, cada processo anda um tick (para o desenho) e toca o pistão ao descer, o
     * golpe ao bater no molde e o pistão de novo ao subir.
     */
    @Override
    public void clientTick() {
        if (!isActive() || this.level == null) return;
        BlockPos at = world(REDSTONE);
        int smash = (int) Math.ceil(TRANSPORT_TIME + PRESS_TIME);
        for (Process process : this.queue) {
            int tick = process.tick;
            if (tick == (int) TRANSPORT_TIME || tick == SWRecipes.MetalPress.TIME - (int) TRANSPORT_TIME) {
                this.level.playLocalSound(at, PISTON, net.minecraft.sounds.SoundSource.BLOCKS, 0.3F, 1.0F, false);
            } else if (tick == smash) {
                this.level.playLocalSound(at, SMASH, net.minecraft.sounds.SoundSource.BLOCKS, 0.3F, 1.0F, false);
            }
            process.tick++;
        }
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

    // --- sem tela, sem inventário ---

    @Override
    public boolean hasMenu() {
        return false;
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return false;
    }

    @Override
    protected boolean canExtract(int slot) {
        return false;
    }

    /** Ao desmontar, o molde e os itens na esteira caem ({@code dropExtraItems}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        if (!this.mold.isEmpty()) Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.mold.copy());
        for (Process process : this.queue) {
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, process.input.copy());
        }
        this.mold = ItemStack.EMPTY;
        this.queue.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        if (!this.mold.isEmpty()) output.store("Mold", ItemStack.CODEC, this.mold);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.mold = input.read("Mold", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, a fila (só quantas peças) e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> (double) this.queue.size() / MAX_QUEUE),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
