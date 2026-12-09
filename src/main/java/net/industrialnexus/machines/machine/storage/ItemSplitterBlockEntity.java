package net.industrialnexus.machines.machine.storage;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.IMMachineBlock;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Divisor de itens ({@code ItemSplitterTile}): a cada 5 ticks coloca 1 item no primeiro slot do inventário da frente
 * que ainda tem menos que o tamanho escolhido (1 a 64). Serve para deixar cada slot de uma máquina com a mesma
 * quantidade, como a grade do fabricante com fluidos. Não usa energia.
 */
public class ItemSplitterBlockEntity extends MachineBlockEntity {
    public static final int BUTTON_DECREASE = 0;
    public static final int BUTTON_INCREASE = 1;
    public static final int INTERVAL = 5;

    private final MachineInventory input;
    private int size = 1;
    private int tick;

    public ItemSplitterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ITEM_SPLITTER.get(), pos, state, 0);
        this.input = addInventory("input", 3, DyeColor.BLUE, 18, 25, 1, stack -> true, false).setLockable();
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel) || ++this.tick < INTERVAL) return;
        this.tick = 0;
        BlockState state = getBlockState();
        Direction facing = state.hasProperty(IMMachineBlock.FACING) ? state.getValue(IMMachineBlock.FACING) : Direction.NORTH;
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, this.worldPosition.relative(facing), facing.getOpposite());
        if (target == null) return;
        if (target instanceof SlottedStorage<ItemVariant> slotted) {
            for (int index = 0; index < slotted.getSlotCount(); index++) {
                SingleSlotStorage<ItemVariant> slot = slotted.getSlot(index);
                if (!slot.isResourceBlank() && (slot.getAmount() >= this.size || slot.getAmount() >= slot.getResource().toStack().getMaxStackSize())) continue;
                if (insertOne(slot)) return;
            }
        } else {
            insertOne(target);
        }
    }

    private boolean insertOne(Storage<ItemVariant> target) {
        for (int slot = 0; slot < this.input.size(); slot++) {
            ItemStack stack = this.input.getItem(slot);
            if (stack.isEmpty()) continue;
            try (Transaction transaction = Transaction.openOuter()) {
                if (target.insert(ItemVariant.of(stack), 1, transaction) == 1) {
                    transaction.commit();
                    stack.shrink(1);
                    this.input.container().setChanged();
                    return true;
                }
            }
        }
        return false;
    }

    public int size() {
        return this.size;
    }

    public void setSize(int size) {
        this.size = Math.clamp(size, 1, 64);
        setChanged();
    }

    @Override
    public boolean handleButton(int id, @Nullable Player player) {
        if (id != BUTTON_DECREASE && id != BUTTON_INCREASE) return false;
        setSize(this.size + (id == BUTTON_INCREASE ? 1 : -1));
        return true;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.size : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(44, 28, menu -> Component.translatable("gui.industrialnexus.splitter.size", menu.extra(0)));
        gui.button(BUTTON_DECREASE, 44, 42, 16, 12, menu -> Component.literal("-"));
        gui.button(BUTTON_INCREASE, 62, 42, 16, 12, menu -> Component.literal("+"));
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("size", this.size);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.size = Math.clamp(input.getIntOr("size", 1), 1, 64);
    }

    public MachineInventory input() {
        return this.input;
    }
}
