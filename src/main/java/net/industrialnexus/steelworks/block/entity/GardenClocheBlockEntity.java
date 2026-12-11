package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.ic2.fluid.StoredFluid;
import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.GardenClocheBlock;
import net.industrialnexus.steelworks.menu.GardenClocheMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Redoma de cultivo ({@code ClocheBlockEntity} do IE), na parte de baixo: solo e semente, o fertilizante, quatro casas
 * de colheita, o tanque de 4 baldes e 16 000 Flux. Com receita, uma dose de fertilizante dissolvida e 8 Flux por tick,
 * a planta cresce {@code fertilizerMod} por tick até o tempo da receita; aí a colheita vai para as casas de saída, se
 * couber inteira. Cada dose gasta 250 mB do tanque e dura 6000 ticks de trabalho; um fertilizante na casa dele
 * multiplica a velocidade da dose. A cada 8 ticks até 16 itens de cada casa saem pela portinhola do meio. Com sinal de
 * redstone nada anda, nem o desenho ({@code canTickAny}).
 */
public class GardenClocheBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    public static final int SLOT_SOIL = 0;
    public static final int SLOT_SEED = 1;
    public static final int SLOT_FERTILIZER = 2;
    public static final int FIRST_OUTPUT = 3;
    public static final int SLOTS = 7;
    public static final long TANK = 4 * FluidConstants.BUCKET;
    public static final long CAPACITY = Voltages.energy(16_000);
    /** {@code cloche_consumption}: Flux por tick de trabalho. */
    public static final long CONSUMPTION = Voltages.energy(8);
    /** {@code cloche_fertilizer}: ticks de trabalho de uma dose. */
    public static final int FERTILIZER_TICKS = 6000;
    /** {@code cloche_fluid}: 250 mB por dose. */
    public static final long FLUID_PER_DOSE = FluidConstants.BUCKET / 4;
    /** {@code cloche_growth_mod}. */
    public static final double GROWTH_MOD = 1.0;
    public static final int DATA_ENERGY = 0;
    public static final int DATA_FLUID = 1;
    public static final int DATA_AMOUNT = 2;
    public static final int DATA_FERTILIZER = 3;
    /** O modificador de crescimento, em milésimos. */
    public static final int DATA_FERTILIZER_MOD = 4;
    /** O progresso da tela, em milésimos ({@code getGuiProgress}). */
    public static final int DATA_PROGRESS = 5;
    public static final int DATA_COUNT = 6;

    private final SimpleContainer inventory = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            GardenClocheBlockEntity.this.setChanged();
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return isStackValid(slot, stack);
        }
    };
    /** {@code max(256, consumption)} de entrada, como o {@code MutableEnergyStorage} do IE. */
    private final MachineEnergy energy = new MachineEnergy(this, Voltages.forPower(CONSUMPTION), CAPACITY,
            Math.max(Voltages.energy(256), CONSUMPTION));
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
        protected boolean canInsert(FluidVariant variant) {
            return SWRecipes.clocheFluid(variant.getFluid());
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ENERGY -> (int) (energy.stored() / Voltages.energy(1));
                case DATA_FLUID -> tank.isResourceBlank() ? -1 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid());
                case DATA_AMOUNT -> (int) (tank.amount * 1000 / FluidConstants.BUCKET);
                case DATA_FERTILIZER -> fertilizerAmount;
                case DATA_FERTILIZER_MOD -> Math.round(fertilizerMod * 1000);
                case DATA_PROGRESS -> Math.round(guiProgress() * 1000);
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
    private int fertilizerAmount;
    private float fertilizerMod = 1.0F;
    private float growth;
    /** Cliente: o crescimento desenhado, que anda sozinho entre as sincronizações. */
    public float renderGrowth;
    public boolean renderActive;
    /** O que o cliente desenha da última vez que foi mandado: solo, semente, fluido e se há dose. */
    private @Nullable List<Object> lastVisual;
    private @Nullable Storage<ItemVariant> fertilizerInput;
    private @Nullable Storage<ItemVariant> outputs;

    public GardenClocheBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.GARDEN_CLOCHE.get(), pos, state);
    }

    // --- trabalho ---

    public void serverTick() {
        if (this.level == null || this.level.hasNeighborSignal(this.worldPosition)) return;
        ItemStack seed = this.inventory.getItem(SLOT_SEED);
        if (!seed.isEmpty()) {
            SWRecipes.Cloche recipe = recipe();
            boolean consume = false;
            if (recipe != null && this.fertilizerAmount > 0 && this.energy.stored() >= CONSUMPTION) {
                if (this.growth >= recipe.time()) {
                    List<ItemStack> outputs = recipe.roll(this.level.getRandom());
                    if (fits(outputs)) {
                        for (ItemStack output : outputs) insert(output);
                        this.growth = 0.0F;
                        consume = true;
                    }
                } else {
                    this.growth = (float) (this.growth + GROWTH_MOD * this.fertilizerMod);
                    consume = true;
                    if (this.level.getGameTime() % 32L == ((this.worldPosition.getX() ^ this.worldPosition.getZ()) & 31)) sync();
                }
                if (consume) {
                    this.energy.use(CONSUMPTION);
                    this.fertilizerAmount--;
                    if (!this.renderActive) {
                        this.renderActive = true;
                        sync();
                    }
                }
            } else {
                this.growth = 0.0F;
                if (this.renderActive) {
                    this.renderActive = false;
                    sync();
                }
            }
            if (this.fertilizerAmount <= 0 && this.tank.amount >= FLUID_PER_DOSE) {
                this.fertilizerMod = 1.0F;
                this.tank.amount -= FLUID_PER_DOSE;
                if (this.tank.amount <= 0) this.tank.variant = FluidVariant.blank();
                ItemStack fertilizer = this.inventory.getItem(SLOT_FERTILIZER);
                if (!fertilizer.isEmpty()) {
                    float modifier = SWRecipes.fertilizer(fertilizer);
                    if (modifier > 0.0F) {
                        this.fertilizerMod *= modifier;
                        fertilizer.shrink(1);
                        this.inventory.setChanged();
                    }
                }
                this.fertilizerAmount = FERTILIZER_TICKS;
            }
            setChanged();
        } else {
            this.growth = 0.0F;
        }
        if (this.level.getGameTime() % 8L == 0L) pushOutputs();
        List<Object> visual = visual();
        if (!visual.equals(this.lastVisual)) {
            this.lastVisual = visual;
            sync();
        }
    }

    /** Cliente: a planta cresce no desenho e, de vez em quando, um pó vermelho sobe do alto da redoma. */
    public void clientTick() {
        if (this.level == null || this.level.hasNeighborSignal(this.worldPosition) || !this.renderActive) return;
        SWRecipes.Cloche recipe = recipe();
        if (recipe == null || this.fertilizerAmount <= 0) return;
        double add = GROWTH_MOD * this.fertilizerMod;
        if (this.renderGrowth < recipe.time() + add) this.renderGrowth = (float) (this.renderGrowth + add);
        else this.renderGrowth = 0.0F;
        if (this.level.getRandom().nextInt(8) == 0) {
            this.level.addParticle(new DustParticleOptions(0x8C1A1A, 1.0F), this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 2.6875, this.worldPosition.getZ() + 0.5, 0.25, 0.25, 0.25);
        }
    }

    /** A receita do solo, da semente e do fluido de agora ({@code cachedRecipe}). */
    public SWRecipes.@Nullable Cloche recipe() {
        return SWRecipes.cloche(this.inventory.getItem(SLOT_SEED), this.inventory.getItem(SLOT_SOIL),
                this.tank.isResourceBlank() ? Fluids.EMPTY : this.tank.variant.getFluid());
    }

    /** Se toda a colheita cabe nas quatro casas, cada saída numa casa ({@code canFit} do IE). */
    private boolean fits(List<ItemStack> outputs) {
        int canFit = 0;
        boolean[] emptySlotsUsed = new boolean[SLOTS - FIRST_OUTPUT];
        for (ItemStack output : outputs) {
            if (output.isEmpty()) continue;
            for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
                ItemStack existing = this.inventory.getItem(slot);
                if (existing.isEmpty() && !emptySlotsUsed[slot - FIRST_OUTPUT]
                        || ItemStack.isSameItemSameComponents(existing, output) && existing.getCount() + output.getCount() <= existing.getMaxStackSize()) {
                    canFit++;
                    if (existing.isEmpty()) emptySlotsUsed[slot - FIRST_OUTPUT] = true;
                    break;
                }
            }
        }
        return canFit >= outputs.size();
    }

    private void insert(ItemStack output) {
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            ItemStack existing = this.inventory.getItem(slot);
            if (existing.isEmpty()) {
                this.inventory.setItem(slot, output.copy());
                return;
            }
            if (ItemStack.isSameItemSameComponents(existing, output) && existing.getCount() + output.getCount() <= existing.getMaxStackSize()) {
                existing.grow(output.getCount());
                this.inventory.setChanged();
                return;
            }
        }
    }

    /** Até 16 de cada casa de saída para o inventário em frente à portinhola do meio. */
    private void pushOutputs() {
        Direction facing = facing();
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, this.worldPosition.above().relative(facing.getOpposite()), facing);
        if (target == null) return;
        for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) {
            ItemStack stack = this.inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            int count = Math.min(stack.getCount(), 16);
            try (Transaction transaction = Transaction.openOuter()) {
                long moved = target.insert(ItemVariant.of(stack), count, transaction);
                if (moved > 0) {
                    transaction.commit();
                    stack.shrink((int) moved);
                    if (stack.isEmpty()) this.inventory.setItem(slot, ItemStack.EMPTY);
                    else this.inventory.setChanged();
                }
            }
        }
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(GardenClocheBlock.FACING) ? state.getValue(GardenClocheBlock.FACING) : Direction.NORTH;
    }

    /** {@code getGuiProgress}: o crescimento sobre o tempo da receita. */
    public float guiProgress() {
        SWRecipes.Cloche recipe = recipe();
        return recipe == null ? 0.0F : Math.clamp(this.growth / recipe.time(), 0.0F, 1.0F);
    }

    // --- casas, tanque e energia ---

    /** Só o fertilizante vale na casa dele; as outras aceitam tudo ({@code isStackValid}). */
    public boolean isStackValid(int slot, ItemStack stack) {
        return slot != SLOT_FERTILIZER || SWRecipes.fertilizer(stack) > 0.0F;
    }

    public SimpleContainer inventory() {
        return this.inventory;
    }

    public ContainerData data() {
        return this.data;
    }

    public MachineEnergy energy() {
        return this.energy;
    }

    public SingleVariantStorage<FluidVariant> tank() {
        return this.tank;
    }

    public int fertilizerAmount() {
        return this.fertilizerAmount;
    }

    public float fertilizerMod() {
        return this.fertilizerMod;
    }

    public float growth() {
        return this.growth;
    }

    /** A casa do fertilizante vista de fora: só entra ({@code inputHandler}). */
    public Storage<ItemVariant> fertilizerInput() {
        if (this.fertilizerInput == null) {
            ContainerStorage all = ContainerStorage.of(this.inventory, null);
            this.fertilizerInput = new FilteringStorage<>(all.getSlot(SLOT_FERTILIZER)) {
                @Override
                protected boolean canInsert(ItemVariant resource) {
                    return isStackValid(SLOT_FERTILIZER, resource.toStack());
                }

                @Override
                protected boolean canExtract(ItemVariant resource) {
                    return false;
                }
            };
        }
        return this.fertilizerInput;
    }

    /** As quatro casas de colheita vistas de fora: só saem ({@code outputHandler}). */
    public Storage<ItemVariant> outputs() {
        if (this.outputs == null) {
            ContainerStorage all = ContainerStorage.of(this.inventory, null);
            List<Storage<ItemVariant>> slots = new ArrayList<>();
            for (int slot = FIRST_OUTPUT; slot < SLOTS; slot++) slots.add(FilteringStorage.extractOnlyOf(all.getSlot(slot)));
            this.outputs = new CombinedStorage<>(slots);
        }
        return this.outputs;
    }

    // --- sincronização ---

    private List<Object> visual() {
        return List.of(this.inventory.getItem(SLOT_SOIL).getItem(), this.inventory.getItem(SLOT_SEED).getItem(),
                this.tank.isResourceBlank() ? Fluids.EMPTY : this.tank.variant.getFluid(), this.fertilizerAmount > 0,
                Objects.hashCode(this.fertilizerMod));
    }

    private void sync() {
        setChanged();
        if (this.level != null) this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.inventory);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < SLOTS; slot++) output.store("Slot" + slot, ItemStack.OPTIONAL_CODEC, this.inventory.getItem(slot));
        if (this.tank.amount > 0) output.store("Tank", StoredFluid.CODEC, new StoredFluid(this.tank.variant, this.tank.amount));
        this.energy.save(output);
        output.putInt("FertilizerAmount", this.fertilizerAmount);
        output.putFloat("FertilizerMod", this.fertilizerMod);
        output.putFloat("Growth", this.growth);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < SLOTS; slot++) {
            this.inventory.setItem(slot, input.read("Slot" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        StoredFluid fluid = input.read("Tank", StoredFluid.CODEC).orElse(null);
        this.tank.variant = fluid == null ? FluidVariant.blank() : fluid.variant();
        this.tank.amount = fluid == null ? 0 : Math.min(TANK, fluid.amount());
        this.energy.load(input);
        this.fertilizerAmount = input.getIntOr("FertilizerAmount", 0);
        this.fertilizerMod = input.getFloatOr("FertilizerMod", 1.0F);
        this.growth = input.getFloatOr("Growth", 0.0F);
        // só a sincronização traz estes dois ({@code receiveMessageFromServer})
        this.renderGrowth = this.growth;
        this.renderActive = input.getBooleanOr("RenderActive", false);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putBoolean("RenderActive", this.renderActive);
        return tag;
    }

    // --- tela ---

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GardenClocheMenu(id, inventory, this);
    }

    // --- provas ---

    public void setFluid(Fluid fluid, long amount) {
        this.tank.variant = amount <= 0 || fluid == Fluids.EMPTY ? FluidVariant.blank() : FluidVariant.of(fluid);
        this.tank.amount = Math.clamp(amount, 0, TANK);
        setChanged();
    }

    /** Também manda ao cliente: o desenho da planta começa daí. */
    public void setGrowth(float growth) {
        this.growth = growth;
        sync();
    }
}
