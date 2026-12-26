package com.vectorga.siege;

/** Reglas del ataque a un puesto (sin Minecraft, para probarlas solas). */
public final class SiegeRules {
    public enum Outcome { ONGOING, WON, LOST }

    public static final int WAVES = 3;
    private static final double[] WAVE_FACTOR = {1.0, 1.3, 1.6};
    private static final int CAP = 30;
    /** Segundos que se espera a que caiga una ola antes de mandar la siguiente igual. */
    public static final int WAVE_WAIT = 60;

    private SiegeRules() {
    }

    /** Empieza en la hora indicada (durante esa hora), cada {@code everyDays} días, con suficientes jugadores. */
    public static boolean shouldStart(long day, long lastDay, int everyDays, double hour, int startHour, int players,
            int minPlayers) {
        boolean inHour = hour >= startHour && hour < startHour + 1;
        boolean gap = lastDay < 0 || day - lastDay >= everyDays;
        return inHour && gap && players >= minPlayers;
    }

    /** Cuántos infectados trae la ola {@code wave} (1 a 3). */
    public static int waveSize(int players, int wave) {
        double f = WAVE_FACTOR[Math.max(0, Math.min(WAVE_FACTOR.length - 1, wave - 1))];
        return (int) Math.min(CAP, Math.round((4 + 3 * players) * f));
    }

    public static boolean nextWave(int alive, int secondsSinceWave) {
        return alive == 0 || secondsSinceWave >= WAVE_WAIT;
    }

    public static Outcome outcome(int wavesSent, int totalWaves, int alive, int secondsLeft) {
        if (wavesSent >= totalWaves && alive == 0) {
            return Outcome.WON;
        }
        return secondsLeft <= 0 ? Outcome.LOST : Outcome.ONGOING;
    }

    /** Un puesto perdido queda cerrado el resto de ese día de juego. */
    public static boolean closedAfterLoss(long lostDay, long today) {
        return lostDay >= 0 && today == lostDay;
    }
}
