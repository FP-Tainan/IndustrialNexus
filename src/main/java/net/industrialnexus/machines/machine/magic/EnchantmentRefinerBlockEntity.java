package net.industrialnexus.machines.machine.magic;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Separador de encantados ({@code EnchantmentRefinerTile}): manda itens encantados (e livros encantados) para a
 * fileira de cima e o resto para a de baixo, uma pilha por operação. 400 FE a 10 FE/t.
 */
public class EnchantmentRefinerBlockEntity extends ElectricMachineBlockEntity {
    private final MachineInventory input;
    private final MachineInventory enchanted;
    private final MachineInventory plain;

    public EnchantmentRefinerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ENCHANTMENT_REFINER.get(), pos, state, 400, 10);
        this.input = addInventory("input", 3, DyeColor.GREEN, 54, 25, 1, stack -> true, false);
        this.enchanted = addInventory("enchanted", 4, DyeColor.PURPLE, 86, 25, 4, stack -> false, true);
        this.plain = addInventory("plain", 4, DyeColor.YELLOW, 86, 61, 4, stack -> false, true);
    }

    @Override
    protected float work() {
        for (int slot = 0; slot < this.input.size(); slot++) {
            ItemStack stack = this.input.getItem(slot);
            if (stack.isEmpty()) continue;
            MachineInventory target = stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK) ? this.enchanted : this.plain;
            if (!target.fits(stack)) return 0;
            target.insert(stack.copy(), false);
            stack.setCount(0);
            this.input.container().setChanged();
            return 1;
        }
        return 0;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory enchanted() {
        return this.enchanted;
    }

    public MachineInventory plain() {
        return this.plain;
    }
}
