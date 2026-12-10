package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Forno de pedra a combustível ({@code FurnaceHandler} do IE): o alto-forno bruto, o aprimorado e o forno de liga.
 * O fogo só pega quando há receita com lugar na saída; aceso, gasta um tanto por batida enquanto houver trabalho, e o
 * que sobra do último combustível continua queimando até a próxima receita.
 */
public abstract class StoneFurnaceBlockEntity<R extends SWRecipes.FurnaceRecipe> extends StoneMultiblockBlockEntity {
    public static final int DATA_LAST_BURN = 0;
    public static final int DATA_BURN = 1;
    public static final int DATA_PROCESS_MAX = 2;
    public static final int DATA_PROCESS = 3;
    public static final int DATA_COUNT = 4;

    private final int fuelSlot;
    private final int[] inputSlots;
    private final int[] outputSlots;
    private int process;
    private int processMax;
    private int burnTime;
    private int lastBurnTime;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_LAST_BURN -> lastBurnTime;
                case DATA_BURN -> burnTime;
                case DATA_PROCESS_MAX -> processMax;
                case DATA_PROCESS -> process;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_LAST_BURN -> lastBurnTime = value;
                case DATA_BURN -> burnTime = value;
                case DATA_PROCESS_MAX -> processMax = value;
                case DATA_PROCESS -> process = value;
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    protected StoneFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots,
                                      int fuelSlot, int[] inputSlots, int[] outputSlots) {
        super(type, pos, state, slots);
        this.fuelSlot = fuelSlot;
        this.inputSlots = inputSlots;
        this.outputSlots = outputSlots;
    }

    public ContainerData data() {
        return this.data;
    }

    /** A receita do que está nas entradas, sem olhar a saída. */
    protected abstract @Nullable R findRecipe();

    /** Ticks de fogo de um combustível; 0 se não servir. */
    protected abstract int burnTimeOf(ItemStack fuel);

    /** Quanto o trabalho anda por batida (os pré-aquecedores do aprimorado somam). */
    protected int processSpeed() {
        return 1;
    }

    /** O forno ficou parado nesta batida (os pré-aquecedores desligam). */
    protected void turnOff() {
    }

    @Override
    public void serverTick() {
        boolean wasActive = isActive();
        boolean active = false;
        if (this.burnTime > 0) {
            int speed = 1;
            if (this.process > 0) speed = processSpeed();
            this.burnTime -= speed;
            if (this.process > 0) {
                if (anyInputEmpty()) {
                    this.process = 0;
                    this.processMax = 0;
                } else {
                    R recipe = recipe();
                    if (recipe != null && recipe.time() != this.processMax) {
                        this.processMax = 0;
                        this.process = 0;
                    } else {
                        this.process -= speed;
                        speed = 0;
                        active = true;
                    }
                }
                setChanged();
            }
            if (this.process <= 0) {
                if (this.processMax > 0) {
                    doRecipeIO();
                    this.processMax = 0;
                    this.burnTime -= this.process;
                }
                R recipe = recipe();
                if (recipe != null) {
                    this.process = recipe.time() - speed;
                    this.processMax = recipe.time();
                    active = true;
                }
            }
        }

        if (this.burnTime <= 0 && recipe() != null) {
            ItemStack fuel = this.inventory.getItem(this.fuelSlot);
            int added = burnTimeOf(fuel);
            if (added > 0) {
                this.lastBurnTime = added;
                this.burnTime += added;
                ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
                if (remainder != null && fuel.getCount() == 1) {
                    this.inventory.setItem(this.fuelSlot, remainder.create());
                } else {
                    fuel.shrink(1);
                    this.inventory.setItem(this.fuelSlot, fuel);
                }
                setChanged();
            }
        }

        if (!active) turnOff();
        if (active != wasActive) setActive(active);
    }

    private boolean anyInputEmpty() {
        for (int slot : this.inputSlots) if (this.inventory.getItem(slot).isEmpty()) return true;
        return false;
    }

    /** A receita das entradas, se todas as saídas tiverem lugar. */
    private @Nullable R recipe() {
        R recipe = findRecipe();
        if (recipe == null) return null;
        List<ItemStack> outputs = recipe.outputs();
        for (int i = 0; i < this.outputSlots.length && i < outputs.size(); i++) {
            ItemStack current = this.inventory.getItem(this.outputSlots[i]);
            ItemStack result = outputs.get(i);
            if (current.isEmpty() || result.isEmpty()) continue;
            if (!ItemStack.isSameItem(current, result)) return null;
            if (current.getCount() + result.getCount() > this.inventory.getMaxStackSize(current)) return null;
        }
        return recipe;
    }

    /** Tira de cada entrada o tanto que a receita pede dela (as entradas podem estar em qualquer ordem) e põe as saídas. */
    private void doRecipeIO() {
        R recipe = recipe();
        if (recipe == null) return;
        for (int slot : this.inputSlots) {
            ItemStack stack = this.inventory.getItem(slot);
            int required = 0;
            for (SWRecipes.SizedInput input : recipe.inputs()) {
                if (input.matches(stack)) {
                    required = input.count();
                    break;
                }
            }
            stack.shrink(required);
            this.inventory.setItem(slot, stack);
        }
        List<ItemStack> outputs = recipe.outputs();
        for (int i = 0; i < this.outputSlots.length && i < outputs.size(); i++) {
            ItemStack result = outputs.get(i);
            if (result.isEmpty()) continue;
            ItemStack current = this.inventory.getItem(this.outputSlots[i]);
            if (current.isEmpty()) {
                this.inventory.setItem(this.outputSlots[i], result.copy());
            } else {
                current.grow(result.getCount());
                this.inventory.setItem(this.outputSlots[i], current);
            }
        }
    }

    @Override
    protected boolean canExtract(int slot) {
        for (int output : this.outputSlots) if (output == slot) return true;
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Process", this.process);
        output.putInt("ProcessMax", this.processMax);
        output.putInt("BurnTime", this.burnTime);
        output.putInt("LastBurnTime", this.lastBurnTime);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.process = input.getIntOr("Process", 0);
        this.processMax = input.getIntOr("ProcessMax", 0);
        this.burnTime = input.getIntOr("BurnTime", 0);
        this.lastBurnTime = input.getIntOr("LastBurnTime", 0);
    }
}
