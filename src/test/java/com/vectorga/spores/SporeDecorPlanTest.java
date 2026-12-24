package com.vectorga.spores;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SporeDecorPlanTest {
    @Test
    public void rangesHold() {
        for (long s = 0; s < 2000; s++) {
            SporeDecorPlan p = SporeDecorPlan.roll(s);
            assertTrue("hongos " + p.growths(), p.growths() >= 10 && p.growths() <= 18);
            assertTrue("musgo " + p.moss(), p.moss() >= 8 && p.moss() <= 16);
            assertTrue("sangre " + p.blood(), p.blood() >= 3 && p.blood() <= 6);
        }
    }

    @Test
    public void bodiesAndHangingRates() {
        int bodies = 0;
        int hanging = 0;
        for (long s = 0; s < 6000; s++) {
            SporeDecorPlan p = SporeDecorPlan.roll(s);
            bodies += p.body() ? 1 : 0;
            hanging += p.hanging() ? 1 : 0;
        }
        assertTrue("cuerpos " + bodies, bodies > 1800 && bodies < 2200);
        assertTrue("colgados " + hanging, hanging > 600 && hanging < 900);
    }

    @Test
    public void deterministic() {
        assertEquals(SporeDecorPlan.roll(99), SporeDecorPlan.roll(99));
    }
}
