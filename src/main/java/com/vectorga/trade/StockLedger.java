package com.vectorga.trade;

import java.util.HashMap;
import java.util.Map;

/**
 * Stock de un puesto, compartido por todos los jugadores. Guarda cuánto se usó de cada oferta en el período actual;
 * cada {@code restockDays} días de juego empieza un período nuevo y lo usado vuelve a cero.
 */
public final class StockLedger {
    private final int restockDays;
    private long period;
    private final Map<String, Integer> used = new HashMap<>();

    public StockLedger(int restockDays) {
        this.restockDays = Math.max(1, restockDays);
    }

    public static StockLedger restore(int restockDays, long period, Map<String, Integer> used) {
        StockLedger s = new StockLedger(restockDays);
        s.period = period;
        s.used.putAll(used);
        return s;
    }

    private void roll(long day) {
        long p = Math.floorDiv(day, restockDays);
        if (p != period) {
            period = p;
            used.clear();
        }
    }

    public int left(String key, int base, long day) {
        roll(day);
        return Math.max(0, base - used.getOrDefault(key, 0));
    }

    public void take(String key, int lots, long day) {
        roll(day);
        used.merge(key, lots, Integer::sum);
    }

    /** Repone ya (comando de administrador). */
    public void restockNow(long day) {
        roll(day);
        used.clear();
    }

    public Map<String, Integer> used() {
        return Map.copyOf(used);
    }

    public long period() {
        return period;
    }
}
