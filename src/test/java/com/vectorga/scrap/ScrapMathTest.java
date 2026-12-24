package com.vectorga.scrap;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ScrapMathTest {
    @Test
    public void ingotsBecomeHalfScrap() {
        assertEquals(5, ScrapMath.scrapFor(ScrapMath.Metal.INGOT, 10));
        assertEquals(3, ScrapMath.scrapFor(ScrapMath.Metal.INGOT, 5));
        assertEquals(1, ScrapMath.scrapFor(ScrapMath.Metal.INGOT, 1));
    }

    @Test
    public void blockCountsNine() {
        assertEquals(9, ScrapMath.scrapFor(ScrapMath.Metal.BLOCK, 2));
        assertEquals(5, ScrapMath.scrapFor(ScrapMath.Metal.BLOCK, 1));
    }

    @Test
    public void nuggetsAreSmall() {
        assertEquals(1, ScrapMath.scrapFor(ScrapMath.Metal.NUGGET, 3));
        assertEquals(1, ScrapMath.scrapFor(ScrapMath.Metal.NUGGET, 18));
        assertEquals(2, ScrapMath.scrapFor(ScrapMath.Metal.NUGGET, 19));
    }

    @Test
    public void gunsAlwaysNeedParts() {
        assertEquals(2, ScrapMath.partsForGun(3));
        assertEquals(2, ScrapMath.partsForGun(16));
        assertEquals(3, ScrapMath.partsForGun(24));
        assertEquals(6, ScrapMath.partsForGun(200));
    }
}
