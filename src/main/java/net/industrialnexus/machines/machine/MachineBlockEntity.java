package net.industrialnexus.machines.machine;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergyUnits;
import net.industrialnexus.energy.api.MultimeterReadable;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.menu.MachineMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Base das máquinas do Industrial Machines (no lugar do {@code SidedTileEntity} da TeslaCoreLib): inventários
 * coloridos, tanques, slots de addon, GUI genérica, salvamento e acesso por canos em todas as faces.
 */
public abstract class MachineBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos>, MultimeterReadable {
    public static final int MAX_TANKS = 4;
    public static final int EXTRA_DATA = 8;
    /** Campos sincronizados com a GUI; cada um viaja em dois pedaços de 16 bits. */
    public static final int DATA_ENERGY = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_WORK = 2;
    public static final int DATA_POWER = 3;
    public static final int DATA_TANKS = 4;
    public static final int DATA_EXTRA = DATA_TANKS + 3 * MAX_TANKS;
    /** Quais inventários estão travados (um bit por inventário). */
    public static final int DATA_LOCKS = DATA_EXTRA + EXTRA_DATA;
    public static final int DATA_COUNT = DATA_LOCKS + 1;
    /** Id do botão de trava, longe dos ids que cada máquina usa. */
    public static final int BUTTON_LOCK_ALL = 200;

