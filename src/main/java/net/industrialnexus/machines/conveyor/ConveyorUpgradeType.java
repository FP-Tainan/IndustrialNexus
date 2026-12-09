package net.industrialnexus.machines.conveyor;

import net.industrialnexus.machines.registry.IMItems;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Tipos de upgrade de esteira ({@code ConveyorRegistry}): os de lado vão no lado para onde o jogador olha, os do meio
 * ficam no centro da esteira (lado {@code DOWN}).
 */
public enum ConveyorUpgradeType {
    EXTRACTION("extraction", false, 15, ConveyorUpgrades.Extraction::new),
    INSERTION("insertion", false, 15, ConveyorUpgrades.Insertion::new),
    DETECTION("detection", true, 15, ConveyorUpgrades.Detection::new),
    BOUNCING("bouncing", true, 9, ConveyorUpgrades.Bouncing::new),
    DROPPING("dropping", true, 15, ConveyorUpgrades.Dropping::new),
    BLINKING("blinking", true, 9, ConveyorUpgrades.Blinking::new),
    SPLITTING("splitting", false, 0, ConveyorUpgrades.Splitting::new);

    public interface Factory {
        ConveyorUpgrade create(ConveyorBlockEntity conveyor, Direction side);
    }

    public final String id;
    public final boolean center;
    public final int filterSize;
    public final Factory factory;

    ConveyorUpgradeType(String id, boolean center, int filterSize, Factory factory) {
        this.id = id;
        this.center = center;
        this.filterSize = filterSize;
        this.factory = factory;
    }

    public Item item() {
        return IMItems.CONVEYOR_UPGRADES.get(ordinal()).get();
    }

    public static @Nullable ConveyorUpgradeType byId(String id) {
        for (ConveyorUpgradeType type : values()) {
            if (type.id.equals(id)) return type;
        }
        return null;
    }
}
