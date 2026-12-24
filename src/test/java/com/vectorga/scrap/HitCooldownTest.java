package com.vectorga.scrap;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;
import org.junit.Test;

public class HitCooldownTest {
    @Test
    public void firstHitCountsThenWaitsHalfASecond() {
        HitCooldown c = new HitCooldown(10);
        UUID p = UUID.randomUUID();
        assertTrue(c.tryHit(p, 100));
        assertFalse(c.tryHit(p, 105));
        assertFalse(c.tryHit(p, 109));
        assertTrue(c.tryHit(p, 110));
    }

    @Test
    public void playersHaveTheirOwnCooldown() {
        HitCooldown c = new HitCooldown(10);
        assertTrue(c.tryHit(UUID.randomUUID(), 100));
        assertTrue(c.tryHit(UUID.randomUUID(), 101));
    }
}
