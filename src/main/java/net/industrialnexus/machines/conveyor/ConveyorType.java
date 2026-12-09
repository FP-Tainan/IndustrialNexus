package net.industrialnexus.machines.conveyor;

import net.minecraft.util.StringRepresentable;

/** Esteira plana ou rampa ({@code EnumType}); a velocidade rápida é uma propriedade à parte. */
public enum ConveyorType implements StringRepresentable {
    FLAT, UP, DOWN;

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }

    public boolean isVertical() {
        return this != FLAT;
    }
}
