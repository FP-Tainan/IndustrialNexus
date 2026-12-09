package net.industrialnexus.machines.item;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;

/**
 * Lente laser ({@code LaserLensItem}): na base laser aumenta a chance dos minérios da cor dela (a invertida diminui);
 * no misturador de corantes escolhe a cor do corante artificial.
 */
public class LaserLensItem extends Item {
    private final DyeColor color;
    private final boolean inverted;

    public LaserLensItem(Properties properties, DyeColor color, boolean inverted) {
        super(properties);
        this.color = color;
        this.inverted = inverted;
    }

    public DyeColor color() {
        return this.color;
    }

    public boolean inverted() {
        return this.inverted;
    }
}
