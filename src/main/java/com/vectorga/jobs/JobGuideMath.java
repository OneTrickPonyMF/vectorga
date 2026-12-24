package com.vectorga.jobs;

/** Cuentas de la guía en pantalla (lógica pura). */
public final class JobGuideMath {
    private static final String[] DIRS = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};

    private JobGuideMath() {
    }

    /** Punto cardinal (8 direcciones, en castellano) hacia donde está el destino. En Minecraft, norte es -z. */
    public static String cardinal(double dx, double dz) {
        double deg = Math.toDegrees(Math.atan2(dx, -dz));
        int i = (int) Math.floorMod(Math.round(deg / 45.0), 8);
        return DIRS[i];
    }

    public static long meters(double dx, double dz) {
        return Math.round(Math.sqrt(dx * dx + dz * dz));
    }
}
