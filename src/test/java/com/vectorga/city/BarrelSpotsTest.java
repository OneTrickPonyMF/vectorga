package com.vectorga.city;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.vectorga.city.BarrelSpots.Cell;
import java.util.List;
import org.junit.Test;

public class BarrelSpotsTest {
    static Cell[][] fill(Cell c) {
        Cell[][] g = new Cell[16][16];
        for (Cell[] row : g) {
            java.util.Arrays.fill(row, c);
        }
        return g;
    }

    /** Habitación cerrada: borde de paredes, interior de 14x14 libre. */
    static Cell[][] room() {
        Cell[][] g = fill(Cell.FLOOR_AIR);
        for (int i = 0; i < 16; i++) {
            g[i][0] = g[i][15] = g[0][i] = g[15][i] = Cell.WALL;
        }
        return g;
    }

    static boolean touchesWall(Cell[][] g, int x, int z) {
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] o : d) {
            int nx = x + o[0], nz = z + o[1];
            if (nx >= 0 && nz >= 0 && nx < 16 && nz < 16 && g[nx][nz] == Cell.WALL) {
                return true;
            }
        }
        return false;
    }

    @Test
    public void cellWithoutFloorIsNeverChosen() {
        Cell[][] g = room();
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                g[x][z] = Cell.NO_FLOOR;
            }
        }
        assertTrue(BarrelSpots.pick(g, 2, 1.0, 1L).isEmpty());
    }

    @Test
    public void cellNextToPassageIsNeverChosen() {
        Cell[][] g = fill(Cell.WALL);
        g[5][5] = Cell.FLOOR_AIR;
        g[5][6] = Cell.PASSAGE;
        assertTrue(BarrelSpots.pick(g, 2, 1.0, 1L).isEmpty());
    }

    @Test
    public void picksOnlyAgainstWalls() {
        Cell[][] g = room();
        for (long seed = 1; seed <= 50; seed++) {
            List<int[]> spots = BarrelSpots.pick(g, 2, 1.0, seed);
            assertTrue(spots.size() >= 1 && spots.size() <= 2);
            for (int[] s : spots) {
                assertTrue(g[s[0]][s[1]] == Cell.FLOOR_AIR);
                assertTrue(touchesWall(g, s[0], s[1]));
            }
            if (spots.size() == 2) {
                int dx = Math.abs(spots.get(0)[0] - spots.get(1)[0]);
                int dz = Math.abs(spots.get(0)[1] - spots.get(1)[1]);
                assertFalse("barriles juntos", dx <= 1 && dz <= 1);
            }
        }
    }

    @Test
    public void chanceZeroPicksNothing() {
        assertTrue(BarrelSpots.pick(room(), 2, 0.0, 7L).isEmpty());
    }

    @Test
    public void maxZeroPicksNothing() {
        assertTrue(BarrelSpots.pick(room(), 0, 1.0, 7L).isEmpty());
    }
}
