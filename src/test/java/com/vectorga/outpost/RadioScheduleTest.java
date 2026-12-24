package com.vectorga.outpost;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class RadioScheduleTest {
    @Test
    public void dueOnlyFromNextDay() {
        assertFalse(RadioSchedule.due(10, 10, false, -1));
        assertTrue(RadioSchedule.due(10, 11, false, -1));
        assertTrue(RadioSchedule.due(10, 15, false, -1));
    }

    @Test
    public void notAfterRevealed() {
        assertFalse(RadioSchedule.due(10, 12, true, -1));
    }

    @Test
    public void retryOncePerDay() {
        assertFalse(RadioSchedule.due(10, 11, false, 11));
        assertTrue(RadioSchedule.due(10, 12, false, 11));
    }

    @Test
    public void cellsStartWithOwn() {
        List<int[]> cells = RadioSchedule.cellsByDistance(3, -2);
        assertEquals(9, cells.size());
        assertArrayEquals(new int[]{3, -2}, cells.get(0));
        Set<String> seen = new HashSet<>();
        for (int[] c : cells) {
            assertTrue(Math.abs(c[0] - 3) <= 1 && Math.abs(c[1] + 2) <= 1);
            assertTrue(seen.add(c[0] + "," + c[1]));
        }
    }
}
