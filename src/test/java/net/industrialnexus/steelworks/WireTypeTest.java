package net.industrialnexus.steelworks;

import net.industrialnexus.steelworks.wire.Connection;
import net.industrialnexus.steelworks.wire.WireType;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Os números dos fios no Craft Energy batem com os do IE. */
class WireTypeTest {
    /** Com o conector cheio e o fio no comprimento máximo, a perda é o {@code lossRatio} do IE. */
    @Test
    void lossAtConnectorRateIsTheIeLossRatio() {
        double[] ratio = {0.0125, 0.003, 0.0008};
        WireType[] types = {WireType.COPPER, WireType.ELECTRUM, WireType.STEEL};
        for (int i = 0; i < types.length; i++) {
            WireType type = types[i];
            double current = type.connectorCurrent();
            double power = current * type.voltage();
            double loss = current * current * type.resistancePerBlock() * type.maxLength();
            assertEquals(ratio[i], loss / power, 1e-9, type.name());
        }
        assertEquals(WireType.COPPER.resistancePerBlock(), WireType.COPPER_INSULATED.resistancePerBlock(), 1e-12);
    }

    /** A taxa do IE em CW na tensão da categoria: 2.048 IF/t de cobre a 220 MV são 930,9 RA; o conector, um oitavo. */
    @Test
    void currentsComeFromTheIeRates() {
        assertEquals(2048 * 100.0 / 220, WireType.COPPER.wireCurrent(), 1e-9);
        assertEquals(256 * 100.0 / 220, WireType.COPPER.connectorCurrent(), 1e-9);
        assertEquals(32768 * 100.0 / 13_800, WireType.STEEL.wireCurrent(), 1e-9);
        assertEquals(0.0, WireType.ROPE.resistancePerBlock());
        assertTrue(!WireType.STRUCTURAL_STEEL.energy());
    }

    /** A curva passa pelas duas pontas e cai no meio, com o comprimento reto vezes a folga. */
    @Test
    void catenaryHangsBetweenTheEnds() {
        Vec3 a = new Vec3(0.5, 0.5, 0.5), b = new Vec3(8.5, 0.5, 0.5);
        Connection.CatenaryData curve = Connection.makeCatenary(a, b, WireType.SLACK);
        assertTrue(curve.point(0.0).distanceTo(a) < 1e-6, "começa na ponta A");
        assertTrue(curve.point(1.0).distanceTo(b) < 1e-6, "termina na ponta B");
        assertTrue(curve.point(0.5).y < 0.5, "cai no meio");
        double length = 0;
        for (int i = 0; i < 1000; i++) length += curve.point(i / 1000.0).distanceTo(curve.point((i + 1) / 1000.0));
        assertEquals(8.0 * WireType.SLACK, length, 1e-3);
    }
}
