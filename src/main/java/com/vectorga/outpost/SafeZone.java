package com.vectorga.outpost;

/** Geometría de la zona segura: un círculo horizontal (la altura no cuenta). */
public final class SafeZone {
    private SafeZone() {
    }

    public static boolean inside(double cx, double cz, double x, double z, double radius) {
        double dx = x - cx;
        double dz = z - cz;
        return dx * dx + dz * dz <= radius * radius;
    }

    /** Punto sobre el radio que pasa por (x, z), a {@code radius + margin} del centro; desde el centro, hacia +x. */
    public static double[] pushOut(double cx, double cz, double x, double z, double radius, double margin) {
        double dx = x - cx;
        double dz = z - cz;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-6) {
            dx = 1;
            dz = 0;
            len = 1;
        }
        double d = radius + margin;
        return new double[]{cx + dx / len * d, cz + dz / len * d};
    }
}
