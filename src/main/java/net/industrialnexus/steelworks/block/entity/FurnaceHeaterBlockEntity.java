package net.industrialnexus.steelworks.block.entity;

import net.industrialnexus.energy.api.EnergyNode;
import net.industrialnexus.energy.api.EnergySink;
import net.industrialnexus.machines.energy.Voltages;
import net.industrialnexus.nexus.mixin.AbstractFurnaceBlockEntityAccessor;
import net.industrialnexus.steelworks.block.FurnaceHeaterBlock;
import net.industrialnexus.steelworks.registry.SWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Aquecedor de fornalha ({@code FurnaceHeaterBlockEntity} com o {@code VanillaFurnaceHeater}): com mais de 3.200 Flux
 * guardados, mantém acesa a fornalha encostada (8 Flux por tique de fogo, até 4 de uma vez) enquanto ela tiver o que
 * cozinhar, ou sempre que receber sinal de redstone; com o fogo cheio, adianta o cozimento um tique por 24 Flux. Os
 * números do IE passam ao Craft Energy pela conta do Nexus (1 Flux = 100 CW·tique).
 */
public class FurnaceHeaterBlockEntity extends BlockEntity {
    private static final long CAPACITY = Voltages.energy(32_000);
    /** {@code getEnergyIO}: max(256, consumo, adiantamento). */
    private static final long MAX_INPUT = Voltages.power(256);
    private static final long START_THRESHOLD = Voltages.energy(3_200);
    /** {@code heater_consumption} e {@code heater_speedupConsumption}. */
    private static final long HEAT_COST = Voltages.energy(8);
    private static final long SPEEDUP_COST = Voltages.energy(24);
    private static final int FULLY_HEATED_LIT_TIME = 200;

    /** Algo que o aquecedor esquenta ({@code IExternalHeatable}); devolve o que gastou, em CW·tique. */
    public interface Heatable {
        long doHeatTick(long energyAvailable, boolean redstone);
    }

    private final Input input = new Input();
    private final Map<Direction, Long> blockedUntil = new EnumMap<>(Direction.class);
    private long stored;

    public FurnaceHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(SWBlockEntities.FURNACE_HEATER.get(), pos, state);
    }

    public long storedEnergy() {
        return this.stored;
    }

    public void setStoredEnergy(long energy) {
        this.stored = Math.max(0, Math.min(CAPACITY, energy));
        setChanged();
    }

    public Direction facing() {
        return getBlockState().getValue(FurnaceHeaterBlock.FACING);
    }

    public boolean isActive() {
        return getBlockState().getValue(FurnaceHeaterBlock.ACTIVE);
    }

    public void serverTick() {
        boolean activeBefore = isActive();
        boolean redstone = this.level.hasNeighborSignal(this.worldPosition);
        boolean active = activeBefore && redstone;
        if (this.stored > START_THRESHOLD || activeBefore) {
            for (Direction side : Direction.values()) {
                long consumed = heat(side, redstone);
                if (consumed > 0) {
                    this.stored -= Math.min(consumed, this.stored);
                    active = true;
                    setChanged();
                }
            }
        }
        if (active != activeBefore) this.level.setBlock(this.worldPosition, getBlockState().setValue(FurnaceHeaterBlock.ACTIVE, active), Block.UPDATE_ALL);
    }

    private long heat(Direction side, boolean redstone) {
        BlockEntity neighbor = this.level.getBlockEntity(this.worldPosition.relative(side));
        if (neighbor instanceof Heatable heatable) return heatable.doHeatTick(this.stored, redstone);
        // só a fornalha comum, como no IE: o alto-forno e o defumador da Mojang são outras classes
        if (neighbor instanceof FurnaceBlockEntity furnace) return heatFurnace(side, furnace, redstone);
        return 0;
    }

    /** {@code VanillaFurnaceHeater.doHeatTick}. */
    private long heatFurnace(Direction side, FurnaceBlockEntity furnace, boolean redstone) {
        long now = this.level.getGameTime();
        if (now < this.blockedUntil.getOrDefault(side, 0L)) return 0;
        long consumed = 0;
        boolean canCook = canCook(furnace);
        if (!canCook && !redstone) return 0;
        ContainerData data = ((AbstractFurnaceBlockEntityAccessor) furnace).industrialnexus$dataAccess();
        int burnTime = data.get(0);
        if (burnTime < FULLY_HEATED_LIT_TIME) {
            if (burnTime == 0 && this.stored < HEAT_COST) {
                this.blockedUntil.put(side, now + 20L);
                return 0;
            }
            int heatAttempt = Math.min(4, FULLY_HEATED_LIT_TIME - burnTime);
            long energyToUse = Math.min(this.stored, heatAttempt * HEAT_COST);
            int heat = (int) (energyToUse / HEAT_COST);
            if (heat > 0) {
                data.set(0, burnTime + heat);
                consumed += heat * HEAT_COST;
                BlockState state = furnace.getBlockState();
                if (!state.getValue(AbstractFurnaceBlock.LIT)) this.level.setBlockAndUpdate(furnace.getBlockPos(), state.setValue(AbstractFurnaceBlock.LIT, true));
            }
        }
        if (canCook && data.get(0) >= FULLY_HEATED_LIT_TIME && data.get(2) < data.get(3) - 1 && this.stored - consumed > SPEEDUP_COST) {
            consumed += SPEEDUP_COST;
            data.set(2, data.get(2) + 1);
        }
        return consumed;
    }

    /** {@code canCook}: tem entrada com receita e a saída cabe o resultado. */
    private static boolean canCook(FurnaceBlockEntity furnace) {
        ItemStack input = furnace.getItem(0);
        if (input.isEmpty() || !(furnace.getLevel() instanceof ServerLevel server)) return false;
        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        Optional<? extends RecipeHolder<? extends AbstractCookingRecipe>> recipe =
                ((AbstractFurnaceBlockEntityAccessor) furnace).industrialnexus$quickCheck().getRecipeFor(recipeInput, server);
        if (recipe.isEmpty()) return false;
        ItemStack existing = furnace.getItem(2);
        if (existing.isEmpty()) return true;
        ItemStack result = recipe.get().value().assemble(recipeInput);
        if (!ItemStack.isSameItemSameComponents(existing, result)) return false;
        int size = existing.getCount() + result.getCount();
        return size <= furnace.getMaxStackSize() && size <= result.getMaxStackSize();
    }

    /** A energia entra só pela tomada, na frente. */
    public @Nullable EnergyNode node(@Nullable Direction side) {
        return side == null || side == facing() ? this.input : null;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.stored = input.getLongOr("Energy", 0L);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putLong("Energy", this.stored);
    }

    private final class Input implements EnergySink {
        @Override
        public int nominalVoltage() {
            return Voltages.LOW;
        }

        @Override
        public long powerDemand() {
            return Math.max(0, Math.min(MAX_INPUT, CAPACITY - stored));
        }

        @Override
        public void receivePower(long power, int voltage) {
            if (power > 0) setStoredEnergy(stored + power);
        }
    }
}
