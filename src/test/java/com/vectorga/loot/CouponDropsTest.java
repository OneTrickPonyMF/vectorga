package com.vectorga.loot;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CouponDropsTest {
    @Test
    public void countStaysInRange() {
        assertEquals(0, CouponDrops.count(0, 3, 0.0));
        int mid = CouponDrops.count(0, 3, 0.5);
        org.junit.Assert.assertTrue(mid == 1 || mid == 2);
        assertEquals(3, CouponDrops.count(0, 3, 0.999));
    }

    @Test
    public void minAboveMaxUsesMin() {
        assertEquals(5, CouponDrops.count(5, 2, 0.7));
    }
}
