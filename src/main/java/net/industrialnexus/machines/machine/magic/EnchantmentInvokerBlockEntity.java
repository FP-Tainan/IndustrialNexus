package net.industrialnexus.machines.machine.magic;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fábrica de encantamentos ({@code EnchantmentInvokerTile}): encanta como uma mesa de encantamento no nível 30
 * (inclusive encantamentos de tesouro), gastando 3.000 CL de essência por item. 4.000 FE a 80 FE/t.
 */
public class EnchantmentInvokerBlockEntity extends ElectricMachineBlockEntity {
    public static final int ESSENCE_PER_ENCHANT = 3_000;
    public static final int LEVEL = 30;

    private final MachineTank essence;
    private final MachineInventory input;
    private final MachineInventory output;

    public EnchantmentInvokerBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ENCHANTMENT_INVOKER.get(), pos, state, 4_000, 80);
        this.essence = addTank("essence", 32_000, DyeColor.LIME, 72, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), true, false);
        this.input = addInventory("input", 3, DyeColor.BLUE, 49, 25, 1, stack -> stack.is(Items.BOOK) || stack.isEnchantable(), false).setSlotLimit(1);
        this.output = addInventory("output", 9, DyeColor.ORANGE, 113, 25, 3, stack -> false, true);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        ItemStack stack = ItemStack.EMPTY;
        for (int slot = 0; slot < this.input.size() && stack.isEmpty(); slot++) stack = this.input.getItem(slot);
        if (stack.isEmpty() || !this.output.fits(stack)) return 0;
        if (!this.essence.has(IMFluids.fluid(IMFluids.Kind.ESSENCE), ESSENCE_PER_ENCHANT * MachineTank.MB)) return 0;
        ItemStack result = EnchantmentHelper.enchantItem(serverLevel.getRandom(), stack.copy(), LEVEL,
                serverLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().map(holder -> (Holder<Enchantment>) holder));
        this.essence.drain(ESSENCE_PER_ENCHANT * MachineTank.MB);
        this.output.insert(result, false);
        stack.setCount(0);
        this.input.container().setChanged();
        return 1;
    }

    public MachineTank essence() {
        return this.essence;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory output() {
        return this.output;
    }
}
