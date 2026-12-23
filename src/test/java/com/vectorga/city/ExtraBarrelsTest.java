package com.vectorga.city;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class ExtraBarrelsTest {
    @Test
    public void floorYsIncludeCellars() {
        assertEquals(List.of(64, 70, 76, 82), ExtraBarrels.floorYs(70, 3, 1));
    }

    @Test
    public void nonBuildingChunkHasNoFloors() {
        assertTrue(ExtraBarrels.floorYs(70, 0, 2).isEmpty());
    }

    @Test
    public void sameChunkSameSeedSameResult() {
        long a = ExtraBarrels.seed(12345L, 10, -4, 2);
        assertEquals(a, ExtraBarrels.seed(12345L, 10, -4, 2));
        assertNotEquals(a, ExtraBarrels.seed(12345L, 11, -4, 2));
        assertNotEquals(a, ExtraBarrels.seed(12345L, 10, -3, 2));
        assertNotEquals(a, ExtraBarrels.seed(12345L, 10, -4, 3));
        BarrelSpots.Cell[][] g = BarrelSpotsTest.room();
        List<int[]> first = BarrelSpots.pick(g, 2, 1.0, a);
        List<int[]> second = BarrelSpots.pick(g, 2, 1.0, a);
        assertEquals(first.size(), second.size());
        for (int i = 0; i < first.size(); i++) {
            assertTrue(java.util.Arrays.equals(first.get(i), second.get(i)));
        }
    }

    @Test
    public void rareOnHighFloorsAndCellars() {
        assertEquals("vectorga:chests/ciudad_raro", ExtraBarrels.tableFor(5));
        assertEquals("vectorga:chests/ciudad_raro", ExtraBarrels.tableFor(-1));
        assertEquals("vectorga:chests/ciudad_comun", ExtraBarrels.tableFor(4));
        assertEquals("vectorga:chests/ciudad_comun", ExtraBarrels.tableFor(1));
    }
}
