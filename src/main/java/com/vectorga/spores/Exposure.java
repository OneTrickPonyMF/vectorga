package com.vectorga.spores;

/** Exposición de un jugador a las esporas, avanzada una vez por segundo. */
public final class Exposure {
    /** Segundos sin protección dentro de las esporas (los de aviso incluidos). */
    public int secondsIn;
    /** Segundos seguidos afuera. */
    public int secondsOut;

    /**
     * Avanza un segundo y devuelve el daño de ese segundo. Aviso durante {@code warn} segundos; después, daño cada
     * 2 segundos que arranca en {@code start} y sube 1 cada 10 segundos hasta {@code max}. Afuera, 3 segundos
     * seguidos vuelven la exposición a cero.
     */
    public double step(boolean inZone, boolean protectedNow, int warn, double start, double max) {
        if (!inZone) {
            secondsOut++;
            if (secondsOut >= 3) {
                secondsIn = 0;
            }
            return 0;
        }
        secondsOut = 0;
        if (protectedNow) {
            secondsIn = 0;
            return 0;
        }
        secondsIn++;
        int over = secondsIn - warn;
        if (over <= 0 || over % 2 != 1) {
            return 0;
        }
        return Math.min(max, start + Math.floor((over - 1) / 10.0));
    }

    public boolean warning() {
        return secondsIn > 0;
    }
}