    private final List<MachineInventory> inventories = new ArrayList<>();
    private final List<MachineTank> tanks = new ArrayList<>();
    private final SimpleContainer addons;
    private @Nullable MachineGui gui;
    private @Nullable Storage<ItemVariant> itemStorage;
    private @Nullable Storage<FluidVariant> fluidStorage;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            int value = dataValue(index / 2);
            return (index & 1) == 0 ? value & 0xFFFF : (value >>> 16) & 0xFFFF;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT * 2;
        }
    };

    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int addonSlots) {
        super(type, pos, state);
        this.addons = new SimpleContainer(addonSlots) {
            @Override
            public void setChanged() {
                super.setChanged();
                MachineBlockEntity.this.setChanged();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return canInstallAddon(stack);
            }
        };
    }

    protected MachineInventory addInventory(String name, int size, DyeColor color, int x, int y, int columns,
                                            Predicate<ItemStack> insert, boolean extract) {
        return addInventory(name, size, color, x, y, columns, (MachineInventory.SlotFilter) (slot, stack) -> insert.test(stack), extract);
    }

    protected MachineInventory addInventory(String name, int size, DyeColor color, int x, int y, int columns,
                                            MachineInventory.SlotFilter insert, boolean extract) {
        MachineInventory inventory = new MachineInventory(name, size, color, x, y, columns, insert, extract, this::setChanged);
        this.inventories.add(inventory);
        this.itemStorage = null;
        return inventory;
    }

    protected MachineTank addTank(String name, int capacityMb, DyeColor color, int x, int y, Predicate<FluidVariant> filter,
                                  boolean insert, boolean extract) {
        MachineTank tank = new MachineTank(name, capacityMb, color, x, y, filter, insert, extract, this::setChanged);
        this.tanks.add(tank);
        this.fluidStorage = null;
        return tank;
    }

    public abstract void serverTick();

    public @Nullable EnergyNode energyNode() {
        return null;
    }

    public List<MachineInventory> inventories() {
        return this.inventories;
    }

    public List<MachineTank> tanks() {
        return this.tanks;
    }

    public SimpleContainer addons() {
        return this.addons;
    }

    // ── addons ────────────────────────────────────────────────────────────
    public boolean canInstallAddon(ItemStack stack) {
        return stack.getItem() instanceof AddonItem addon && addon.canInstall(this);
    }

    /** Nível do addon instalado daquele tipo (0 = nenhum). */
    public int addonTier(AddonItem.Type type) {
        int best = 0;
        for (int slot = 0; slot < this.addons.getContainerSize(); slot++) {
            if (this.addons.getItem(slot).getItem() instanceof AddonItem addon && addon.type() == type) {
                best = Math.max(best, addon.tier());
            }
        }
        return best;
    }

    /** Quais addons a máquina aceita (alcance nas máquinas com área, velocidade nas elétricas...). */
    public boolean acceptsAddon(AddonItem.Type type) {
        return false;
    }

    // ── canos ─────────────────────────────────────────────────────────────
    public Storage<ItemVariant> itemStorage(@Nullable Direction side) {
        if (this.itemStorage == null) {
            List<Storage<ItemVariant>> parts = new ArrayList<>();
            for (MachineInventory inventory : this.inventories) {
                parts.add(new FilteringStorage<>(ContainerStorage.of(inventory.container(), null)) {
                    @Override
                    protected boolean canInsert(ItemVariant resource) {
                        return inventory.canInsert(resource.toStack());
                    }

                    @Override
                    protected boolean canExtract(ItemVariant resource) {
                        return inventory.canExtract();
                    }
                });
            }
            this.itemStorage = new CombinedStorage<>(parts);
        }
        return this.itemStorage;
    }

    public @Nullable Storage<FluidVariant> fluidStorage(@Nullable Direction side) {
        if (this.tanks.isEmpty()) return null;
        if (this.fluidStorage == null) {
            List<Storage<FluidVariant>> parts = new ArrayList<>();
            for (MachineTank tank : this.tanks) parts.add(tank.exposed());
            this.fluidStorage = new CombinedStorage<>(parts);
        }
        return this.fluidStorage;
    }

    // ── GUI ───────────────────────────────────────────────────────────────
    public MachineGui gui() {
        if (this.gui == null) {
            this.gui = new MachineGui();
            buildGui(this.gui);
            if (hasLockableInventories()) {
                this.gui.button(BUTTON_LOCK_ALL, 8, 82, 52, 12, menu -> Component.translatable(
                        menu.value(DATA_LOCKS) != 0 ? "gui.industrialnexus.unlock" : "gui.industrialnexus.lock"));
            }
        }
        return this.gui;
    }

    public boolean hasLockableInventories() {
        for (MachineInventory inventory : this.inventories) {
            if (inventory.lockable()) return true;
        }
        return false;
    }

    /** Bits dos inventários travados, para a GUI saber o estado do botão. */
    public int lockMask() {
        int mask = 0;
        for (int index = 0; index < this.inventories.size(); index++) {
            if (this.inventories.get(index).locked()) mask |= 1 << index;
        }
        return mask;
    }

    /** Botões da GUI: a trava é tratada aqui, o resto vai para a máquina. */
    public final boolean onButton(int id, Player player) {
        if (id != BUTTON_LOCK_ALL) return handleButton(id, player);
        boolean lock = lockMask() == 0;
        for (MachineInventory inventory : this.inventories) inventory.setLocked(lock);
        setChanged();
        return true;
    }

    /** Botões e textos extras; slots, tanques e barras já aparecem sozinhos. */
    protected void buildGui(MachineGui gui) {
    }

    /** Botão da GUI apertado (no servidor). */
    public boolean handleButton(int id, Player player) {
        return false;
    }

    public ContainerData data() {
        return this.data;
    }

    public boolean hasEnergy() {
        return energyCapacity() > 0;
    }

    protected long energyStored() {
        return 0;
    }

    protected long energyCapacity() {
        return 0;
    }

    /** Barra de trabalho de 0 a 1.000. */
    protected int workProgress() {
        return 0;
    }

    /** Potência recebida ou entregue no último tick, em CW. */
    protected long lastPower() {
        return 0;
    }

    /** Campos extras de cada máquina (0 a {@link #EXTRA_DATA}-1). */
    protected int extraData(int index) {
        return 0;
    }

    private int dataValue(int field) {
        if (field >= DATA_TANKS && field < DATA_EXTRA) {
            int index = (field - DATA_TANKS) / 3;
            if (index >= this.tanks.size()) return 0;
            MachineTank tank = this.tanks.get(index);
            return switch ((field - DATA_TANKS) % 3) {
                case 0 -> tank.isResourceBlank() ? 0 : BuiltInRegistries.FLUID.getId(tank.variant.getFluid()) + 1;
                case 1 -> clamp(tank.amountMb());
                default -> clamp(tank.capacityMb());
            };
        }
        if (field == DATA_LOCKS) return lockMask();
        if (field >= DATA_EXTRA) return extraData(field - DATA_EXTRA);
        return switch (field) {
            case DATA_ENERGY -> clamp(energyStored() / EnergyUnits.TICKS_PER_HOUR);
            case DATA_CAPACITY -> clamp(energyCapacity() / EnergyUnits.TICKS_PER_HOUR);
            case DATA_WORK -> workProgress();
            case DATA_POWER -> clamp(lastPower());
            default -> 0;
        };
    }

    protected static int clamp(long value) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new MachineMenu(containerId, inventory, this);
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }

    // ── multímetro ────────────────────────────────────────────────────────
    @Override
    public void multimeterReading(List<Double> values, List<String> units) {
        for (MachineTank tank : this.tanks) {
            if (tank.isResourceBlank()) continue;
            values.add((double) tank.amountMb());
            units.add("CL");
            return;
        }
    }

    // ── salvamento ────────────────────────────────────────────────────────
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (MachineInventory inventory : this.inventories) {
            saveContainer(output, inventory.name(), inventory.container());
            if (!inventory.lockable()) continue;
            output.putBoolean(inventory.name() + "_locked", inventory.locked());
            List<ItemStack> ghosts = new ArrayList<>();
            for (int slot = 0; slot < inventory.size(); slot++) ghosts.add(inventory.ghost(slot));
            output.store(inventory.name() + "_ghosts", ItemStack.OPTIONAL_CODEC.listOf(), ghosts);
        }
        saveContainer(output, "addons", this.addons);
        for (MachineTank tank : this.tanks) {
            output.store(tank.name() + "_fluid", FluidVariant.CODEC, tank.variant);
            output.putLong(tank.name() + "_amount", tank.amount);
        }
        saveMachine(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (MachineInventory inventory : this.inventories) {
            loadContainer(input, inventory.name(), inventory.container());
            if (!inventory.lockable()) continue;
            input.read(inventory.name() + "_ghosts", ItemStack.OPTIONAL_CODEC.listOf()).ifPresent(ghosts -> {
                for (int slot = 0; slot < ghosts.size() && slot < inventory.size(); slot++) inventory.setGhost(slot, ghosts.get(slot));
            });
            if (input.getBooleanOr(inventory.name() + "_locked", false)) inventory.relock();
        }
        loadContainer(input, "addons", this.addons);
        for (MachineTank tank : this.tanks) {
            tank.variant = input.read(tank.name() + "_fluid", FluidVariant.CODEC).orElse(FluidVariant.blank());
            tank.amount = tank.variant.isBlank() ? 0 : Math.clamp(input.getLongOr(tank.name() + "_amount", 0L), 0L, tank.capacity());
        }
        loadMachine(input);
    }

    protected void saveMachine(ValueOutput output) {
    }

    protected void loadMachine(ValueInput input) {
    }

    private static void saveContainer(ValueOutput output, String key, SimpleContainer container) {
        List<ItemStack> stacks = new ArrayList<>(container.getContainerSize());
        for (int slot = 0; slot < container.getContainerSize(); slot++) stacks.add(container.getItem(slot));
        output.store(key, ItemStack.OPTIONAL_CODEC.listOf(), stacks);
    }

    private static void loadContainer(ValueInput input, String key, SimpleContainer container) {
        List<ItemStack> stacks = input.read(key, ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            container.setItem(slot, slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level == null) return;
        for (MachineInventory inventory : this.inventories) Containers.dropContents(this.level, pos, inventory.container());
        Containers.dropContents(this.level, pos, this.addons);
    }
}
