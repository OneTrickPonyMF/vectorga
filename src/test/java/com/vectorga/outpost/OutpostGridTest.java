package com.vectorga.outpost;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class OutpostGridTest {
    @Test
    public void candidateIsReproducible() {
        OutpostGrid g = new OutpostGrid(1234L, 62);
        int[] c = g.candidate(3, -2);
        assertArrayEquals(c, new OutpostGrid(1234L, 62).candidate(3, -2));
        assertTrue(g.isCandidate(c[0], c[1]));
        assertFalse(g.isCandidate(c[0] + 1, c[1]));
    }

    @Test
    public void candidatesStayAwayFromCellEdges() {
        OutpostGrid g = new OutpostGrid(99L, 62);
        for (int cx = -3; cx <= 3; cx++) {
            for (int cz = -3; cz <= 3; cz++) {
                int[] c = g.candidate(cx, cz);
                int lx = c[0] - cx * 62;
                int lz = c[1] - cz * 62;
                assertTrue("x " + lx, lx >= 8 && lx < 62 - 8);
                assertTrue("z " + lz, lz >= 8 && lz < 62 - 8);
                assertArrayEquals(new int[]{cx, cz}, g.cellOf(c[0], c[1]));
            }
        }
    }

    @Test
    public void variantsAreMixed() {
        OutpostGrid g = new OutpostGrid(5L, 62);
        int fedra = 0;
        for (int i = 0; i < 200; i++) {
            if (g.variant(i, -i) == Variant.FEDRA) {
                fedra++;
            }
        }
        assertTrue("fedra " + fedra, fedra > 70 && fedra < 130);
        assertEquals(Variant.LUCIERNAGAS, Variant.byId("luciernagas"));
        assertTrue(Variant.FEDRA.large());
        assertFalse(Variant.LUCIERNAGAS.large());
    }
}
