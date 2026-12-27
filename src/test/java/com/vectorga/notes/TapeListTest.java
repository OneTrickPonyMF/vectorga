package com.vectorga.notes;

import static org.junit.Assert.*;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class TapeListTest {
    @Test
    public void parsesTapesAndSkipsBrokenOnes() {
        List<Tape> t = TapeList.parse(JsonParser.parseString("{\"casetes\":["
                + "{\"id\":\"sektor1\",\"nombre\":\"Sektor #1\",\"sonido\":\"vectorga:casete.sektor1\",\"segundos\":20},"
                + "{\"id\":\"roto\",\"nombre\":\"sin sonido\",\"segundos\":5},"
                + "{\"id\":\"sektor2\",\"sonido\":\"vectorga:casete.sektor2\"}]}").getAsJsonObject());
        assertEquals(2, t.size());
        assertEquals("Sektor #1", t.get(0).name());
        assertEquals(20, t.get(0).seconds());
        assertEquals("sektor2", t.get(1).name());
        assertEquals(10, t.get(1).seconds());
    }

    @Test
    public void pickPrefersUnheardTapes() {
        List<Tape> t = List.of(new Tape("a", "A", "x:a", 5), new Tape("b", "B", "x:b", 5));
        for (double r = 0; r < 1; r += 0.1) {
            assertEquals("b", TapeList.pick(t, Set.of("a"), r).id());
        }
        assertEquals("a", TapeList.pick(t, Set.of("a", "b"), 0.2).id());
        assertEquals("b", TapeList.pick(t, Set.of("a", "b"), 0.7).id());
        assertNull(TapeList.pick(List.of(), Set.of(), 0.3));
    }

    @Test
    public void cooldownCoversTheWholeTape() {
        assertEquals(20 * 20 + 10, TapeList.cooldownTicks(20));
        assertEquals(20 + 10, TapeList.cooldownTicks(0));
    }
}
