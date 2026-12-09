package net.industrialnexus.machines.machine.magic;

import net.industrialnexus.machines.machine.ElectricMachineBlockEntity;
import net.industrialnexus.machines.machine.MachineGui;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Preparador de poções ({@code PotionEnervatorTile}): enche 3 garrafas com água do tanque e depois põe os ingredientes
 * da fileira de cima, da esquerda para a direita (o primeiro é sempre verruga do Nether). Para no ingrediente que
 * falta ou não serve, e só recomeça quando as poções saem. 5.000 FE por etapa a 40 FE/t.
 */
public class PotionEnervatorBlockEntity extends ElectricMachineBlockEntity {
    public static final int WATER_PER_BATCH = 3_000;
    public static final int INGREDIENTS = 5;

    private final MachineTank water;
    private final MachineInventory bottles;
    private final MachineInventory ingredients;
    private final MachineInventory potions;
    /** 0 = encher garrafas; k = próxima etapa usa o ingrediente k-1. */
    private int action;

    public PotionEnervatorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.POTION_ENERVATOR.get(), pos, state, 5_000, 40);
        this.water = addTank("water", 8_000, DyeColor.BLUE, 44, 25, variant -> variant.isOf(Fluids.WATER), true, false);
        this.bottles = addInventory("bottles", 1, DyeColor.ORANGE, 82, 61, 1, stack -> stack.is(Items.GLASS_BOTTLE), false).setLockable();
        this.ingredients = addInventory("ingredients", INGREDIENTS, DyeColor.GREEN, 82, 25, INGREDIENTS,
                (slot, stack) -> slot == 0 ? stack.is(Items.NETHER_WART) : !stack.is(Items.NETHER_WART) && !stack.is(Items.GLASS_BOTTLE), false).setLockable();
        this.potions = addInventory("potions", 3, DyeColor.PURPLE, 118, 61, 3, stack -> false, true).setSlotLimit(1);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        if (this.action > INGREDIENTS) this.action = 0;
        // tiraram as poções no meio: recomeça
        if (this.action != 0 && this.potions.isEmpty()) {
            this.action = 0;
            setChanged();
            return 1;
        }
        if (this.action == 0) {
            ItemStack glass = this.bottles.getItem(0);
            if (glass.getCount() < 3 || !this.potions.isEmpty() || !this.water.has(Fluids.WATER, WATER_PER_BATCH * MachineTank.MB)) return 0;
            for (int slot = 0; slot < 3; slot++) {
                this.potions.container().setItem(slot, PotionContents.createItemStack(Items.POTION, Potions.WATER));
            }
            this.water.drain(WATER_PER_BATCH * MachineTank.MB);
            glass.shrink(3);
            this.bottles.container().setChanged();
            this.action = 1;
            setChanged();
            return 1;
        }
        ItemStack ingredient = this.ingredients.getItem(this.action - 1);
        PotionBrewing brewing = serverLevel.potionBrewing();
        if (ingredient.isEmpty() || !brewing.hasMix(this.potions.getItem(0), ingredient)) return 0;
        for (int slot = 0; slot < 3; slot++) {
            ItemStack potion = this.potions.getItem(slot);
            if (!potion.isEmpty() && brewing.hasMix(potion, ingredient)) this.potions.container().setItem(slot, brewing.mix(ingredient, potion));
        }
        ingredient.shrink(1);
        this.ingredients.container().setChanged();
        this.action++;
        if (this.action > INGREDIENTS) this.action = 0;
        setChanged();
        return 1;
    }

    @Override
    protected int extraData(int index) {
        return index == 0 ? this.action : 0;
    }

    @Override
    protected void buildGui(MachineGui gui) {
        gui.text(82, 48, menu -> menu.extra(0) == 0
                ? Component.translatable("gui.industrialnexus.potion.water")
                : Component.translatable("gui.industrialnexus.potion.ingredient", menu.extra(0)));
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        super.saveMachine(output);
        output.putInt("action", this.action);
    }

    @Override
    protected void loadMachine(ValueInput input) {
        super.loadMachine(input);
        this.action = input.getIntOr("action", 0);
    }

    public MachineTank water() {
        return this.water;
    }

    public MachineInventory bottles() {
        return this.bottles;
    }

    public MachineInventory ingredients() {
        return this.ingredients;
    }

    public MachineInventory potions() {
        return this.potions;
    }
}
