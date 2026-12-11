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
import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.StoneMultiblockBlock;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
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
 * Serraria ({@code SawmillLogic} e {@code SawmillProcess} do IE): a tora que chega pela esteira da esquerda (ou por cano
 * nessa casa) anda 80 ticks pela fila de esteiras, até seis de cada vez. Aos 31% do caminho o descascador tira a casca
 * (o tronco vira descascado e solta serragem), aos 86% a lâmina serra (vira tábuas e solta mais serragem); no fim, a
 * tábua sai pela direita, no inventário encostado ali ou no chão, e a lâmina perde 5 de vida. As sobras saem pela frente,
 * na casa da frente do terceiro bloco de baixo. Sem lâmina, o tronco só sai descascado; o que não tem receita passa
 * inteiro, gastando 40 Flux por tick.
 *
 * <p>Clique com uma lâmina para pô-la; agachado com a mão vazia, ela sai, mas só com a serraria desligada pela
 * redstone — ligada, a mão vai na lâmina. Quem encosta na lâmina apanha 7 de dano por 80 Flux.
 *
 * <p>Guarda 32.000 Flux e só recebe por cima da engenharia leve do meio de trás, na tensão baixa.
 */
public class SawmillBlockEntity extends StoneMultiblockBlockEntity implements RedstoneControlled, net.industrialnexus.steelworks.logic.MachineInterface.Connection {
    public static final BlockPos MASTER = new BlockPos(2, 1, 1);
    public static final BlockPos INPUT = new BlockPos(0, 1, 1);
    public static final BlockPos PRIMARY_OUTPUT = new BlockPos(5, 1, 1);
    public static final BlockPos SIDE_OUTPUT = new BlockPos(3, 0, 3);
    public static final BlockPos ENERGY = new BlockPos(2, 1, 0);
    public static final BlockPos REDSTONE = new BlockPos(0, 1, 2);
    /** Onde a lâmina corta, nas coordenadas do molde. */
    public static final AABB SAWBLADE = new AABB(2.6875, 1.0, 1.375, 4.3125, 2.0, 1.625);
    public static final long CAPACITY = Voltages.energy(32_000);
    public static final int MAX_QUEUE = 6;
    /** {@code sawmill_bladeDamage}: a vida que a lâmina perde por tora. */
    public static final int BLADE_DAMAGE = 5;
    private static final long HURT_ENERGY = Voltages.energy(80);
    private static final float HURT_DAMAGE = 7.0F;
    private static final double STRIP_AT = 0.3125;
    private static final double SAW_AT = 0.8625;
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Steelworks.id("sawmill"));
    public static final TagKey<Item> SAWBLADES = TagKey.create(Registries.ITEM, net.minecraft.resources.Identifier.parse("c:sawblades"));
    private static final SoundEvent SAW_FULL = SoundEvent.createVariableRangeEvent(Steelworks.id("saw_full"));
    /** Os sons em laço; o cliente põe aqui quem toca ({@code MultiblockSound}). */
    public static Consumer<SawmillBlockEntity> clientSound = saw -> {};

    /** O que a serraria mostra e toca ({@code ActiveState}). */
    public enum Activity {
        NOT_RUNNING, RUNNING_NO_BLADE, IDLE_WITH_BLADE, SAWING;

        public boolean hasSound() {
            return this != NOT_RUNNING && this != IDLE_WITH_BLADE;
        }
    }

    /** Uma tora na fila ({@code SawmillProcess}). A receita é procurada na primeira vez e guardada. */
    public static final class Process {
        static final Codec<Process> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStack.CODEC.fieldOf("input").forGetter(p -> p.input),
                Codec.INT.fieldOf("tick").forGetter(p -> p.tick),
                Codec.BOOL.fieldOf("stripped").forGetter(p -> p.stripped),
                Codec.BOOL.fieldOf("sawed").forGetter(p -> p.sawed)
        ).apply(i, Process::new));

        final ItemStack input;
        int tick;
        boolean stripped;
        boolean sawed;
        boolean finished;
        private boolean looked;
        private SWRecipes.@Nullable Sawmill recipe;

        Process(ItemStack input, int tick, boolean stripped, boolean sawed) {
            this.input = input;
            this.tick = tick;
            this.stripped = stripped;
            this.sawed = sawed;
        }

        Process copy() {
            Process copy = new Process(this.input.copy(), this.tick, this.stripped, this.sawed);
            copy.finished = this.finished;
            return copy;
        }

        SWRecipes.@Nullable Sawmill recipe() {
            if (!this.looked) {
                this.looked = true;
                this.recipe = SWRecipes.sawmill(this.input);
            }
            return this.recipe;
        }

        /** Flux por tick: o total da receita em 80 ticks, ou 40 para o que só passa. */
        long perTick() {
            SWRecipes.Sawmill recipe = recipe();
            return Voltages.energy(recipe == null ? 40 : recipe.energy() / SWRecipes.Sawmill.TIME);
        }

        public float progress() {
            return (float) this.tick / SWRecipes.Sawmill.TIME;
        }

        /** {@code getCurrentStack}: inteiro, descascado e, com lâmina, serrado. */
        public ItemStack current(boolean blade) {
            SWRecipes.Sawmill recipe = recipe();
            if (recipe == null) return this.input;
            double progress = progress();
            if (progress > SAW_AT && blade) return recipe.result().stack();
            if (progress < STRIP_AT) return this.input;
            return recipe.stripped() == null ? this.input : recipe.stripped().stack();
        }

        boolean sawing() {
            return progress() > 0.5375F && !this.sawed;
        }
    }

    private record Snapshot(List<Process> queue, int combinedLogs) {}

    private List<Process> queue = new ArrayList<>();
    private ItemStack blade = ItemStack.EMPTY;
    private long stored;
    private boolean redstoneInverted;
    private int combinedLogs;
    private Activity activity = Activity.NOT_RUNNING;
    private boolean sync;
    /** Só no cliente: o último estado que tocou e o giro da lâmina. */
    public Activity lastSound = Activity.NOT_RUNNING;
    private float bladeRotation;
    private int sawCount;
    private final Input input = new Input();
    private final Insertion insertion = new Insertion();

    public SawmillBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.SAWMILL.get(), pos, state, 0);
    }

    // --- trabalho ---

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel)) return;
        boolean enabled = enabled();
        boolean hasBlade = !this.blade.isEmpty();
        List<ItemStack> secondaries = new ArrayList<>();
        int i = 0;
        for (var iterator = this.queue.iterator(); enabled && iterator.hasNext() && i++ < MAX_QUEUE; ) {
            Process process = iterator.next();
            if (step(process, hasBlade, secondaries)) setChanged();
            if (process.finished) {
                output(process.current(hasBlade).copy(), PRIMARY_OUTPUT, right());
                iterator.remove();
                wearBlade();
                hasBlade = !this.blade.isEmpty();
                this.sync = true;
            }
        }
        for (ItemStack stack : secondaries) output(stack.copy(), SIDE_OUTPUT, facing());
        boolean noJobs = this.queue.isEmpty();
        Activity now;
        if (this.stored > 0 && enabled && (!noJobs || hasBlade)) {
            now = noJobs ? Activity.IDLE_WITH_BLADE : hasBlade ? Activity.SAWING : Activity.RUNNING_NO_BLADE;
        } else {
            now = Activity.NOT_RUNNING;
        }
        if (now != this.activity) {
            this.activity = now;
            setActive(now != Activity.NOT_RUNNING);
            this.sync = true;
            setChanged();
        }
        if (this.sync) {
            this.sync = false;
            BlockState state = getBlockState();
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** {@code processStep}: gasta a energia do tick e anda; descasca e serra nos pontos certos. */
    private boolean step(Process process, boolean hasBlade, List<ItemStack> secondaries) {
        long perTick = process.perTick();
        if (this.stored < perTick) return false;
        this.stored -= perTick;
        process.tick++;
        float progress = process.progress();
        SWRecipes.Sawmill recipe = process.recipe();
        if (recipe != null) {
            if (!process.stripped && progress >= STRIP_AT) {
                process.stripped = true;
                recipe.strippingSecondaries().forEach(produce -> secondaries.add(produce.stack()));
            }
            if (!process.sawed && progress >= SAW_AT) {
                process.sawed = true;
                if (hasBlade) recipe.secondaryOutputs().forEach(produce -> secondaries.add(produce.stack()));
            }
        }
        if (progress >= 1.0F) process.finished = true;
        return true;
    }

    /** {@code damageStackableItem}: a lâmina perde 5 e some quando acaba. */
    private void wearBlade() {
        if (this.blade.isEmpty() || !this.blade.isDamageableItem()) return;
        int damage = this.blade.getDamageValue() + BLADE_DAMAGE;
        if (damage >= this.blade.getMaxDamage()) this.blade = ItemStack.EMPTY;
        else this.blade.setDamageValue(damage);
    }

    /** {@code DroppingMultiblockOutput}: no inventário da casa {@code local}, ou solto ali seguindo para {@code dir}. */
    private void output(ItemStack stack, BlockPos local, Direction dir) {
        if (stack.isEmpty() || this.level == null) return;
        BlockPos pos = world(local);
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, pos, dir.getOpposite());
        if (target != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = target.insert(ItemVariant.of(stack), stack.getCount(), transaction);
                transaction.commit();
                stack.shrink((int) inserted);
            }
        }
        if (stack.isEmpty()) return;
        ItemEntity item = new ItemEntity(this.level, pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, stack.copy());
        item.setDeltaMovement(0.075 * dir.getStepX(), 0.025, 0.075 * dir.getStepZ());
        this.level.addFreshEntity(item);
    }

    /**
     * {@code insertItemToProcess}: uma tora por vez, até seis; a seguinte só entra quando a última andou 10% (se for
     * igual e não houver já três iguais seguidas) ou metade do caminho. Tira um da pilha quando aceita.
     */
    public boolean accept(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || this.queue.size() >= MAX_QUEUE) return false;
        float distance = 1.0F, minimum = 0.1F;
        Process last = null;
        if (!this.queue.isEmpty()) {
            last = this.queue.getLast();
            distance = last.progress();
            if (!ItemStack.isSameItem(stack, last.input) || this.combinedLogs > 2) {
                if (!simulate) this.combinedLogs = 0;
                minimum = 0.5F;
            }
        } else if (this.combinedLogs > 0) {
            this.combinedLogs = 0;
        }
        if (last != null && distance < minimum) return false;
        if (!simulate) {
            this.queue.add(new Process(stack.copyWithCount(1), 0, false, false));
            this.combinedLogs++;
            this.sync = true;
            setChanged();
        }
        stack.shrink(1);
        return true;
    }

    public List<Process> queue() {
        return List.copyOf(this.queue);
    }

    public ItemStack blade() {
        return this.blade;
    }

    /** Para a cena de fotos e as provas: a lâmina sem passar pelo jogador. */
    public void setBlade(ItemStack blade) {
        this.blade = blade.copyWithCount(1);
        this.sync = true;
        setChanged();
    }

    public Activity activity() {
        return this.activity;
    }

    // --- lâmina e mãos ---

    /**
     * {@code SawmillLogic.click}: ligada e com lâmina, nada se troca — e agachado com a mão vazia, a lâmina corta a
     * mão. Desligada, agachado com a mão vazia tira a lâmina; com uma lâmina na mão, ela entra (a velha volta à mão).
     */
    @Override
    public InteractionResult useItem(Player player, InteractionHand hand, BlockPos local) {
        ItemStack held = player.getItemInHand(hand);
        if (enabled() && !this.blade.isEmpty()) {
            if (this.level != null && !this.level.isClientSide() && player.isShiftKeyDown() && held.isEmpty()) hurt(player);
            return InteractionResult.FAIL;
        }
        if (player.isShiftKeyDown() && !this.blade.isEmpty() && held.isEmpty()) {
            if (this.level != null && !this.level.isClientSide()) {
                player.setItemInHand(hand, this.blade.copy());
                this.blade = ItemStack.EMPTY;
                this.sync = true;
                setChanged();
            }
            return InteractionResult.SUCCESS;
        }
        if (!held.is(SAWBLADES)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (this.level == null || this.level.isClientSide()) return InteractionResult.SUCCESS;
        ItemStack old = this.blade;
        this.blade = held.copyWithCount(1);
        held.shrink(1);
        if (!old.isEmpty()) {
            if (player.getItemInHand(hand).isEmpty()) player.setItemInHand(hand, old);
            else player.drop(old, false, net.minecraft.util.Prediction.SERVER_ONLY);
        }
        this.sync = true;
        setChanged();
        return InteractionResult.SUCCESS;
    }

    /** {@code hurtEntity}: 7 de dano por 80 Flux; nada em quem é invulnerável ou com a serraria desligada. */
    private void hurt(Entity entity) {
        if (entity instanceof Player player && player.getAbilities().invulnerable) return;
        if (!enabled() || !(this.level instanceof ServerLevel server)) return;
        long consumed = Math.min(HURT_ENERGY, this.stored);
        if (consumed <= 0) return;
        this.stored -= consumed;
        setChanged();
        DamageSource source = new DamageSource(server.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DAMAGE));
        entity.hurtServer(server, source, HURT_DAMAGE);
    }

    // --- redstone, entidades, comparador ---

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

    /** {@code onEntityCollision}: o item na casa de entrada entra, um por vez; quem toca a lâmina apanha. */
    @Override
    public void onEntityInside(BlockPos local, Entity entity) {
        if (this.level == null || this.level.isClientSide() || !entity.isAlive() || !enabled()) return;
        if (local.equals(INPUT) && entity instanceof ItemEntity item) {
            ItemStack stack = item.getItem().copy();
            if (stack.isEmpty() || !accept(stack, false)) return;
            if (stack.isEmpty()) item.discard();
            else item.setItem(stack);
        } else if (entity instanceof LivingEntity && !this.blade.isEmpty() && worldBox(SAWBLADE).intersects(entity.getBoundingBox())) {
            hurt(entity);
        }
    }

    /** A vida que resta à lâmina, de 0 a 15, na casa de redstone. */
    @Override
    public int comparator(BlockPos local) {
        if (!local.equals(REDSTONE) || this.blade.isEmpty()) return 0;
        float left = this.blade.getMaxDamage() <= 0 ? 1.0F : 1.0F - (float) this.blade.getDamageValue() / this.blade.getMaxDamage();
        return Mth.ceil(left * 15.0F);
    }

    /** Uma caixa nas coordenadas do molde levada ao mundo, girada com a estrutura. */
    public AABB worldBox(AABB local) {
        Vec3 a = worldPoint(local.minX, local.minY, local.minZ), b = worldPoint(local.maxX, local.maxY, local.maxZ);
        return new AABB(a, b);
    }

    private Vec3 worldPoint(double x, double y, double z) {
        Direction front = facing(), side = front.getCounterClockWise();
        double dx = x - (MASTER.getX() + 0.5), dz = z - (MASTER.getZ() + 0.5);
        return new Vec3(this.worldPosition.getX() + 0.5 + dx * side.getStepX() + dz * front.getStepX(),
                this.worldPosition.getY() + y - MASTER.getY(),
                this.worldPosition.getZ() + 0.5 + dx * side.getStepZ() + dz * front.getStepZ());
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

    /** O que canos e esteiras veem na casa de entrada: só entrada, uma tora por vez direto na fila. */
    public Storage<ItemVariant> insertion() {
        return this.insertion;
    }

    private final class Insertion extends SnapshotParticipant<Snapshot> implements InsertionOnlyStorage<ItemVariant> {
        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            if (maxAmount <= 0 || !accept(resource.toStack(1), true)) return 0;
            updateSnapshots(transaction);
            return accept(resource.toStack(1), false) ? 1 : 0;
        }

        @Override
        protected Snapshot createSnapshot() {
            List<Process> copy = new ArrayList<>(queue.size());
            for (Process process : queue) copy.add(process.copy());
            return new Snapshot(copy, combinedLogs);
        }

        @Override
        protected void readSnapshot(Snapshot snapshot) {
            queue = snapshot.queue();
            combinedLogs = snapshot.combinedLogs();
        }

        @Override
        protected void onFinalCommit() {
            sync = true;
            setChanged();
        }
    }

    // --- cliente ---

    /** {@code tickClient}: a lâmina gira, as toras andam, sai serragem da lâmina e o guincho repete. */
    @Override
    public void clientTick() {
        if (this.level == null) return;
        clientSound.accept(this);
        this.lastSound = this.activity;
        if (this.activity == Activity.NOT_RUNNING) return;
        this.bladeRotation = (this.bladeRotation + 36.0F) % 360.0F;
        Process sawing = null;
        for (Process process : this.queue) {
            process.tick++;
            if (sawing == null && process.sawing()) sawing = process;
        }
        if (sawing == null) {
            this.sawCount = -1;
            return;
        }
        Direction right = right();
        AABB box = worldBox(SAWBLADE);
        var random = this.level.getRandom();
        ItemStack shown = sawing.current(true);
        this.level.addAlwaysVisibleParticle(new ItemParticleOption(ParticleTypes.ITEM, shown.getItem()),
                box.minX + random.nextDouble() * (box.maxX - box.minX), box.minY + random.nextDouble() * (box.maxY - box.minY),
                box.minZ + random.nextDouble() * (box.maxZ - box.minZ),
                random.nextDouble() * right.getStepX() * 0.3, random.nextDouble() * 0.3, random.nextDouble() * right.getStepZ() * 0.3);
        if (++this.sawCount % 21 == 0) {
            this.level.playLocalSound(this.worldPosition, SAW_FULL, SoundSource.BLOCKS, 0.4F, 1.0F, false);
        }
    }

    public float bladeRotation() {
        return this.bladeRotation;
    }

    public Direction facing() {
        return getBlockState().getValue(StoneMultiblockBlock.FACING);
    }

    /** A direção em que as toras andam (o +x do molde). */
    public Direction right() {
        return facing().getCounterClockWise();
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

    /** Ao desmontar, só a lâmina cai ({@code dropExtraItems}); as toras da fila se perdem, como no IE. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null && !this.blade.isEmpty()) {
            Containers.dropItemStack(this.level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, this.blade.copy());
        }
        this.blade = ItemStack.EMPTY;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
        output.putBoolean("RedstoneInverted", this.redstoneInverted);
        output.putInt("CombinedLogs", this.combinedLogs);
        output.putInt("Activity", this.activity.ordinal());
        if (!this.blade.isEmpty()) output.store("Blade", ItemStack.CODEC, this.blade);
        output.store("Queue", Process.CODEC.listOf(), this.queue);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = Math.clamp(input.getLongOr("Energy", 0L), 0L, CAPACITY);
        this.redstoneInverted = input.getBooleanOr("RedstoneInverted", false);
        this.combinedLogs = input.getIntOr("CombinedLogs", 0);
        this.activity = Activity.values()[Math.clamp(input.getIntOr("Activity", 0), 0, Activity.values().length - 1)];
        this.blade = input.read("Blade", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.queue = new ArrayList<>(input.read("Queue", Process.CODEC.listOf()).orElse(List.of()));
    }

    /** Interface de máquina ({@code mifHandler} do IE): serrando, a fila de toras, a energia e a lâmina. */
    @Override
    public java.util.List<net.industrialnexus.steelworks.logic.MachineInterface.Check> machineChecks() {
        return java.util.List.of(
                net.industrialnexus.steelworks.logic.MachineInterface.Check.active(() -> this.activity == Activity.SAWING),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ITEM_INPUT, () -> this.queue.size() / 6.0),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill(net.industrialnexus.steelworks.logic.MachineInterface.ENERGY, () -> net.industrialnexus.steelworks.logic.MachineInterface.energyFill(this.stored, CAPACITY)),
                net.industrialnexus.steelworks.logic.MachineInterface.Check.fill("sawmill/blade", () -> this.blade.isEmpty() ? 0.0 : 1.0 - (double) this.blade.getDamageValue() / this.blade.getMaxDamage()));
    }
}
