package com.vectorga.city;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Elige dónde poner barriles en un piso de 16x16 (lógica pura). */
public final class BarrelSpots {
    /** Qué hay en cada celda a la altura de los pies. */
    public enum Cell {
        /** Aire con piso sólido abajo y aire arriba: se puede poner un barril. */
        FLOOR_AIR,
        /** Bloque sólido (pared, columna). */
        WALL,
        /** Puerta, escalera, escalera de mano, trampilla o vidrio de ventana: no se tapa. */
        PASSAGE,
        /** Aire sin piso, o cualquier otra cosa: no se usa. */
        NO_FLOOR
    }

    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private BarrelSpots() {}

    /**
     * Posiciones {x, z} para hasta {@code max} barriles: primero una tirada de {@code chance} para todo el piso;
     * después celdas libres contra una pared, lejos de pasos, nunca dos juntas. Reproducible con {@code seed}.
     */
    public static List<int[]> pick(Cell[][] grid, int max, double chance, long seed) {
        List<int[]> out = new ArrayList<>();
        Random rnd = new Random(seed);
        if (max <= 0 || rnd.nextDouble() >= chance) {
            return out;
        }
        List<int[]> candidates = new ArrayList<>();
        for (int x = 0; x < grid.length; x++) {
            for (int z = 0; z < grid[x].length; z++) {
                if (grid[x][z] == Cell.FLOOR_AIR && hasNeighbor(grid, x, z, Cell.WALL)
                        && !hasNeighbor(grid, x, z, Cell.PASSAGE)) {
                    candidates.add(new int[] {x, z});
                }
            }
        }
        Collections.shuffle(candidates, rnd);
        for (int[] c : candidates) {
            if (out.size() >= max) {
                break;
            }
            boolean nearOther = out.stream().anyMatch(o -> Math.abs(o[0] - c[0]) <= 1 && Math.abs(o[1] - c[1]) <= 1);
            if (!nearOther) {
                out.add(c);
            }
        }
        return out;
    }

    /** Dirección {dx, dz} de una pared vecina, o null si no hay. */
    public static int[] wallSide(Cell[][] grid, int x, int z) {
        for (int[] d : SIDES) {
            if (at(grid, x + d[0], z + d[1]) == Cell.WALL) {
                return d;
            }
        }
        return null;
    }

    private static boolean hasNeighbor(Cell[][] grid, int x, int z, Cell kind) {
        for (int[] d : SIDES) {
            if (at(grid, x + d[0], z + d[1]) == kind) {
                return true;
            }
        }
        return false;
    }

    private static Cell at(Cell[][] grid, int x, int z) {
        if (x < 0 || z < 0 || x >= grid.length || z >= grid[x].length) {
            return Cell.NO_FLOOR;
        }
        return grid[x][z];
    }
}
