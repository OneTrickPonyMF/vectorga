package com.vectorga.outpost;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OutpostScheduleTest {
    @Test
    public void openFromSixToTwentyTwo() {
        assertTrue(OutpostSchedule.isOpen(0, 6, 22));
        assertTrue(OutpostSchedule.isOpen(15999, 6, 22));
        assertFalse(OutpostSchedule.isOpen(16000, 6, 22));
        assertFalse(OutpostSchedule.isOpen(23999, 6, 22));
        assertTrue(OutpostSchedule.isOpen(24000 * 5 + 100, 6, 22));
    }

    @Test
    public void warningIsTheLastHour() {
        assertTrue(OutpostSchedule.inWarning(15000, 22, 1));
        assertFalse(OutpostSchedule.inWarning(14999, 22, 1));
        assertFalse(OutpostSchedule.inWarning(16000, 22, 1));
    }

    @Test
    public void hourAndDay() {
        assertEquals(6.0, OutpostSchedule.hour(0), 1e-9);
        assertEquals(0.0, OutpostSchedule.hour(18000), 1e-9);
        assertEquals(2, OutpostSchedule.day(24000 * 2 + 5));
    }
}
