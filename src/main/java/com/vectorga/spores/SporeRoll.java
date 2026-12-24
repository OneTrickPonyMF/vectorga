package com.vectorga.spores;

import java.util.SplittableRandom;

/** Sorteo determinístico de qué sótanos, túneles y estaciones tienen esporas. */
public final class SporeRoll {
    /** Lado de la región que comparte la tirada de túneles, en chunks. */
    public static final int REGION_SHIFT = 3;
    private static final long SALT_CELLAR = 0x5B0EC311A7L;
    private static final long SALT_TUNNEL = 0x7D11E1B2C3L;
    private static final long SALT_STATION = 0x57A71077EDL;

    private SporeRoll() {
    }

    /** Sótano de un edificio; {@code keyX/keyZ} es el chunk de origen del edificio. */
    public static boolean cellar(long seed, int keyX, int keyZ, double chance) {
        return roll(seed ^ SALT_CELLAR, keyX, keyZ) < chance;
    }

    /** Túnel: la tirada es por región de 8×8 chunks, así salen tramos seguidos. */
    public static boolean tunnel(long seed, int cx, int cz, double chance) {
        return roll(seed ^ SALT_TUNNEL, cx >> REGION_SHIFT, cz >> REGION_SHIFT) < chance;
    }

    /** Estación subterránea, cada chunk aparte. */
    public static boolean station(long seed, int cx, int cz, double chance) {
        return roll(seed ^ SALT_STATION, cx, cz) < chance;
    }

    private static double roll(long seed, int x, int z) {
        long h = seed;
        h = h * 31 + x * 341873128712L;
        h = h * 31 + z * 132897987541L;
        return new SplittableRandom(h).nextDouble();
    }
}
