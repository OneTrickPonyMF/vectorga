package com.vectorga.outpost;

/** Horario de los puestos. En Minecraft el tick 0 del día son las 6:00 y cada hora son 1000 ticks. */
public final class OutpostSchedule {
    private OutpostSchedule() {
    }

    /** Hora del día (0 a 24) para un {@code dayTime} del mundo. */
    public static double hour(long dayTime) {
        return Math.floorMod(dayTime + 6000, 24000) / 1000.0;
    }

    public static long day(long dayTime) {
        return Math.floorDiv(dayTime, 24000);
    }

    public static boolean isOpen(long dayTime, int open, int close) {
        double h = hour(dayTime);
        return h >= open && h < close;
    }

    /** La última {@code warnHours} antes de cerrar. */
    public static boolean inWarning(long dayTime, int close, int warnHours) {
        double h = hour(dayTime);
        return h >= close - warnHours && h < close;
    }
}
