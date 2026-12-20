package net.industrialnexus.storage.block.entity;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.storage.block.BusBlock;
import net.industrialnexus.storage.craft.CraftPattern;
import net.industrialnexus.storage.craft.PatternItem;
import net.industrialnexus.storage.registry.ASBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Provedor de Padrões: guarda nove padrões de processamento e fica de frente para uma máquina. Quando a rede precisa
 * de um deles, o controlador manda os ingredientes para o inventário à frente; o resultado tem de voltar à rede por
 * conta do jogador (um Barramento de Importação na saída da máquina, por exemplo).
 */
public class PatternProviderBlockEntity extends MachineBlockEntity {
    public static final int SLOTS = 9;

    private final MachineInventory patterns;
    /** O que a máquina (ou um cano) devolve aqui vai para a rede. */
    private final MachineInventory returns;

    public PatternProviderBlockEntity(BlockPos pos, BlockState state) {
        super(ASBlockEntities.PATTERN_PROVIDER.get(), pos, state, 0);
        this.patterns = addInventory("patterns", SLOTS, DyeColor.PURPLE, 7, 44, SLOTS, (MachineInventory.SlotFilter) (slot, stack) -> {
            CraftPattern pattern = PatternItem.pattern(stack);
            return slot >= 0 && pattern != null && pattern.processing();
        }, false).setSlotLimit(1);
        this.returns = addInventory("returns", SLOTS, DyeColor.ORANGE, 7, 96, SLOTS, stack -> true, false);
    }

    public MachineInventory returnSlots() {
        return this.returns;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.background("industrialnexus:textures/gui/storage/pattern_provider.png", 176, 215);
        gui.text(8, 34, menu -> Component.translatable("gui.industrialnexus.pattern_provider.patterns"));
        gui.text(8, 86, menu -> Component.translatable("gui.industrialnexus.pattern_provider.returns"));
    }

    @Override
    public void serverTick() {
        if (this.level == null || (this.level.getGameTime() + this.worldPosition.asLong()) % 10 != 0 || this.returns.isEmpty()) return;
        net.industrialnexus.storage.network.StorageNetwork network = net.industrialnexus.storage.network.StorageNetworks.find(this.level, this.worldPosition);
        if (network == null || !network.online()) return;
        boolean changed = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            net.minecraft.world.item.ItemStack stack = this.returns.getItem(slot);
            if (stack.isEmpty()) continue;
            long stored = network.insert(ItemVariant.of(stack), stack.getCount(), false);
            if (stored > 0) {
                stack.shrink((int) stored);
                changed = true;
            }
        }
        if (changed) this.returns.container().setChanged();
    }

    public MachineInventory patternSlots() {
        return this.patterns;
    }

    public boolean holds(CraftPattern wanted) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (wanted.equals(PatternItem.pattern(this.patterns.getItem(slot)))) return true;
        }
        return false;
    }

    public void collectPatterns(List<CraftPattern> out) {
        for (int slot = 0; slot < SLOTS; slot++) {
            CraftPattern pattern = PatternItem.pattern(this.patterns.getItem(slot));
            if (pattern != null && pattern.processing()) out.add(pattern);
        }
    }

    /** Põe os ingredientes todos no inventário à frente, ou nenhum. Falso se não há inventário ou não coube tudo. */
    public boolean push(Map<ItemVariant, Long> items) {
        if (this.level == null) return false;
        Direction facing = getBlockState().getValue(BusBlock.FACING);
        Storage<ItemVariant> target = ItemStorage.SIDED.find(this.level, this.worldPosition.relative(facing), facing.getOpposite());
        if (target == null) return false;
        try (Transaction transaction = Transaction.openOuter()) {
            for (Map.Entry<ItemVariant, Long> item : items.entrySet()) {
                if (target.insert(item.getKey(), item.getValue(), transaction) < item.getValue()) return false;
            }
            transaction.commit();
            return true;
        }
    }
}
