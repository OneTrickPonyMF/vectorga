package com.vectorga.outpost;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SafeZoneTest {
    @Test
    public void insideIsAHorizontalCircle() {
        assertTrue(SafeZone.inside(0, 0, 24, 0, 24));
        assertFalse(SafeZone.inside(0, 0, 17, 17.1, 24));
    }

    @Test
    public void pushOutGoesAlongTheRadius() {
        assertArrayEquals(new double[]{28, 0}, SafeZone.pushOut(0, 0, 10, 0, 24, 4), 1e-9);
        assertArrayEquals(new double[]{0, -28}, SafeZone.pushOut(0, 0, 0, -3, 24, 4), 1e-9);
        assertArrayEquals(new double[]{28, 0}, SafeZone.pushOut(0, 0, 0, 0, 24, 4), 1e-9);
    }
}
