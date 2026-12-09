package net.industrialnexus.machines.machine.magic;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Fornalha de recursos ({@code ResourcefulFurnaceTile}): funde os 3 slots de uma vez (cada entrada tem a sua saída) e
 * guarda a experiência da fornalha como essência, 50 CL por ponto (minério de ferro cru dá 35 CL). 8.000 FE a 80 FE/t.
 */
public class ResourcefulFurnaceBlockEntity extends ElectricMachineBlockEntity {
    public static final int ESSENCE_PER_XP = 50;

    private final MachineInventory input;
    private final MachineInventory output;
    private final MachineTank essence;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;

    public ResourcefulFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.RESOURCEFUL_FURNACE.get(), pos, state, 8_000, 80);
        this.input = addInventory("input", 3, DyeColor.BLUE, 54, 25, 1, this::smeltable, false);
        this.output = addInventory("output", 3, DyeColor.ORANGE, 102, 25, 1, stack -> false, true);
        this.essence = addTank("essence", 8_000, DyeColor.LIME, 128, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.ESSENCE)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 150, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 150, 61, 1, stack -> false, true);
    }

    /** No cliente as receitas não estão à mão: aceita e o servidor decide. */
    private boolean smeltable(ItemStack stack) {
        return !(this.level instanceof ServerLevel serverLevel) || recipe(serverLevel, stack).isPresent();
    }

    private static Optional<RecipeHolder<SmeltingRecipe>> recipe(ServerLevel level, ItemStack stack) {
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), level);
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.essence);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        boolean worked = false;
        for (int slot = 0; slot < 3; slot++) {
            ItemStack stack = this.input.getItem(slot);
            if (stack.isEmpty()) continue;
            Optional<RecipeHolder<SmeltingRecipe>> recipe = recipe(serverLevel, stack);
            if (recipe.isEmpty()) continue;
            ItemStack result = recipe.get().value().assemble(new SingleRecipeInput(stack));
            ItemStack current = this.output.getItem(slot);
            if (current.isEmpty()) {
                this.output.container().setItem(slot, result.copy());
            } else if (ItemStack.isSameItemSameComponents(current, result) && current.getCount() + result.getCount() <= current.getMaxStackSize()) {
                current.grow(result.getCount());
            } else {
                continue;
            }
            stack.shrink(1);
            long essenceMb = (long) (recipe.get().value().experience() * ESSENCE_PER_XP);
            if (essenceMb > 0) this.essence.fill(IMFluids.fluid(IMFluids.Kind.ESSENCE), essenceMb * MachineTank.MB);
            worked = true;
        }
        if (worked) {
            this.input.container().setChanged();
            this.output.container().setChanged();
        }
        return worked ? 1 : 0;
    }

    public MachineInventory input() {
        return this.input;
    }

    public MachineInventory output() {
        return this.output;
    }

    public MachineTank essence() {
        return this.essence;
    }
}
