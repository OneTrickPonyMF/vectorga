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

    @Test
    public void classifiesByTagOrItemWithoutResolvingTags() {
        assertEquals(ScrapMath.Metal.INGOT, ScrapMath.metalOf("forge:ingots/copper", true));
        assertEquals(ScrapMath.Metal.INGOT, ScrapMath.metalOf("minecraft:iron_ingot", false));
        assertEquals(ScrapMath.Metal.NUGGET, ScrapMath.metalOf("forge:nuggets/iron", true));
        assertEquals(ScrapMath.Metal.NUGGET, ScrapMath.metalOf("minecraft:gold_nugget", false));
        assertEquals(ScrapMath.Metal.BLOCK, ScrapMath.metalOf("forge:storage_blocks/iron", true));
        assertEquals(ScrapMath.Metal.BLOCK, ScrapMath.metalOf("minecraft:copper_block", false));
        org.junit.Assert.assertNull(ScrapMath.metalOf("forge:ingots/netherite", true));
        org.junit.Assert.assertNull(ScrapMath.metalOf("forge:storage_blocks/coal", true));
        org.junit.Assert.assertNull(ScrapMath.metalOf("forge:gunpowder", true));
        org.junit.Assert.assertTrue(ScrapMath.isRare("forge:gems/diamond", true));
        org.junit.Assert.assertTrue(ScrapMath.isRare("minecraft:emerald", false));
        org.junit.Assert.assertTrue(ScrapMath.isRare("forge:ingots/netherite", true));
        org.junit.Assert.assertFalse(ScrapMath.isRare("minecraft:redstone", false));
    }
}
