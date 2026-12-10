package net.industrialnexus.ic2.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;

import java.util.List;

/**
 * A caixa de sucata no dispensador: abre e cospe o que sorteou, como o IC2 fazia. Na 26.4 o comportamento do
 * dispensador é dado de jogo: o tipo é registrado aqui, a lista fica em
 * {@code data/industrialnexus/dispense_behavior/scrap_box.json} e o item aponta para ela com {@code .dispensed(ID)}.
 */
public final class ScrapBoxDispenseBehavior implements DispenseBehavior {
    public static final Identifier TYPE_ID = Identifier.fromNamespaceAndPath("industrialnexus", "scrap_box");
    public static final ResourceKey<List<DispenseBehavior>> ID = ResourceKey.create(Registries.DISPENSE_BEHAVIOR, TYPE_ID);
    public static final ScrapBoxDispenseBehavior INSTANCE = new ScrapBoxDispenseBehavior();
    public static final MapCodec<ScrapBoxDispenseBehavior> MAP_CODEC = MapCodec.unit(INSTANCE);

    private ScrapBoxDispenseBehavior() {}

    @Override
    public DispenseResult execute(BlockSource source, ItemStack dispensed) {
        Direction direction = source.state().getValue(DispenserBlock.FACING);
        DropItemDispenseBehavior.spawnItem(source.level(), ScrapBoxItem.roll(source.level().getRandom()), 6, direction,
                DispenserBlock.getDispensePosition(source));
        dispensed.shrink(1);
        return DispenseResult.success(dispensed);
    }

    @Override
    public MapCodec<ScrapBoxDispenseBehavior> codec() {
        return MAP_CODEC;
    }
}
