package net.industrialnexus.steelworks.wire;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Os conectores e relés do IE ({@code EnergyConnectorBlockEntity} e {@code ConnectorStructuralBlockEntity}): a
 * categoria de fio que aceitam, se são relé (vários fios, sem ligar o bloco de apoio) e o comprimento do corpo
 * ({@code LENGTH}), que dá a forma e o ponto onde o fio prende.
 */
public enum ConnectorKind {
    LV(WireType.Category.LV, false, 0.5F),
    LV_RELAY(WireType.Category.LV, true, 0.5F),
    MV(WireType.Category.MV, false, 0.5625F),
    // no IE o relé MT usa a malha do conector MT (0,5625) mas o comprimento padrão (0,5)
    MV_RELAY(WireType.Category.MV, true, 0.5F),
    HV(WireType.Category.HV, false, 0.75F),
    HV_RELAY(WireType.Category.HV, true, 0.875F),
    STRUCTURAL(WireType.Category.STRUCTURE, true, 0.5F);

    private final WireType.Category category;
    private final boolean relay;
    private final float length;
    private final VoxelShape[] shapes = new VoxelShape[6];

    ConnectorKind(WireType.Category category, boolean relay, float length) {
        this.category = category;
        this.relay = relay;
        this.length = length;
        for (Direction facing : Direction.values()) this.shapes[facing.ordinal()] = bounds(facing, length);
    }

    /** O id do bloco: {@code connector_lv}, {@code relay_lv}, ..., {@code connector_structural}. */
    public String id() {
        if (this == STRUCTURAL) return "connector_structural";
        String voltage = this.category.name().toLowerCase(java.util.Locale.ROOT);
        return (this.relay ? "relay_" : "connector_") + voltage;
    }

    public WireType.Category category() {
        return this.category;
    }

    /** Aceita vários fios; o conector de energia aceita um só. */
    public boolean relay() {
        return this.relay;
    }

    public boolean energy() {
        return this.category != WireType.Category.STRUCTURE;
    }

    public VoxelShape shape(Direction facing) {
        return this.shapes[facing.ordinal()];
    }

    /** {@code getConnectorBounds}: o corpo sai da face presa ({@code facing}) e vai até {@code length}. */
    private static VoxelShape bounds(Direction facing, float length) {
        return switch (facing.getOpposite()) {
            case UP -> Shapes.box(0.3125, 0.0, 0.3125, 0.6875, length, 0.6875);
            case DOWN -> Shapes.box(0.3125, 1.0F - length, 0.3125, 0.6875, 1.0, 0.6875);
            case SOUTH -> Shapes.box(0.3125, 0.3125, 0.0, 0.6875, 0.6875, length);
            case NORTH -> Shapes.box(0.3125, 0.3125, 1.0F - length, 0.6875, 0.6875, 1.0);
            case EAST -> Shapes.box(0.0, 0.3125, 0.3125, length, 0.6875, 0.6875);
            case WEST -> Shapes.box(1.0F - length, 0.3125, 0.3125, 1.0, 0.6875, 0.6875);
        };
    }

    /**
     * Onde o fio prende ({@code getConnectionOffset}): na ponta do corpo menos o raio do fio; no estrutural, num furo
     * um pouco abaixo do meio.
     */
    public Vec3 connectionOffset(Direction facing, WireType type) {
        Direction side = facing.getOpposite();
        double fromHalf = this == STRUCTURAL ? -0.125 - 0.03125 : this.length - type.renderDiameter() / 2.0 - 0.5;
        return new Vec3(0.5 + fromHalf * side.getStepX(), 0.5 + fromHalf * side.getStepY(), 0.5 + fromHalf * side.getStepZ());
    }
}
