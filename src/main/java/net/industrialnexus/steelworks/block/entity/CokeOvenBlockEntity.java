package net.industrialnexus.steelworks.block.entity;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.industrialnexus.ic2.fluid.IC2Fluids;
import net.industrialnexus.ic2.fluid.MachineFluids;
import net.industrialnexus.steelworks.menu.CokeOvenMenu;
import net.industrialnexus.steelworks.recipe.SWRecipes;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * Coqueria ({@code CokeOvenLogic}): assa em lotes, sem combustível. Cada item que sai deixa creosoto no tanque de
 * 12 000 mB, que enche baldes e células no slot da direita.
 */
public class CokeOvenBlockEntity extends StoneMultiblockBlockEntity {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int EMPTY_CONTAINER_SLOT = 2;
    public static final int FULL_CONTAINER_SLOT = 3;
    public static final int TANK_MB = 12_000;
    public static final int DATA_PROCESS_MAX = 0;
    public static final int DATA_PROCESS = 1;
    public static final int DATA_CREOSOTE = 2;
    public static final int DATA_COUNT = 3;
    private static final long MB = FluidConstants.BUCKET / 1000;

    private final SingleVariantStorage<FluidVariant> tank = new SingleVariantStorage<>() {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return TANK_MB * MB;
        }

        @Override
        protected boolean canInsert(FluidVariant variant) {
            return variant.isOf(IC2Fluids.CREOSOTE.fluid());
        }

        @Override
        protected void onFinalCommit() {
            setChanged();
        }
    };
    private final Storage<FluidVariant> exposedTank = FilteringStorage.extractOnlyOf(this.tank);
    private int process;
    private int processMax;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROCESS_MAX -> processMax;
                case DATA_PROCESS -> process;
                case DATA_CREOSOTE -> creosoteMb();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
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

    public CokeOvenBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.COKE_OVEN.get(), pos, state, 4);
    }

    public ContainerData data() {
        return this.data;
    }

    public Storage<FluidVariant> fluidStorage() {
        return this.exposedTank;
    }

    public int creosoteMb() {
        return (int) (this.tank.amount / MB);
    }

    @Override
    public void serverTick() {
        boolean activeBefore = isActive();
        boolean active = activeBefore;
        if (this.process > 0) {
            if (this.inventory.getItem(INPUT_SLOT).isEmpty()) {
                this.process = 0;
                this.processMax = 0;
            } else {
                SWRecipes.CokeOven recipe = recipe();
                if (recipe != null && recipe.time() == this.processMax) {
                    this.process--;
                } else {
                    this.process = 0;
                    this.processMax = 0;
                    active = false;
                }
            }
            setChanged();
        } else {
            if (activeBefore) {
                SWRecipes.CokeOven recipe = recipe();
                if (recipe != null) bake(recipe);
                this.processMax = 0;
                active = false;
            }
            SWRecipes.CokeOven recipe = recipe();
            if (recipe != null) {
                this.process = recipe.time();
                this.processMax = this.process;
                active = true;
            }
        }

        if (this.tank.amount > 0 && MachineFluids.fillFromTank(this.inventory, EMPTY_CONTAINER_SLOT, FULL_CONTAINER_SLOT, this.tank)) {
            setChanged();
        }

        if (active && this.level != null && this.level.getRandom().nextInt(24) == 0) {
            this.level.playSound(null, this.worldPosition, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                    0.5F + this.level.getRandom().nextFloat() * 0.5F, this.level.getRandom().nextFloat() * 0.7F + 0.3F);
        }
        if (activeBefore != active) setActive(active);
    }

    /**
     * Fim do lote: quantos itens cabem na saída e no tanque, até o tamanho do lote. (O IE conta o espaço da saída
     * pelo que já está nela, o que passa de 64; aqui é o que falta para encher a pilha.)
     */
    private void bake(SWRecipes.CokeOven recipe) {
        ItemStack result = recipe.output();
        ItemStack current = this.inventory.getItem(OUTPUT_SLOT);
        int itemSpace = current.isEmpty() ? result.getMaxStackSize() : current.getMaxStackSize() - current.getCount();
        int fluidSpace = TANK_MB - creosoteMb();
        int limit = itemSpace / result.getCount();
        if (recipe.creosote() > 0) limit = Math.min(limit, fluidSpace / recipe.creosote());
        ItemStack input = this.inventory.getItem(INPUT_SLOT);
        int count = Math.min(limit, Math.min(input.getCount(), recipe.batch()));
        if (count <= 0) return;
        input.shrink(count);
        this.inventory.setItem(INPUT_SLOT, input);
        if (current.isEmpty()) {
            this.inventory.setItem(OUTPUT_SLOT, result.copyWithCount(count * result.getCount()));
        } else {
            current.grow(count * result.getCount());
            this.inventory.setItem(OUTPUT_SLOT, current);
        }
        if (recipe.creosote() > 0) {
            this.tank.variant = FluidVariant.of(IC2Fluids.CREOSOTE.fluid());
            this.tank.amount += (long) recipe.creosote() * count * MB;
        }
        setChanged();
    }

    /** A receita da entrada, se houver lugar para pelo menos um item dela na saída e no tanque. */
    private SWRecipes.@Nullable CokeOven recipe() {
        SWRecipes.CokeOven recipe = SWRecipes.cokeOven(this.inventory.getItem(INPUT_SLOT));
        if (recipe == null) return null;
        ItemStack current = this.inventory.getItem(OUTPUT_SLOT);
        ItemStack result = recipe.output();
        boolean fits = current.isEmpty()
                || ItemStack.isSameItemSameComponents(current, result) && current.getCount() + result.getCount() <= current.getMaxStackSize();
        return fits && creosoteMb() + recipe.creosote() <= TANK_MB ? recipe : null;
    }

    @Override
    public boolean canInsert(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> SWRecipes.cokeOven(stack) != null;
            case EMPTY_CONTAINER_SLOT -> FluidStorage.ITEM.find(stack, ContainerItemContext.withConstant(stack)) != null;
            default -> false;
        };
    }

    @Override
    protected boolean canExtract(int slot) {
        return slot == OUTPUT_SLOT || slot == FULL_CONTAINER_SLOT;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Process", this.process);
        output.putInt("ProcessMax", this.processMax);
        output.putLong("Creosote", this.tank.amount);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.process = input.getIntOr("Process", 0);
        this.processMax = input.getIntOr("ProcessMax", 0);
        this.tank.amount = input.getLongOr("Creosote", 0L);
        this.tank.variant = this.tank.amount > 0 ? FluidVariant.of(IC2Fluids.CREOSOTE.fluid()) : FluidVariant.blank();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new CokeOvenMenu(containerId, inventory, this);
    }
}
