package net.industrialnexus.steelworks.menu;

import net.industrialnexus.steelworks.Steelworks;
import net.industrialnexus.steelworks.block.entity.CircuitTableBlockEntity;
import net.industrialnexus.steelworks.item.LogicCircuitItem;
import net.industrialnexus.steelworks.logic.LogicCircuit;
import net.industrialnexus.steelworks.registry.SWComponents;
import net.industrialnexus.steelworks.registry.SWMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Tela da bancada de circuitos ({@code CircuitTableMenu}): as três casas de ingredientes à esquerda, a do circuito a
 * editar e a saída à direita. A tela manda a instrução escolhida (e o nome); a saída mostra o circuito pronto quando há
 * energia e ingredientes, e tirá-lo gasta os dois.
 */
public class CircuitTableMenu extends SWMenu {
    public static final TagKey<Item> PCB = TagKey.create(Registries.ITEM, Steelworks.id("circuits/pcb"));
    public static final TagKey<Item> LOGIC = TagKey.create(Registries.ITEM, Steelworks.id("circuits/logic"));
    public static final TagKey<Item> SOLDER = TagKey.create(Registries.ITEM, Steelworks.id("circuits/solder"));
    public static final int OUTPUT_SLOT = CircuitTableBlockEntity.SIZE;

    private final Container machine;
    private final SimpleContainer output = new SimpleContainer(1);
    private final ContainerData data;
    /** Só no servidor: a bancada, de onde sai a energia. */
    private final @Nullable CircuitTableBlockEntity table;
    private LogicCircuit.@Nullable Instruction instruction;
    private @Nullable String itemName;

    /** Cliente: inventário e dados vazios, preenchidos pela sincronização. */
    public CircuitTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory, new SimpleContainer(CircuitTableBlockEntity.SIZE), new SimpleContainerData(1), pos, null);
    }

    public CircuitTableMenu(int containerId, Inventory inventory, CircuitTableBlockEntity table) {
        this(containerId, inventory, table.inventory(), table.data(), table.getBlockPos(), table);
    }

    private CircuitTableMenu(int containerId, Inventory inventory, Container machine, ContainerData data, BlockPos pos,
                             @Nullable CircuitTableBlockEntity table) {
        super(SWMenus.CIRCUIT_TABLE.get(), containerId, pos);
        this.machine = machine;
        this.data = data;
        this.table = table;
        addSlot(new IngredientSlot(machine, 0, 8, 14, PCB));
        addSlot(new IngredientSlot(machine, 1, 8, 34, LOGIC));
        addSlot(new IngredientSlot(machine, 2, 8, 54, SOLDER));
        addSlot(new LogicUnitMenu.CircuitSlot(machine, CircuitTableBlockEntity.EDIT_SLOT, 175, 24) {
            @Override
            public void setChanged() {
                super.setChanged();
                updateOutput();
            }
        });
        addSlot(new OutputSlot(this.output, 194, 56));
        addPlayerInventory(inventory, 8, 85);
        addDataSlots(data);
    }

    /** {@code IESlot.Tagged}. */
    private final class IngredientSlot extends Slot {
        private final TagKey<Item> tag;

        IngredientSlot(Container container, int slot, int x, int y, TagKey<Item> tag) {
            super(container, slot, x, y, Section.CONTAINER);
            this.tag = tag;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(this.tag);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            updateOutput();
        }
    }

    /** {@code IESlot.NewOutput}: um circuito por vez; tirá-lo gasta a energia e os ingredientes. */
    private final class OutputSlot extends Slot {
        OutputSlot(Container container, int x, int y) {
            super(container, 0, x, y, Section.CONTAINER);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            consumeInputs();
            super.onTake(player, stack);
        }
    }

    public int energy() {
        return this.data.get(0);
    }

    public LogicCircuit.@Nullable Instruction instruction() {
        return this.instruction;
    }

    /** O circuito que está na casa de editar, se houver. */
    public LogicCircuit.@Nullable Instruction editInstruction() {
        return this.machine.getItem(CircuitTableBlockEntity.EDIT_SLOT).get(SWComponents.CIRCUIT_INSTRUCTION.get());
    }

    public ItemStack ingredient(int slot) {
        return this.machine.getItem(slot);
    }

    /** {@code receiveMessageFromScreen}: a instrução escolhida na tela (ou nenhuma) e o nome do circuito. */
    public void receive(LogicCircuit.@Nullable Instruction instruction, @Nullable String itemName) {
        this.instruction = instruction;
        this.itemName = itemName == null || itemName.isEmpty() ? null : itemName;
        updateOutput();
    }

    /** {@code canAssemble}: 5.000 Flux, e o circuito a editar ou os ingredientes que a instrução pede. */
    public boolean canAssemble(LogicCircuit.Instruction instruction, boolean edit) {
        long stored = this.table != null ? this.table.energy().stored() : (long) energy() * net.industrialnexus.machines.energy.Voltages.energy(1);
        if (stored < CircuitTableBlockEntity.ASSEMBLY_ENERGY) return false;
        if (edit) return !this.machine.getItem(CircuitTableBlockEntity.EDIT_SLOT).isEmpty();
        for (int i = 0; i < CircuitTableBlockEntity.SLOT_TYPES.length; i++) {
            if (this.machine.getItem(i).getCount() < instruction.ingredientAmount(i)) return false;
        }
        return true;
    }

    /** {@code consumeInputs}: só no servidor, que é quem tem a energia. */
    private void consumeInputs() {
        if (this.instruction == null || this.table == null) return;
        boolean edit = editInstruction() != null;
        this.table.energy().use(CircuitTableBlockEntity.ASSEMBLY_ENERGY);
        if (edit) {
            this.machine.getItem(CircuitTableBlockEntity.EDIT_SLOT).shrink(1);
        } else {
            for (int i = 0; i < CircuitTableBlockEntity.SLOT_TYPES.length; i++) {
                this.machine.getItem(i).shrink(this.instruction.ingredientAmount(i));
            }
        }
        this.machine.setChanged();
        updateOutput();
    }

    /** {@code updateOutput}: o circuito pronto (com o nome, se houver) ou nada. Só o servidor decide. */
    private void updateOutput() {
        if (this.table == null) return;
        ItemStack result = ItemStack.EMPTY;
        if (this.instruction != null && canAssemble(this.instruction, editInstruction() != null)) {
            result = LogicCircuitItem.build(this.instruction);
            if (this.itemName != null) result.set(DataComponents.CUSTOM_NAME, Component.literal(this.itemName));
        }
        if (!ItemStack.matches(this.output.getItem(0), result)) this.output.setItem(0, result);
    }

    /** No IE a saída só se refazia quando as casas mudavam; aqui também quando a energia chega. */
    @Override
    public void broadcastChanges() {
        updateOutput();
        super.broadcastChanges();
    }

    /** Tirar o circuito com shift: vai para o inventário e gasta como no clique ({@code onTake}). */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index != OUTPUT_SLOT) return super.quickMoveStack(player, index);
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!moveItemStackTo(stack, OUTPUT_SLOT + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        slot.setByPlayer(ItemStack.EMPTY);
        slot.onTake(player, original);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockPos pos = pos();
        return player.level().getBlockEntity(pos) instanceof CircuitTableBlockEntity
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
