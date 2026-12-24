package com.vectorga.jobs;

/** Cupones que se cobran por un encargo. */
public final class Rewards {
    private Rewards() {
    }

    public static int coupons(int base, int streak) {
        return (int) Math.ceil(base * (1 + Streak.bonus(streak)) - 1e-9);
    }
}
