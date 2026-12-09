package net.industrialnexus.machines.energy;

/**
 * Conversão dos números do Industrial Foregoing (Forge Energy) para o Craft Energy, igual ao BuildCraft
 * Reborn (1 MJ = 10 FE): 1 FE/t = 100 CW e 1 FE = 0,1 CWh = 100 CW·tick.
 */
public final class Voltages {
    public static final int LOW = 220;
    public static final int MEDIUM = 1_000;
    public static final int HIGH = 2_400;
    public static final int EXTRA_HIGH = 13_800;

    private Voltages() {}

    /** FE (energia) → CW·tick. */
    public static long energy(long fe) {
        return fe * 100;
    }

    /** FE/t (potência) → CW. */
    public static long power(long fePerTick) {
        return fePerTick * 100;
    }

    /** Tensão pela potência de trabalho: 4.400 CW a 220 MV, 20.000 a 1.000, 120.000 a 2.400, acima 13.800. */
    public static int forPower(long power) {
        if (power <= 4_400) return LOW;
        if (power <= 20_000) return MEDIUM;
        if (power <= 120_000) return HIGH;
        return EXTRA_HIGH;
    }
}
