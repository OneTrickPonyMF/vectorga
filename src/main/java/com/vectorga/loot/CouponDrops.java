package com.vectorga.loot;

/** Cuántos cupones suelta un saqueador al morir (lógica pura). */
public final class CouponDrops {
    private CouponDrops() {}

    /** Entero uniforme entre min y max inclusive; si min > max se usa min. randomUnit en [0, 1). */
    public static int count(int min, int max, double randomUnit) {
        if (max <= min) {
            return min;
        }
        int n = min + (int) Math.floor(randomUnit * (max - min + 1));
        return Math.min(max, Math.max(min, n));
    }
}
