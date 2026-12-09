package net.industrialnexus.machines.machine.processing;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.industrialnexus.machines.machine.MachineBlockEntity;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Fabricante com fluidos ({@code FluidCrafterTile}): faz a receita montada na grade 3×3 a cada 2 segundos, mas cada
 * balde (ou outro recipiente cheio) da grade é pago com 1.000 CL do tanque, e o recipiente fica. Os outros itens são
 * gastos como numa bancada. Não usa energia.
 */
public class FluidCrafterBlockEntity extends MachineBlockEntity {
    public static final int INTERVAL = 40;

    private final MachineTank tank;
    private final MachineInventory grid;
    private final MachineInventory output;
    private int tick;

    public FluidCrafterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.FLUID_CRAFTER.get(), pos, state, 0);
        this.tank = addTank("tank", 8_000, DyeColor.BLUE, 18, 25, variant -> true, true, true);
        this.grid = addInventory("grid", 9, DyeColor.GREEN, 58, 25, 3, stack -> true, false).setLockable();
        this.output = addInventory("output", 1, DyeColor.ORANGE, 148, 43, 1, stack -> false, true);
    }

    @Override
    public void serverTick() {
        if (!(this.level instanceof ServerLevel serverLevel)) return;
        if (++this.tick < INTERVAL) return;
        this.tick = 0;
        craft(serverLevel);
    }

    /** Fluido de um recipiente cheio, ou null. */
    public static @Nullable FluidVariant containedFluid(ItemStack stack) {
        if (stack.isEmpty()) return null;
        Storage<FluidVariant> storage = FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack));
        if (storage == null) return null;
        FluidVariant fluid = StorageUtil.findStoredResource(storage);
        return fluid == null || fluid.isBlank() ? null : fluid;
    }

    private void craft(ServerLevel level) {
        FluidVariant fluid = null;
        int containers = 0;
        List<ItemStack> stacks = new ArrayList<>(9);
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = this.grid.getItem(slot);
            stacks.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
            FluidVariant content = containedFluid(stack);
            if (content == null) continue;
            // um fluido só por receita
            if (fluid != null && !fluid.equals(content)) return;
            fluid = content;
            containers++;
        }
        if (fluid == null) return;
        long needed = containers * FluidConstants.BUCKET;
        if (!this.tank.variant.equals(fluid) || this.tank.amount < needed) return;

        CraftingInput.Positioned positioned = CraftingInput.ofPositioned(3, 3, stacks);
        CraftingInput input = positioned.input();
        Optional<RecipeHolder<CraftingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipe.isEmpty()) return;
        ItemStack result = recipe.get().value().assemble(input);
        if (result.isEmpty() || !this.output.fits(result)) return;

        NonNullList<ItemStack> remaining = recipe.get().value().getRemainingItems(input);
        for (int row = 0; row < input.height(); row++) {
            for (int col = 0; col < input.width(); col++) {
                int slot = col + positioned.left() + (row + positioned.top()) * 3;
                ItemStack stack = this.grid.getItem(slot);
                if (stack.isEmpty() || containedFluid(stack) != null) continue;
                ItemStack rest = remaining.get(col + row * input.width());
                if (rest.isEmpty()) stack.shrink(1);
                else this.grid.container().setItem(slot, rest.copy());
            }
        }
        this.tank.drain(needed);
        this.output.insert(result.copy(), false);
        this.grid.container().setChanged();
    }

    public MachineTank tank() {
        return this.tank;
    }

    public MachineInventory grid() {
        return this.grid;
    }

    public MachineInventory output() {
        return this.output;
    }
}
