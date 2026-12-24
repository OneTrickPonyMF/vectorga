package com.vectorga.spores;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.Test;

public class SporesLogicTest {
    @Test
    public void cellarBoxEndsBelowGround() {
        SporeBox b = SporeBox.cellar(70, 2);
        assertEquals(58, b.minY());
        assertEquals(69, b.maxY());
        assertTrue(b.contains(58));
        assertTrue(b.contains(69));
        assertFalse(b.contains(70));
        assertFalse(b.contains(57));
    }

    @Test
    public void tunnelBoxStopsUnderStreet() {
        assertEquals(55, SporeBox.tunnel(52, 56).maxY());
        assertEquals(59, SporeBox.tunnel(52, 80).maxY());
        assertEquals(52, SporeBox.tunnel(52, 80).minY());
    }

    @Test
    public void rollIsDeterministic() {
        for (int i = 0; i < 50; i++) {
            assertEquals(SporeRoll.cellar(42, i, -5, 0.25), SporeRoll.cellar(42, i, -5, 0.25));
            assertEquals(SporeRoll.station(42, i, -5, 0.4), SporeRoll.station(42, i, -5, 0.4));
        }
    }

    @Test
    public void tunnelSameRegionSameAnswer() {
        for (int seed = 0; seed < 20; seed++) {
            boolean a = SporeRoll.tunnel(seed, 16, 16, 0.3);
            for (int x = 16; x < 24; x++) {
                for (int z = 16; z < 24; z++) {
                    assertEquals(a, SporeRoll.tunnel(seed, x, z, 0.3));
                }
            }
        }
    }

    @Test
    public void tunnelNegativeChunksUseTheirRegion() {
        boolean a = SporeRoll.tunnel(3, -8, -8, 0.5);
        assertEquals(a, SporeRoll.tunnel(3, -1, -1, 0.5));
    }

    @Test
    public void rollRatesRoughlyMatch() {
        int cellars = 0;
        int stations = 0;
        int tunnels = 0;
        for (int i = 0; i < 10000; i++) {
            if (SporeRoll.cellar(1, i, i * 7, 0.25)) {
                cellars++;
            }
            if (SporeRoll.station(1, i, i * 7, 0.4)) {
                stations++;
            }
            if (SporeRoll.tunnel(1, i * 8, i * 56, 0.3)) {
                tunnels++;
            }
        }
        assertTrue("sótanos " + cellars, cellars > 2200 && cellars < 2800);
        assertTrue("estaciones " + stations, stations > 3600 && stations < 4400);
        assertTrue("túneles " + tunnels, tunnels > 2600 && tunnels < 3400);
    }

    @Test
    public void zeroAndOneChance() {
        assertFalse(SporeRoll.cellar(9, 1, 1, 0.0));
        assertTrue(SporeRoll.cellar(9, 1, 1, 1.0));
    }

    @Test
    public void exposureWarnsThenHurts() {
        Exposure e = new Exposure();
        for (int s = 1; s <= 5; s++) {
            assertEquals(0, e.step(true, false, 5, 2, 6), 0);
            assertTrue(e.warning());
        }
        assertEquals(2.0, e.step(true, false, 5, 2, 6), 0);
        assertEquals(0, e.step(true, false, 5, 2, 6), 0);
        assertEquals(2.0, e.step(true, false, 5, 2, 6), 0);
    }

    @Test
    public void exposureRampsAndCaps() {
        Exposure e = new Exposure();
        double last = 0;
        for (int s = 1; s <= 16; s++) {
            last = e.step(true, false, 5, 2, 6);
        }
        assertEquals(3.0, last, 0);
        Exposure f = new Exposure();
        f.secondsIn = 199;
        assertEquals(6.0, f.step(true, false, 5, 2, 6), 0);
    }

    @Test
    public void exposureKeepsBriefExit() {
        Exposure e = new Exposure();
        for (int s = 0; s < 4; s++) {
            e.step(true, false, 5, 2, 6);
        }
        e.step(false, false, 5, 2, 6);
        e.step(false, false, 5, 2, 6);
        assertEquals(4, e.secondsIn);
        e.step(true, false, 5, 2, 6);
        assertEquals(5, e.secondsIn);
    }

    @Test
    public void exposureResetsAfterThreeSecondsOut() {
        Exposure e = new Exposure();
        for (int s = 0; s < 4; s++) {
            e.step(true, false, 5, 2, 6);
        }
        for (int s = 0; s < 3; s++) {
            assertEquals(0, e.step(false, false, 5, 2, 6), 0);
        }
        assertEquals(0, e.secondsIn);
        assertFalse(e.warning());
    }

    @Test
    public void protectedResets() {
        Exposure e = new Exposure();
        e.step(true, false, 5, 2, 6);
        assertEquals(0, e.step(true, true, 5, 2, 6), 0);
        assertEquals(0, e.secondsIn);
    }

    @Test
    public void filterLoadsSpare() {
        FilterMath.Step s = FilterMath.step(0, 2, 300);
        assertTrue(s.loadedSpare());
        assertTrue(s.protectedNow());
        assertEquals(299, s.filterSeconds());
    }

    @Test
    public void filterEmptyNoSpareUnprotected() {
        FilterMath.Step s = FilterMath.step(0, 0, 300);
        assertFalse(s.loadedSpare());
        assertFalse(s.protectedNow());
        assertEquals(0, s.filterSeconds());
    }

    @Test
    public void filterCountsDown() {
        FilterMath.Step s = FilterMath.step(42, 0, 300);
        assertEquals(41, s.filterSeconds());
        assertTrue(s.protectedNow());
        assertFalse(s.loadedSpare());
    }

    @Test
    public void filterLastSecondStillProtects() {
        FilterMath.Step s = FilterMath.step(1, 0, 300);
        assertTrue(s.protectedNow());
        assertEquals(0, s.filterSeconds());
    }

    @Test
    public void weightedPickRespectsZero() {
        List<WeightedPick.Entry<String>> l = List.of(new WeightedPick.Entry<>("a", 0), new WeightedPick.Entry<>("b", 5));
        for (int i = 0; i < 50; i++) {
            assertEquals("b", WeightedPick.pick(l, new Random(i)));
        }
        assertNull(WeightedPick.pick(List.<WeightedPick.Entry<String>>of(), new Random()));
        assertNull(WeightedPick.pick(List.of(new WeightedPick.Entry<>("a", 0)), new Random()));
    }

    @Test
    public void weightedPickFollowsWeights() {
        List<WeightedPick.Entry<String>> l = List.of(new WeightedPick.Entry<>("a", 30), new WeightedPick.Entry<>("b", 10));
        Random r = new Random(5);
        int a = 0;
        for (int i = 0; i < 4000; i++) {
            if ("a".equals(WeightedPick.pick(l, r))) {
                a++;
            }
        }
        assertTrue("a " + a, a > 2800 && a < 3200);
    }

    @org.junit.Test
    public void unusedMaskComesWithAFullFilter() {
        org.junit.Assert.assertEquals(300, FilterMath.stored(false, 0, 300));
        org.junit.Assert.assertEquals(0, FilterMath.stored(true, 0, 300));
        org.junit.Assert.assertEquals(42, FilterMath.stored(true, 42, 300));
    }
}
