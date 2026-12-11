package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.industrialnexus.machines.energy.MachineEnergy;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.steelworks.block.WorkbenchBlock;
import net.industrialnexus.steelworks.menu.CircuitTableMenu;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Bancada de circuitos do engenheiro ({@code CircuitTableBlockEntity}), só no mestre: as casas da placa, dos tubos de
 * vácuo e da solda, a casa do circuito a editar e a energia. Cada circuito montado (ou editado) gasta 5.000 Flux; a
 * tomada é atrás da outra metade da mesa.
 */
public class CircuitTableBlockEntity extends BlockEntity implements ExtendedMenuProvider<BlockPos> {
    /** {@code SLOT_TYPES}: o que vai em cada casa de ingrediente, na ordem das casas. */
    public static final String[] SLOT_TYPES = {"backplane", "logic", "solder"};
    /** {@code getEditSlot}. */
    public static final int EDIT_SLOT = SLOT_TYPES.length;
    public static final int SIZE = SLOT_TYPES.length + 1;
    public static final long CAPACITY = Voltages.energy(32_000);
    public static final long ASSEMBLY_ENERGY = Voltages.energy(5_000);

    private final SimpleContainer inventory = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            CircuitTableBlockEntity.this.setChanged();
        }
    };
    /** {@code makeEnergyInput}: como na redoma, 256 Flux por batida de entrada. */
    private final MachineEnergy energy = new MachineEnergy(this, Voltages.LOW, CAPACITY, Voltages.energy(256));
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return (int) (CircuitTableBlockEntity.this.energy.stored() / Voltages.energy(1));
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public CircuitTableBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CIRCUIT_TABLE.get(), pos, state);
    }

    public SimpleContainer inventory() {
        return this.inventory;
    }

    public MachineEnergy energy() {
        return this.energy;
    }

    public ContainerData data() {
        return this.data;
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(WorkbenchBlock.FACING) ? state.getValue(WorkbenchBlock.FACING) : Direction.NORTH;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) Containers.dropContents(this.level, pos, this.inventory);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        for (int slot = 0; slot < SIZE; slot++) output.store("Slot" + slot, ItemStack.OPTIONAL_CODEC, this.inventory.getItem(slot));
        this.energy.save(output);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (int slot = 0; slot < SIZE; slot++) {
            this.inventory.getItems().set(slot, input.read("Slot" + slot, ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        }
        this.energy.load(input);
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CircuitTableMenu(containerId, inventory, this);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public BlockPos getScreenOpeningData(ServerPlayer player) {
        return this.worldPosition;
    }
}
