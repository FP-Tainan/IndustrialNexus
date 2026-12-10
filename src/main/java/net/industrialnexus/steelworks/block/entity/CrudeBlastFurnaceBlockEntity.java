package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.steelworks.menu.CrudeBlastFurnaceMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Alto-forno bruto ({@code BlastFurnaceLogic} + {@code FurnaceHandler}): queima coque ou carvão vegetal e faz aço com
 * escória. O fogo só pega quando há o que fundir; o que sobra dele continua gastando enquanto houver trabalho.
 */
public class CrudeBlastFurnaceBlockEntity extends StoneMultiblockBlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int FUEL_SLOT = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int SLAG_SLOT = 3;
    public static final int DATA_LAST_BURN = 0;
    public static final int DATA_BURN = 1;
    public static final int DATA_PROCESS_MAX = 2;
    public static final int DATA_PROCESS = 3;
    public static final int DATA_COUNT = 4;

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

    public CrudeBlastFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.CRUDE_BLAST_FURNACE.get(), pos, state, 4);
    }

    public ContainerData data() {
        return this.data;
    }

    @Override
    public void serverTick() {
        boolean wasActive = isActive();
        boolean active = false;
        if (this.burnTime > 0) {
            int speed = 1;
            this.burnTime -= speed;
            if (this.process > 0) {
                if (this.inventory.getItem(INPUT_SLOT).isEmpty()) {
                    this.process = 0;
                    this.processMax = 0;
                } else {
                    SWRecipes.BlastFurnace recipe = recipe();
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
                    finish();
                    this.processMax = 0;
                    this.burnTime -= this.process;
                }
                SWRecipes.BlastFurnace recipe = recipe();
                if (recipe != null) {
                    this.process = recipe.time() - speed;
                    this.processMax = recipe.time();
                    active = true;
                }
            }
        }

        if (this.burnTime <= 0 && recipe() != null) {
            ItemStack fuel = this.inventory.getItem(FUEL_SLOT);
            int added = SWRecipes.blastFuelTime(fuel);
            if (added > 0) {
                this.lastBurnTime = added;
                this.burnTime += added;
                ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
                if (remainder != null && fuel.getCount() == 1) {
                    this.inventory.setItem(FUEL_SLOT, remainder.create());
                } else {
                    fuel.shrink(1);
                    this.inventory.setItem(FUEL_SLOT, fuel);
                }
                setChanged();
            }
        }

        if (active != wasActive) setActive(active);
    }

    /** Tira a entrada e põe o aço e a escória. */
    private void finish() {
        SWRecipes.BlastFurnace recipe = recipe();
        if (recipe == null) return;
        ItemStack input = this.inventory.getItem(INPUT_SLOT);
        if (recipe.input().test(input)) {
            input.shrink(recipe.count());
            this.inventory.setItem(INPUT_SLOT, input);
        }
        put(OUTPUT_SLOT, recipe.output());
        put(SLAG_SLOT, recipe.slagOutput());
    }

    private void put(int slot, ItemStack result) {
        if (result.isEmpty()) return;
        ItemStack current = this.inventory.getItem(slot);
        if (current.isEmpty()) {
            this.inventory.setItem(slot, result.copy());
        } else {
            current.grow(result.getCount());
            this.inventory.setItem(slot, current);
        }
    }

    /** A receita da entrada, se as duas saídas tiverem lugar. */
    private SWRecipes.@Nullable BlastFurnace recipe() {
        SWRecipes.BlastFurnace recipe = SWRecipes.blastFurnace(this.inventory.getItem(INPUT_SLOT));
        if (recipe == null) return null;
        return fits(OUTPUT_SLOT, recipe.output()) && fits(SLAG_SLOT, recipe.slagOutput()) ? recipe : null;
    }

    private boolean fits(int slot, ItemStack result) {
        ItemStack current = this.inventory.getItem(slot);
        if (current.isEmpty() || result.isEmpty()) return true;
        return ItemStack.isSameItem(current, result) && current.getCount() + result.getCount() <= this.inventory.getMaxStackSize(current);
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> SWRecipes.blastFurnace(stack) != null;
            case FUEL_SLOT -> SWRecipes.blastFuelTime(stack) > 0;
            default -> false;
        };
    }

    @Override
    protected boolean canExtract(int slot) {
        return slot == OUTPUT_SLOT || slot == SLAG_SLOT;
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

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CrudeBlastFurnaceMenu(containerId, inventory, this);
    }
}
