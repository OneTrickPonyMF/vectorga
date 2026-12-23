package com.vectorga.city;

import java.util.ArrayList;
import java.util.List;

/** Pisos, semillas y tablas para los barriles extra de los edificios de Lost Cities (lógica pura). */
public final class ExtraBarrels {
    /** Alto de un piso en Lost Cities. */
    public static final int FLOOR_HEIGHT = 6;
    public static final String COMMON = "vectorga:chests/ciudad_comun";
    public static final String RARE = "vectorga:chests/ciudad_raro";

    private ExtraBarrels() {}

    /** Altura del piso de cada nivel, de los sótanos hacia arriba; vacía si el chunk no tiene pisos. */
    public static List<Integer> floorYs(int groundY, int floors, int cellars) {
        List<Integer> out = new ArrayList<>();
        if (floors < 1) {
            return out;
        }
        for (int k = -Math.max(0, cellars); k < floors; k++) {
            out.add(groundY + FLOOR_HEIGHT * k);
        }
        return out;
    }

    /** Semilla propia por chunk y piso (la generación corre en otros hilos: no se usa el azar del mundo). */
    public static long seed(long worldSeed, int chunkX, int chunkZ, int floorIndex) {
        long h = worldSeed ^ (chunkX * 341873128712L) ^ (chunkZ * 132897987541L) ^ (floorIndex * 42317861L);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;
        return h;
    }

    /** Pisos altos (5 en adelante) y sótanos dan el loot raro, como en las reglas de cofres. */
    public static String tableFor(int floorIndex) {
        return floorIndex >= 5 || floorIndex < 0 ? RARE : COMMON;
    }
}
