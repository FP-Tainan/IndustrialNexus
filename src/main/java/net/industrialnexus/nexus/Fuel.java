package net.industrialnexus.nexus;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Combustível sólido na 26.4. O {@code level.fuelValues()} saiu: o tempo de queima virou o componente
 * {@link DataComponents#COOKING_FUEL} do item, que pode depender do bloco que queima (o carvão dura metade no
 * alto-forno). Aqui ele é resolvido como numa fornalha comum, com a máquina no papel do bloco.
 */
public final class Fuel {
    private Fuel() {}

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.COOKING_FUEL);
    }

    /** Ticks de queima de um item, como numa fornalha; 0 se não for combustível ou se rodar no cliente. */
    public static int burnTime(BlockEntity machine, ItemStack stack) {
        CookingFuel fuel = stack.isEmpty() ? null : stack.get(DataComponents.COOKING_FUEL);
        if (fuel == null || !(machine.getLevel() instanceof ServerLevel level)) return 0;
        LootContext context = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, machine.getBlockState())
                .withParameter(LootContextParams.BLOCK_ENTITY, machine)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(machine.getBlockPos()))
                .withParameter(LootContextParams.CONTAINER, machine instanceof Container container ? container : new SimpleContainer(0))
                .create(LootContextParamSets.CONTAINER_PROCESS))
                .create(Optional.empty());
        return fuel.burnTime().get(context, 0);
    }
}
