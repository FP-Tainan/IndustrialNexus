package net.industrialnexus.machines.machine.agriculture;

import net.industrialnexus.machines.IndustrialMachines;
import net.industrialnexus.machines.machine.MachineInventory;
import net.industrialnexus.machines.machine.WorkingAreaMachineBlockEntity;
import net.industrialnexus.machines.registry.IMBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Fertilizador ({@code CropEnrichMaterialInjectorTile}): anda pela área atrás da máquina aplicando farinha de osso ou
 * fertilizante; enquanto a planta aceita, fica no mesmo bloco. 400 FE por operação a 40 FE/t.
 */
public class CropEnrichMaterialInjectorBlockEntity extends WorkingAreaMachineBlockEntity {
    /** Farinha de osso, fertilizante do mod e o que datapacks acrescentarem. */
    public static final TagKey<Item> FERTILIZERS = TagKey.create(Registries.ITEM, IndustrialMachines.id("fertilizers"));

    private final MachineInventory fertilizer;

    public CropEnrichMaterialInjectorBlockEntity(BlockPos pos, BlockState state) {
        super(IMBlockEntities.CROP_ENRICH_MATERIAL_INJECTOR.get(), pos, state, 400, 40, RangeType.FRONT, 11, 0, true);
        this.fertilizer = addInventory("fertilizer", 12, DyeColor.GREEN, 93, 25, 4, stack -> stack.is(FERTILIZERS), false);
    }

    @Override
    protected float work() {
        if (this.level == null) return 0;
        List<BlockPos> positions = areaPositions();
        if (this.pointer >= positions.size()) this.pointer = 0;
        BlockPos pos = positions.get(this.pointer);
        ItemStack stack = firstFertilizer();
        if (!this.level.getBlockState(pos).isAir() && !stack.isEmpty() && BoneMealItem.growCrop(stack, this.level, pos)) {
            this.fertilizer.container().setChanged();
            this.level.levelEvent(1505, pos, 15);
        } else {
            this.pointer++;
        }
        return 1;
    }

    private ItemStack firstFertilizer() {
        for (int slot = 0; slot < this.fertilizer.size(); slot++) {
            ItemStack stack = this.fertilizer.getItem(slot);
            if (!stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    public MachineInventory fertilizer() {
        return this.fertilizer;
    }
}
