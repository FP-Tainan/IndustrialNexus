package net.industrialnexus.storage.block;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.DyeColor;

import java.util.Locale;

/** A cor de um cabo de dados: sem cor, ou uma das dezesseis dos corantes. */
public enum CableColor implements StringRepresentable {
    NONE, WHITE, ORANGE, MAGENTA, LIGHT_BLUE, YELLOW, LIME, PINK, GRAY, LIGHT_GRAY, CYAN, PURPLE, BLUE, BROWN, GREEN, RED, BLACK;

    private final String name = name().toLowerCase(Locale.ROOT);

    public static CableColor of(DyeColor dye) {
        return valueOf(dye.getName().toUpperCase(Locale.ROOT));
    }

    /** Dois cabos se ligam se têm a mesma cor ou se um deles não tem cor. */
    public boolean joins(CableColor other) {
        return this == other || this == NONE || other == NONE;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
