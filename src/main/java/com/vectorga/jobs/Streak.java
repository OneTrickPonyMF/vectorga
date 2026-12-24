package com.vectorga.jobs;

/** Racha de días seguidos con al menos un encargo cumplido. */
public final class Streak {
    private Streak() {
    }

    /** La racha al cumplir un encargo hoy. */
    public static int next(int streak, long lastDoneDay, long today) {
        if (lastDoneDay == today) {
            return Math.max(1, streak);
        }
        return lastDoneDay == today - 1 ? streak + 1 : 1;
    }

    /** Bonus de premio: +10 % por cada día seguido desde el segundo, hasta 50 %. */
    public static double bonus(int streak) {
        return Math.min(0.5, 0.1 * Math.max(0, streak - 1));
    }
}
