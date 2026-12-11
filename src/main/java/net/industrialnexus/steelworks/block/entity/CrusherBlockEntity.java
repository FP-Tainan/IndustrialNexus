package net.industrialnexus.steelworks.block.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.industrialnexus.energy.api.EnergySink;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Britador ({@code CrusherLogic} do IE): o que cai no funil de cima, ou chega por canos às casas dele, entra numa fila
 * de processos; um por tick anda, gastando a energia da receita por igual nos 50 ticks dela, e o resultado sai embaixo,
 * no meio da frente — para o inventário encostado ali ou solto no chão. Bichos que caem nos tambores apanham, a 80 Flux
 * (8.000 CW·tick) por golpe. Um sinal de redstone na caixa de redstone desliga; a chave de fenda inverte isso.
 *
 * <p>Com mais energia entrando do que saindo, cada processo anda até 4 ticks extras por tick ({@code getMultipleProcessTicks}).
 * Guarda 32.000 Flux (3,2 milhões de CW·tick) e só recebe energia por cima da casa (4, 1, 1), na tensão baixa.
 */
public class CrusherBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos REDSTONE = new BlockPos(0, 1, 2);
    public static final BlockPos ENERGY = new BlockPos(4, 1, 1);
    /** Embaixo, no meio, à frente da estrutura: o inventário ou o chão onde cai o que sai. */
    public static final BlockPos OUTPUT = new BlockPos(2, 0, 3);
    private static final AABB INSIDE = new AABB(1.4375, 1.25, 0.4375, 3.5625, 2.5, 2.5625);
    private static final Vec3[] PARTICLES = {new Vec3(2.0, 2.125, 1.5), new Vec3(2.5, 2.125, 1.5), new Vec3(3.0, 2.125, 1.5)};
    public static final long CAPACITY = Voltages.energy(32_000);
    public static final int MAX_QUEUE = 2048;
    private static final int MULTIPLE_TICKS = 4;
    /** Flux por golpe num bicho; o dano é isso dividido por 20. */
    private static final int HIT_FLUX = 80;
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("crusher"));
    public static final float DEGREES_PER_TICK = 18.0F;
    /** Som em laço enquanto trabalha; o cliente põe aqui o que toca. */
    public static Consumer<CrusherBlockEntity> clientSound = crusher -> {};

    /** Um lote na fila: a receita, os itens (que se empilham) e quantos ticks já andou o primeiro deles. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                Identifier.CODEC.fieldOf("recipe").forGetter(p -> p.recipe),
                ItemStack.CODEC.fieldOf("input").forGetter(p -> p.input),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick)
        ).apply(i, Process::new));

        final Identifier recipe;
        final ItemStack input;
        int tick;
        int extraTicks = -1;
        boolean done;

        Process(Identifier recipe, ItemStack input, int tick) {
            this.recipe = recipe;
            this.input = input;
            this.tick = tick;
        }

        Process copy() {
            Process copy = new Process(this.recipe, this.input.copy(), this.tick);
            copy.extraTicks = this.extraTicks;
            return copy;
        }

        public ItemStack input() {
            return this.input;
        }

        public int tick() {
            return this.tick;
        }
    }

    private List<Process> queue = new ArrayList<>();
    private long stored;
    private long tickInsert, tickExtract, averageInsert, averageExtract;
    private boolean redstoneInverted;
    private final Input input = new Input();
    private final Insertion insertion = new Insertion();
    /** Giro dos tambores, só no cliente. */
    public float barrelAngle;

    public CrusherBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CRUSHER.get(), pos, state, 0);
    }

    // --- fila e trabalho ---

    @Override
    public void serverTick() {
        this.averageInsert = Math.round(this.averageInsert * 0.5 + this.tickInsert * 0.5);
        this.averageExtract = Math.round(this.averageExtract * 0.5 + this.tickExtract * 0.5);
        this.tickInsert = this.tickExtract = 0;
        boolean worked = false;
        if (enabled() && !this.queue.isEmpty()) {
            Process process = this.queue.getFirst();
            SWRecipes.Crusher recipe = SWRecipes.crusher(process.recipe);
            if (recipe == null) {
                this.queue.removeFirst();
                setChanged();
            } else if (this.stored >= perTick(recipe)) {
                work(process, recipe);
                if (process.done) this.queue.removeFirst();
                worked = true;
                setChanged();
            }
        }
        if (worked != isActive()) setActive(worked);
        if (worked) particles();
    }

    private static long perTick(SWRecipes.Crusher recipe) {
        return Voltages.energy(Math.max(1, recipe.energy() / SWRecipes.Crusher.TIME));
    }

    /** {@code MultiblockProcess.doProcessTick}: um tick, mais os extras que a energia que entra permite. */
    private void work(Process process, SWRecipes.Crusher recipe) {
        long perTick = perTick(recipe);
        extract(perTick);
        process.tick++;
        if (process.extraTicks < 0) process.extraTicks = MULTIPLE_TICKS;
        if (this.averageInsert < this.averageExtract) process.extraTicks = Math.max(0, process.extraTicks - 1);
        else if (this.averageInsert > this.averageExtract) process.extraTicks = Math.min(MULTIPLE_TICKS, process.extraTicks + 1);
        long possible = Math.min(Math.min(process.extraTicks, SWRecipes.Crusher.TIME - process.tick),
                Math.min(this.averageInsert / perTick, this.stored / perTick));
        if (possible > 0) {
            extract(perTick * possible);
            process.tick += (int) possible;
        }
        if (process.tick >= SWRecipes.Crusher.TIME) finish(process, recipe);
    }

    /** O item da frente do lote sai; se sobrar mais no lote, o próximo começa do zero. */
    private void finish(Process process, SWRecipes.Crusher recipe) {
        for (ItemStack output : recipe.roll(this.level.getRandom())) output(output);
        if (process.input.getCount() > 1) {
            process.input.shrink(1);
            process.tick = 0;
        } else {
            process.done = true;
        }
    }

    /** {@code DroppingMultiblockOutput}: no inventário à frente da saída, ou solto ali indo para fora. */
    private void output(ItemStack stack) {
        BlockPos pos = world(OUTPUT);
        Direction facing = facing();
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, pos, facing.getOpposite());
        if (target != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
                stack.shrink((int) inserted);
            }
        }
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy());
        item.setDeltaMovement(0.075 * facing.getStepX(), 0.025, 0.075 * facing.getStepZ());
        this.level.addFreshEntity(item);
    }

    private void particles() {
        if (!(this.level instanceof ServerLevel server) || this.queue.isEmpty()) return;
        ItemStack stack = this.queue.getFirst().input;
        if (stack.isEmpty()) return;
        ItemParticleOption particle = new ItemParticleOption(ParticleTypes.ITEM, stack.getItem());
        for (Vec3 local : PARTICLES) {
            Vec3 at = block().structure().toWorld(this.worldPosition, facing(), local);
            server.sendParticles(particle, at.x, at.y, at.z, 8, 0.125, 0.75, 0.125, 0.0625);
        }
    }

    /**
     * Põe itens na fila ({@code DirectProcessingItemHandler} com empilhamento): soma a um lote da mesma receita e do
     * mesmo item se couber na pilha, senão abre outro. Devolve quantos aceitou (todos ou nenhum).
     */
    public int accept(ItemStack stack) {
        SWRecipes.Crusher recipe = SWRecipes.crusher(stack);
        if (recipe == null) return 0;
        for (Process process : this.queue) {
            if (process.recipe.equals(recipe.id()) && ItemStack.isSameItemSameComponents(process.input, stack)
                    && process.input.getCount() + stack.getCount() <= process.input.getMaxStackSize()) {
                process.input.grow(stack.getCount());
                return stack.getCount();
            }
        }
        if (this.queue.size() >= MAX_QUEUE) return 0;
        this.queue.add(new Process(recipe.id(), stack.copy(), 0));
        return stack.getCount();
    }

    public List<Process> queue() {
        return List.copyOf(this.queue);
    }

    // --- redstone, entidades ---

    /** {@code RSState.isEnabled}: sem inverter, trabalha sem sinal; invertido, só com sinal. */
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

    public boolean redstoneInverted() {
        return this.redstoneInverted;
    }

    /** A chave de fenda na caixa de redstone. */
    @Override
    public void toggleRedstone() {
        this.redstoneInverted = !this.redstoneInverted;
        setChanged();
    }

    /** Funil de cima e, para quem cai, a fileira do meio também ({@code isInInput}). */
    public static boolean isInput(BlockPos local, boolean middleLayer) {
        return (local.getY() == 2 || middleLayer && local.getY() == 1) && local.getX() > 0 && local.getX() < 4;
    }

    @Override
    public void onEntityInside(BlockPos local, Entity entity) {
        if (!isInput(local, true) || !entity.isAlive() || !enabled() || !(this.level instanceof ServerLevel server)) return;
        AABB inside = block().structure().toWorld(this.worldPosition, facing(), INSIDE);
        if (!entity.getBoundingBox().intersects(inside)) return;
        if (entity instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty()) return;
            int taken = accept(stack.copy());
            if (taken <= 0) return;
            if (taken >= stack.getCount()) item.discard();
            else item.setItem(stack.copyWithCount(stack.getCount() - taken));
            setChanged();
        } else if (entity instanceof LivingEntity living) {
            if (living instanceof Player player && player.getAbilities().invulnerable) return;
            long consumed = Math.min(this.stored, Voltages.energy(HIT_FLUX));
            if (consumed <= 0) return;
            extract(consumed);
            DamageSource source = new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
            living.hurtServer(server, source, consumed / 100.0F / 20.0F);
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

    private void extract(long amount) {
        long taken = Math.min(amount, this.stored);
        this.stored -= taken;
        this.tickExtract += amount;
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
            tickInsert += power;
            setChanged();
        }
    }

    // --- canos ---

    /** O que os canos veem nas casas do funil: só entrada, direto para a fila. */
    public Storage<ItemVariant> insertion() {
        return this.insertion;
    }

    private final class Insertion extends SnapshotParticipant<List<Process>> implements InsertionOnlyStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            ItemStack stack = resource.toStack((int) Math.min(maxAmount, resource.getItem().getDefaultMaxStackSize()));
            if (stack.isEmpty() || SWRecipes.crusher(stack) == null) return 0;
            updateSnapshots(transaction);
            return accept(stack);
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
            setChanged();
        }
    }

    // --- cliente ---

    @Override
    public void clientTick() {
        if (isActive()) this.barrelAngle = (this.barrelAngle + DEGREES_PER_TICK) % 360.0F;
        clientSound.accept(this);
    }

    public boolean working() {
        return isActive();
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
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

    /** Ao desmontar, os itens da fila caem no chão ({@code dropExtraItems}). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        for (Process process : this.queue) {
            if (!process.input.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, process.input.copy());
            }
        }
        this.queue.clear();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): ligada, a fila (contando o tamanho das pilhas, como no IE) e a energia. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(this::isActive),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> {
                    double fill = 0.0;
                    for (Process process : this.queue) {
                        if (!process.input.isEmpty()) fill += (double) process.input.getCount() / process.input.getMaxStackSize();
                    }
                    return fill / MAX_QUEUE;
                }),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)));
    }
}
