package com.vectorga.outpost;

import java.util.ArrayList;
import java.util.List;

/** Cuándo la radio le revela un puesto a un jugador (sin Minecraft: se prueba en local). */
public final class RadioSchedule {
    private RadioSchedule() {
    }

    /** Desde el día siguiente a su primera conexión, una sola vez, y como mucho un intento por día. */
    public static boolean due(long firstDay, long today, boolean revealed, long lastTryDay) {
        return !revealed && today >= firstDay + 1 && today != lastTryDay;
    }

    /** La celda del jugador primero y después sus 8 vecinas (lados antes que esquinas). */
    public static List<int[]> cellsByDistance(int cellX, int cellZ) {
        List<int[]> out = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                out.add(new int[]{cellX + dx, cellZ + dz});
            }
        }
        out.sort((a, b) -> Integer.compare(Math.abs(a[0] - cellX) + Math.abs(a[1] - cellZ),
                Math.abs(b[0] - cellX) + Math.abs(b[1] - cellZ)));
        return out;
    }
}
