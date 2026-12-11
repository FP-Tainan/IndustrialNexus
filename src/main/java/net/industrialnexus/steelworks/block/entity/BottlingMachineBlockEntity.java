package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.energy.content.CEItems;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Envasadora ({@code BottlingMachineLogic} do IE): o que chega pela esteira da esquerda (ou por cano nessa casa) entra
 * numa fila de dois; cada um anda 20 tiques até debaixo do bico, sobe, é enchido e desce, e sai pela direita ao fim de
 * 60 tiques, gastando 8 Flux por tique. Com receita, o fluido da receita sai do tanque no ponto de troca (45% do
 * caminho) e o item vira o resultado; sem receita, qualquer recipiente de fluido é enchido com o que houver no tanque —
 * e, até o martelo mandar deixar passar meio cheio, fica parado ali até encher, enquanto houver fluido.
 *
 * <p>Tanque de 8 baldes, que só entra pelas faces de fora da chapa de trás; 16.000 Flux, só por cima da engenharia leve
 * de trás, na tensão baixa. Um sinal de redstone na engenharia da frente desliga; a chave de fenda inverte isso.
 */
public class BottlingMachineBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos REDSTONE = new BlockPos(1, 0, 1);
    public static final BlockPos INPUT = new BlockPos(0, 1, 1);
    /** À direita da esteira de saída, fora da estrutura. */
    public static final BlockPos OUTPUT = new BlockPos(3, 1, 1);
    public static final BlockPos FLUID_INPUT = new BlockPos(0, 0, 0);
    public static final BlockPos ENERGY = new BlockPos(2, 1, 0);
    public static final long CAPACITY = Voltages.energy(16_000);
    public static final long TANK = 8 * FluidConstants.BUCKET;
    public static final int MAX_QUEUE = 2;
    public static final int TIME = SWRecipes.Bottling.TIME;
    public static final float TRANSPORT_TIME = 20.0F;
    public static final float LIFT_TIME = 3.75F;
    /** Onde o item vira o resultado ({@code BottlingProcess.TRANSFORMATION_POINT}). */
    public static final float TRANSFORMATION_POINT = 0.45F;
    private static final long PER_TICK = Voltages.energy(SWRecipes.Bottling.ENERGY / TIME);
    /** Quanto o último da fila tem de ter andado para outro entrar ({@code minDelayAfter}). */
    private static final float MIN_DELAY = 1.0F - (TRANSPORT_TIME + LIFT_TIME) / TIME;
    private static final net.minecraft.sounds.SoundEvent SOUND = net.minecraft.sounds.SoundEvent.createVariableRangeEvent(
            net.industrialnexus.steelworks.Steelworks.id("bottling"));

    /**
     * Um item na esteira: o que entrou, o que vai sair (no enchimento, o recipiente como está agora), o fluido da receita
     * em mB, se é enchimento e quantos tiques andou.
     */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.listOf().fieldOf("inputs").forGetter(p -> p.inputs),
                ItemStack.CODEC.listOf().fieldOf("outputs").forGetter(p -> p.outputs),
                Codec.INT.fieldOf("fluid").forGetter(p -> p.fluid),
                Codec.BOOL.fieldOf("filling").forGetter(p -> p.filling),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, Process::new));

        final List<ItemStack> inputs;
        final List<ItemStack> outputs;
        final int fluid;
        final boolean filling;
        int tick;

        Process(List<ItemStack> inputs, List<ItemStack> outputs, int fluid, boolean filling, int tick) {
            this.inputs = new ArrayList<>(inputs);
            this.outputs = new ArrayList<>(outputs);
            this.fluid = fluid;
            this.filling = filling;
            this.tick = tick;
        }

        Process copy() {
            List<ItemStack> in = new ArrayList<>(), out = new ArrayList<>();
            for (ItemStack stack : this.inputs) in.add(stack.copy());
            for (ItemStack stack : this.outputs) out.add(stack.copy());
            return new Process(in, out, this.fluid, this.filling, this.tick);
        }

        /** {@code getDisplayItem}: o recipiente como está; na receita, a entrada até o ponto de troca e o resultado depois. */
        public List<ItemStack> display() {
            if (this.filling) return this.outputs;
            return (float) this.tick / TIME > TRANSFORMATION_POINT && !this.outputs.isEmpty() ? this.outputs : this.inputs;
        }

        public int tick() {
            return this.tick;
        }
    }

    private List<Process> queue = new ArrayList<>();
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
            sync = true;
            setChanged();
        }
    };
    /** O que os canos veem: só entra ({@code ArrayFluidHandler(tank, false, true)}). */
    private final Storage<FluidVariant> fluidInput = FilteringStorage.insertOnlyOf(this.tank);
    private long stored;
    private boolean redstoneInverted;
    private boolean allowPartialFill;
    private boolean sync;
    private long lastSound = Long.MIN_VALUE;
    private final Input input = new Input();
    private final Insertion insertion = new Insertion();

    public BottlingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.BOTTLING_MACHINE.get(), pos, state, 0);
    }

    // --- trabalho ---

    /**
     * {@code InWorldProcessor.tickServer} com o {@code BottlingProcess}: até dois da fila andam por tique, cada um se
     * houver os 8 Flux; no ponto de troca, a receita tira o fluido do tanque e o enchimento enche o recipiente (e volta
     * um tique se ele não encheu e não pode sair meio cheio). Enquanto trabalha, o cliente recebe a fila a cada tique.
     */
    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel server)) return;
        boolean worked = false;
        if (enabled()) {
            int ticked = 0;
            for (var iterator = this.queue.iterator(); iterator.hasNext() && ticked++ < MAX_QUEUE; ) {
                Process process = iterator.next();
                if (this.stored < PER_TICK) continue;
                this.stored -= PER_TICK;
                process.tick++;
                worked = true;
                if (process.tick >= TIME) {
                    for (ItemStack stack : process.outputs) if (!stack.isEmpty()) output(stack.copy());
                    iterator.remove();
                    continue;
                }
                float point = TIME * TRANSFORMATION_POINT;
                if (process.tick >= point && process.tick < point + 1.0F && this.tank.amount > 0) {
                    if (process.filling) {
                        ItemStack filled = fill(process.outputs.getFirst());
                        process.outputs.set(0, filled);
                        if (!this.allowPartialFill && !isFull(filled)) process.tick--;
                    } else {
                        try (Transaction transaction = Transaction.openOuter()) {
                            this.tank.extract(this.tank.variant, SWRecipes.Refinery.droplets(process.fluid), transaction);
                            transaction.commit();
                        }
                    }
                }
            }
        }
        if (worked) {
            setChanged();
            this.sync = true;
        }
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

    /** {@code FluidUtils.fillFluidContainer}: põe no recipiente o que couber do tanque. */
    private ItemStack fill(ItemStack container) {
        SingleStackStorage slot = new SingleStackStorage() {
            private ItemStack stack = container.copy();

            @Override
            protected ItemStack getStack() {
                return this.stack;
            }

            @Override
            protected void setStack(ItemStack stack) {
                this.stack = stack;
            }
        };
        Storage<FluidVariant> storage = ContainerItemContext.ofSingleSlot(slot).find(FluidStorage.ITEM);
        if (storage == null || this.tank.isResourceBlank()) return container;
        try (Transaction transaction = Transaction.openOuter()) {
            FluidVariant variant = this.tank.variant;
            long moved = storage.insert(variant, this.tank.amount, transaction);
            if (moved > 0 && this.tank.extract(variant, moved, transaction) == moved) transaction.commit();
            else return container;
        }
        return slot.getResource().toStack((int) slot.getAmount());
    }

    /** {@code FluidUtils.isFluidContainerFull}: não cabe mais nada do fluido do tanque. */
    private boolean isFull(ItemStack container) {
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(container, ContainerItemContext.withConstant(container));
        if (storage == null || this.tank.isResourceBlank()) return true;
        try (Transaction transaction = Transaction.openOuter()) {
            return storage.insert(this.tank.variant, Long.MAX_VALUE, transaction) == 0;
        }
    }

    /** {@code Utils.isFluidRelatedItemStack}: o item guarda fluido. */
    public static boolean isFluidContainer(ItemStack stack) {
        return !stack.isEmpty() && FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) != null;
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
     * O processo para as pilhas que chegaram ({@code onEntityCollision}/{@code BottlingInsertionHandler}): a receita do
     * fluido do tanque com elas, ou o enchimento da primeira, se ela guarda fluido. Nulo se nada serve.
     */
    private @Nullable Process process(List<ItemStack> stacks) {
        if (this.level == null || stacks.isEmpty()) return null;
        SWRecipes.Bottling recipe = this.tank.isResourceBlank() ? null
                : SWRecipes.bottling(this.tank.variant.getFluid(), this.tank.amount, stacks);
        if (recipe != null) return new Process(recipe.displayStacks(stacks), recipe.outputs(), recipe.fluidAmount(), false, 0);
        ItemStack first = stacks.getFirst();
        if (!isFluidContainer(first)) return null;
        ItemStack container = first.copyWithCount(1);
        return new Process(List.of(container), List.of(container.copy()), 0, true, 0);
    }

    /** {@code addProcessToQueue}: há vaga na fila e o último já andou o bastante. */
    private boolean canQueue() {
        if (this.queue.size() >= MAX_QUEUE) return false;
        return this.queue.isEmpty() || (float) this.queue.getLast().tick / TIME >= MIN_DELAY;
    }

    private void enqueue(Process process) {
        this.queue.add(process);
        this.sync = true;
        setChanged();
    }

    public List<Process> queue() {
        return List.copyOf(this.queue);
    }

    // --- martelo, redstone, entidades ---

    /** {@code BottlingMachineLogic.click}: o martelo alterna entre segurar até encher e deixar passar meio cheio. */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        if (!player.getItemInHand(hand).is(CEItems.HAMMER.get())) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (this.level != null && !this.level.isClientSide()) {
            this.allowPartialFill = !this.allowPartialFill;
            setChanged();
            player.sendOverlayMessage(Component.translatable("chat.industrialnexus.steelworks.bottling_machine."
                    + (this.allowPartialFill ? "partial_fill" : "complete_fill")));
        }
        return InteractionResult.SUCCESS;
    }

    public boolean allowPartialFill() {
        return this.allowPartialFill;
    }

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
     * {@code onEntityCollision}: os itens soltos na casa de entrada, todos juntos (as receitas com molde pedem o molde e
     * o material ao mesmo tempo); o que o processo usa sai das pilhas deles.
     */
    @Override
    public void onEntityInside(BlockPos local, Entity entity) {
        if (!local.equals(INPUT) || !(entity instanceof ItemEntity) || !entity.isAlive() || this.level == null || !canQueue()) return;
        List<ItemEntity> entities = this.level.getEntitiesOfClass(ItemEntity.class, new AABB(world(INPUT)), ItemEntity::isAlive);
        List<ItemStack> stacks = new ArrayList<>();
        for (ItemEntity item : entities) stacks.add(item.getItem());
        Process process = process(stacks);
        if (process == null) return;
        // a receita pode ter casado itens diferentes do mesmo rótulo; só entra se o mostrado sai inteiro das pilhas
        for (ItemStack used : process.inputs) {
            int available = 0;
            for (ItemStack stack : stacks) if (ItemStack.isSameItemSameComponents(stack, used)) available += stack.getCount();
            if (available < used.getCount()) return;
        }
        enqueue(process);
        for (ItemStack used : process.inputs) {
            int needed = used.getCount();
            for (ItemEntity item : entities) {
                ItemStack stack = item.getItem();
                if (needed <= 0) break;
                if (!item.isAlive() || !ItemStack.isSameItemSameComponents(stack, used)) continue;
                int taken = Math.min(needed, stack.getCount());
                needed -= taken;
                if (taken >= stack.getCount()) item.discard();
                else item.setItem(stack.copyWithCount(stack.getCount() - taken));
            }
        }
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

    // --- fluido ---

    public Storage<FluidVariant> fluidInput() {
        return this.fluidInput;
    }

    public FluidVariant fluid() {
        return this.tank.variant;
    }

    public long amount() {
        return this.tank.amount;
    }

    /** Para a cena de fotos e as provas: o tanque sem passar por cano. */
    public void setFluid(FluidVariant variant, long amount) {
        this.tank.variant = amount <= 0 ? FluidVariant.blank() : variant;
        this.tank.amount = Math.max(0, Math.min(TANK, amount));
        this.sync = true;
        setChanged();
    }

    // --- canos e esteiras ---

    /** O que canos e esteiras veem na casa de entrada ({@code BottlingInsertionHandler}): só entrada, direto na fila. */
    public Storage<ItemVariant> insertion() {
        return this.insertion;
    }

    private final class Insertion extends SnapshotParticipant<List<Process>> implements InsertionOnlyStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (!canQueue()) return 0;
            ItemStack stack = resource.toStack((int) Math.min(maxAmount, resource.getItem().getDefaultMaxStackSize()));
            Process process = process(List.of(stack));
            if (process == null) return 0;
            int used = process.filling ? 1 : process.inputs.getFirst().getCount();
            if (used > maxAmount) return 0;
            updateSnapshots(transaction);
            queue.add(process);
            return used;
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

    /** {@code tickClient}: o som do bico quando um item chega ao oitavo tique. */
    @Override
    public void clientTick() {
        if (!isActive() || this.level == null) return;
        for (Process process : this.queue) {
            if (process.tick == 8 && this.level.getGameTime() - this.lastSound > 4) {
                this.lastSound = this.level.getGameTime();
                this.level.playLocalSound(world(new BlockPos(1, 1, 1)), SOUND, net.minecraft.sounds.SoundSource.BLOCKS, 0.125F, 0.8F, false);
                break;
            }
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

    /** Ao desmontar, os itens na esteira caem ({@code dropExtraItems}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        for (Process process : this.queue) {
            for (ItemStack stack : process.inputs) {
                Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
            }
        }
        this.queue.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.putBoolean("AllowPartialFill", this.allowPartialFill);
        if (this.tank.amount > 0) output.store("Fluid", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.allowPartialFill = input.getBooleanOr("AllowPartialFill", false);
        StoredFluid fluid = input.read("Fluid", StoredFluid.CODEC).orElse(null);
        this.tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
        this.tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, o tanque e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.FLUID_INPUT, () -> net.industrialnexus.steelworks.logic.MachineInterface.tankFill(this.tank)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
