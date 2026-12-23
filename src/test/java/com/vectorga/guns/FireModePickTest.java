package com.vectorga.guns;

import static org.junit.Assert.assertEquals;

import java.util.List;
import org.junit.Test;

public class FireModePickTest {
    @Test
    public void firstKnownModeWins() {
        assertEquals("AUTO", FireModePick.pick(List.of("UNKNOWN", "AUTO", "SEMI")));
        assertEquals("BURST", FireModePick.pick(List.of("BURST", "SEMI")));
    }

    @Test
    public void noKnownModeFallsBackToSemi() {
        assertEquals("SEMI", FireModePick.pick(List.of("UNKNOWN")));
        assertEquals("SEMI", FireModePick.pick(List.of()));
        assertEquals("SEMI", FireModePick.pick(null));
    }

    @Test
    public void needsFixOnlyForGunsWithoutValidMode() {
        assertEquals(true, FireModePick.needsFix(true, null));
        assertEquals(true, FireModePick.needsFix(true, ""));
        assertEquals(true, FireModePick.needsFix(true, "UNKNOWN"));
        assertEquals(true, FireModePick.needsFix(true, "basura"));
        assertEquals(false, FireModePick.needsFix(true, "SEMI"));
        assertEquals(false, FireModePick.needsFix(false, null));
    }
}
