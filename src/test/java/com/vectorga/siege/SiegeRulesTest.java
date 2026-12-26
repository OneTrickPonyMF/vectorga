package com.vectorga.siege;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SiegeRulesTest {
    @Test
    public void startsOnlyAtTheHourWithEnoughPlayersAndAfterTheGap() {
        assertTrue(SiegeRules.shouldStart(10, 6, 4, 15.0, 15, 2, 2));
        assertFalse(SiegeRules.shouldStart(10, 6, 4, 14.9, 15, 2, 2));
        assertFalse(SiegeRules.shouldStart(10, 6, 4, 16.0, 15, 2, 2));
        assertFalse(SiegeRules.shouldStart(10, 7, 4, 15.2, 15, 2, 2));
        assertFalse(SiegeRules.shouldStart(10, 6, 4, 15.2, 15, 1, 2));
        assertTrue(SiegeRules.shouldStart(3, -1, 4, 15.5, 15, 3, 2));
    }

    @Test
    public void wavesGrowWithPlayersAndWaveNumberUpToTheCap() {
        assertEquals(10, SiegeRules.waveSize(2, 1));
        assertEquals(13, SiegeRules.waveSize(2, 2));
        assertEquals(16, SiegeRules.waveSize(2, 3));
        assertEquals(30, SiegeRules.waveSize(20, 3));
        assertEquals(7, SiegeRules.waveSize(1, 1));
    }

    @Test
    public void nextWaveWhenTheLastOneDiedOrAfterTheWait() {
        assertTrue(SiegeRules.nextWave(0, 5));
        assertFalse(SiegeRules.nextWave(3, 30));
        assertTrue(SiegeRules.nextWave(3, 60));
    }

    @Test
    public void outcome() {
        assertEquals(SiegeRules.Outcome.WON, SiegeRules.outcome(3, 3, 0, 100));
        assertEquals(SiegeRules.Outcome.ONGOING, SiegeRules.outcome(3, 3, 2, 100));
        assertEquals(SiegeRules.Outcome.ONGOING, SiegeRules.outcome(2, 3, 0, 100));
        assertEquals(SiegeRules.Outcome.LOST, SiegeRules.outcome(3, 3, 2, 0));
        assertEquals(SiegeRules.Outcome.LOST, SiegeRules.outcome(1, 3, 0, 0));
    }

    @Test
    public void closedUntilTheNextDay() {
        assertTrue(SiegeRules.closedAfterLoss(10, 10));
        assertFalse(SiegeRules.closedAfterLoss(10, 11));
        assertFalse(SiegeRules.closedAfterLoss(-1, 0));
    }
}
