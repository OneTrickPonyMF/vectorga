package com.vectorga.spores;

/** Gasto del filtro de la máscara, un segundo por llamada. */
public final class FilterMath {
    public record Step(int filterSeconds, boolean loadedSpare, boolean protectedNow) {
    }

    private FilterMath() {
    }

    /** Segundos de filtro de una máscara: una que nunca se usó viene con un filtro lleno. */
    public static int stored(boolean hasKey, int value, int fullSeconds) {
        return hasKey ? Math.max(0, value) : fullSeconds;
    }

    /** Si el filtro está vacío y hay repuesto, carga uno lleno; protege mientras quede filtro y descuenta un segundo. */
    public static Step step(int filterSeconds, int spares, int fullSeconds) {
        boolean loaded = false;
        int left = Math.max(0, filterSeconds);
        if (left <= 0 && spares > 0) {
            left = fullSeconds;
            loaded = true;
        }
        if (left <= 0) {
            return new Step(0, false, false);
        }
        return new Step(left - 1, loaded, true);
    }
}
