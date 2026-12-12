package net.industrialnexus.steelworks.wire;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.industrialnexus.steelworks.Steelworks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * Os fios do IE ({@code IEWireTypes} com os padrões do {@code IEServerConfig} e do {@code IEClientConfig}): cor,
 * grossura do desenho, comprimento máximo e, nos de energia, a taxa e a perda.
 *
 * <p>No Craft Energy cada categoria tem uma tensão (BT 220 MV, MT 2.400 MV, AT 13.800 MV, os degraus do Nexus) e a
 * taxa do IE vira potência: 1 IF/t = 100 CW. A corrente máxima do fio é a taxa dele nessa tensão; a do conector, um
 * oitavo (o {@code connectorRate} do IE). A resistência é a que dá a perda do IE ({@code lossRatio} no comprimento
 * máximo) com o conector cheio; com mais corrente, a perda cresce com o quadrado dela, como num fio de verdade.
 */
public enum WireType implements StringRepresentable {
    COPPER("copper", Category.LV, 0xB36C3F, 0.03125, 16, 2048, 0.0125, true),
    ELECTRUM("electrum", Category.MV, 0xEDA045, 0.03125, 16, 8192, 0.003, true),
    STEEL("steel", Category.HV, 0x6F6F6F, 0.0625, 32, 32768, 0.0008, true),
    ROPE("rope", Category.STRUCTURE, 0x967E6D, 0.0625, 32, 0, 0.0, false),
    STRUCTURAL_STEEL("structural_steel", Category.STRUCTURE, 0x6F6F6F, 0.0625, 32, 0, 0.0, false),
    COPPER_INSULATED("copper_insulated", Category.LV, 0xFAF1DE, 0.03125, 16, 2048, 0.0125, false),
    ELECTRUM_INSULATED("electrum_insulated", Category.MV, 0x9D857A, 0.03125, 16, 8192, 0.003, false),
    /** Leva os 16 canais de redstone entre os conectores de redstone, sem energia. */
    REDSTONE("redstone", Category.REDSTONE, 0xFF2F2F, 0.03125, 32, 0, 0.0, false);

    public static final Codec<WireType> CODEC = StringRepresentable.fromEnum(WireType::values);
    public static final StreamCodec<ByteBuf, WireType> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Enum::ordinal);
    /** A folga do IE: o fio tem o comprimento reto mais meio por cento. */
    public static final double SLACK = 1.005;

    private final String name;
    private final Category category;
    private final int color;
    private final double renderDiameter;
    private final int maxLength;
    private final int transferRate;
    private final double lossRatio;
    private final boolean shocking;

    WireType(String name, Category category, int color, double renderDiameter, int maxLength, int transferRate,
             double lossRatio, boolean shocking) {
        this.name = name;
        this.category = category;
        this.color = color;
        this.renderDiameter = renderDiameter;
        this.maxLength = maxLength;
        this.transferRate = transferRate;
        this.lossRatio = lossRatio;
        this.shocking = shocking;
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }

    public Category category() {
        return this.category;
    }

    public int color() {
        return this.color;
    }

    public double renderDiameter() {
        return this.renderDiameter;
    }

    public double slack() {
        return SLACK;
    }

    public int maxLength() {
        return this.maxLength;
    }

    /** Se leva energia (os estruturais não levam). */
    public boolean energy() {
        return this.transferRate > 0;
    }

    /** Fio desencapado com energia: dá choque em quem encosta ({@code ShockingWire}). */
    public boolean shocking() {
        return this.shocking;
    }

    /** Folga do choque em volta de quem encosta ({@code getDamageRadius}): 0,05 no cobre, 0,1 no eletro, 0,3 no aço. */
    public double damageRadius() {
        return switch (this) {
            case COPPER -> 0.05;
            case ELECTRUM -> 0.1;
            case STEEL -> 0.3;
            default -> 0.0;
        };
    }

    /**
     * Nível do choque para o traje de Faraday ({@code ShockingWire.eSource}): 0,5 no cobre, 1 no eletro, 1,5 no aço
     * — todos abaixo do que derrete o traje.
     */
    public float electricLevel() {
        return switch (this) {
            case COPPER, ELECTRUM, STEEL -> 0.5F * (1 + ordinal());
            default -> -1.0F;
        };
    }

    /** Dano com o fio levando tudo o que pode ({@code getDamageAmount}): 2 no cobre, 5 no eletro, 15 no aço. */
    public float damageFactor() {
        return switch (this) {
            case COPPER -> 2.0F;
            case ELECTRUM -> 5.0F;
            case STEEL -> 15.0F;
            default -> 0.0F;
        };
    }

    /** A taxa do IE, em IF/t. */
    public int transferRate() {
        return this.transferRate;
    }

    public int voltage() {
        return this.category.voltage;
    }

    /** Corrente máxima do fio, em RA: a taxa do IE em CW na tensão da categoria. */
    public double wireCurrent() {
        return this.transferRate * 100.0 / this.category.voltage;
    }

    /** Corrente máxima de um conector deste fio ({@code connectorRate} = taxa / 8). */
    public double connectorCurrent() {
        return this.transferRate / 8 * 100.0 / this.category.voltage;
    }

    /** Ω por bloco: a perda do IE no comprimento máximo, com a corrente do conector. */
    public double resistancePerBlock() {
        if (!energy()) return 0.0;
        return this.lossRatio * this.category.voltage / connectorCurrent() / this.maxLength;
    }

    /** O rolo deste fio ({@code wire_coil_<nome>}). */
    public Item coil() {
        return BuiltInRegistries.ITEM.getValue(Steelworks.id("wire_coil_" + this.name));
    }

    public enum Category {
        LV(220), MV(2_400), HV(13_800), STRUCTURE(0), REDSTONE(0);

        private final int voltage;

        Category(int voltage) {
            this.voltage = voltage;
        }

        public int voltage() {
            return this.voltage;
        }
    }
}
