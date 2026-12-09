package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.fluid.IMFluids;
import net.industrialnexus.machines.item.AddonItem;
import net.industrialnexus.machines.fluid.MachineFluids;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.MachineTank;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rancheiro ({@code AnimalResourceHarvesterTile}): tosquia ovelhas (e outros tosquiáveis), tira 1.000 CL de leite de
 * cada vaca adulta e, de vez em quando (1 em 16), uma bolsa de tinta das lulas. 400 FE a 20 FE/t.
 */
public class AnimalResourceHarvesterBlockEntity extends WorkingAreaMachineBlockEntity {
    public static final int MILK_PER_COW = 1_000;

    private final MachineTank milk;
    private final MachineInventory containerIn;
    private final MachineInventory containerOut;
    private final MachineInventory output;

    public AnimalResourceHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.ANIMAL_RESOURCE_HARVESTER.get(), pos, state, 400, 20, RangeType.FRONT, 5, 1, true);
        this.milk = addTank("milk", 8_000, DyeColor.WHITE, 50, 25, variant -> variant.isOf(IMFluids.fluid(IMFluids.Kind.MILK)), false, true);
        this.containerIn = addInventory("container_in", 1, DyeColor.WHITE, 72, 25, 1, stack -> true, false);
        this.containerOut = addInventory("container_out", 1, DyeColor.WHITE, 72, 61, 1, stack -> false, true);
        this.output = addInventory("output", 12, DyeColor.ORANGE, 93, 25, 4, stack -> false, true);
    }

    @Override
    public boolean acceptsAddon(AddonItem.Type type) {
        return type == AddonItem.Type.FORTUNE || super.acceptsAddon(type);
    }

    /** Tesoura com a pilhagem do addon de fortuna (tesoura comum sem ele). */
    private ItemStack shears(ServerLevel level) {
        ItemStack shears = new ItemStack(Items.SHEARS);
        int fortune = addonTier(AddonItem.Type.FORTUNE);
        if (fortune > 0) shears.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), fortune);
        return shears;
    }

    @Override
    protected void tickMachine() {
        MachineFluids.fillFromTank(this.containerIn.container(), this.containerOut.container(), this.milk);
    }

    @Override
    protected float work() {
        if (!(this.level instanceof ServerLevel serverLevel)) return 0;
        boolean worked = false;
        for (Animal animal : serverLevel.getEntitiesOfClass(Animal.class, workingArea())) {
            if (!isOutputFull() && animal instanceof Shearable shearable && shearable.readyForShearing()) {
                shearable.shear(serverLevel, SoundSource.BLOCKS, shears(serverLevel));
                for (ItemEntity drop : serverLevel.getEntitiesOfClass(ItemEntity.class, animal.getBoundingBox().inflate(2.0), e -> e.getAge() < 2)) {
                    this.output.insert(drop.getItem().copy(), false);
                    drop.discard();
                }
                worked = true;
            }
            if (animal instanceof AbstractCow && !animal.isBaby() && this.milk.amountMb() <= 8_000 - MILK_PER_COW) {
                this.milk.fill(IMFluids.fluid(IMFluids.Kind.MILK), MILK_PER_COW * MachineTank.MB);
                worked = true;
            }
        }
        for (Squid squid : serverLevel.getEntitiesOfClass(Squid.class, workingArea())) {
            if (!isOutputFull() && serverLevel.getRandom().nextInt(16) == 0) {
                this.output.insert(new ItemStack(Items.INK_SAC), false);
                worked = true;
            }
        }
        return worked ? 1 : 0;
    }

    private boolean isOutputFull() {
        for (int slot = 0; slot < this.output.size(); slot++) {
            if (this.output.getItem(slot).isEmpty()) return false;
        }
        return true;
    }

    public MachineTank milk() {
        return this.milk;
    }

    public MachineInventory output() {
        return this.output;
    }
}
