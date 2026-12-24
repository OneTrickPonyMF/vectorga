package com.vectorga.jobs;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class JobGuideMathTest {
    @Test
    public void cardinal() {
        assertEquals("N", JobGuideMath.cardinal(0, -1));
        assertEquals("SE", JobGuideMath.cardinal(1, 1));
        assertEquals("O", JobGuideMath.cardinal(-5, 0));
        assertEquals("NO", JobGuideMath.cardinal(-3, -3));
        assertEquals(340, JobGuideMath.meters(0, 340.4));
    }
}
