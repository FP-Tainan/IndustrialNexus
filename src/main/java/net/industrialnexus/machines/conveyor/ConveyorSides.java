package net.industrialnexus.machines.conveyor;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * Como esta esteira se encaixa com as vizinhas ({@code EnumSides}): o trilho do lado que despeja nela some e,
 * quando ela só recebe de um lado, a faixa vira uma curva igual à do trilho de carrinho.
 */
public enum ConveyorSides implements StringRepresentable {
    NONE, LEFT, RIGHT, BOTH, CURVE_LEFT, CURVE_RIGHT;

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }

    public boolean curve() {
        return this == CURVE_LEFT || this == CURVE_RIGHT;
    }

    /** Direção em que o item entra na curva: vindo da esquerda ele anda para a direita, e vice-versa. */
    public Direction inbound(Direction facing) {
        return this == CURVE_LEFT ? facing.getClockWise() : facing.getCounterClockWise();
    }
}
