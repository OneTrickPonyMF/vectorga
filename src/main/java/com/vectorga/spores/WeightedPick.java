package com.vectorga.spores;

import java.util.List;
import java.util.Random;

/** Elección al azar con pesos. */
public final class WeightedPick {
    public record Entry<T>(T value, int weight) {
    }

    private WeightedPick() {
    }

    /** Un valor según los pesos; null si no hay ninguno con peso positivo. */
    public static <T> T pick(List<Entry<T>> entries, Random r) {
        int total = 0;
        for (Entry<T> e : entries) {
            total += Math.max(0, e.weight());
        }
        if (total <= 0) {
            return null;
        }
        int n = r.nextInt(total);
        for (Entry<T> e : entries) {
            n -= Math.max(0, e.weight());
            if (n < 0) {
                return e.value();
            }
        }
        return null;
    }
}
