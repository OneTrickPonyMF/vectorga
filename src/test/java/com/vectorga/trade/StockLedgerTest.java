package com.vectorga.trade;

import static org.junit.Assert.assertEquals;

import java.util.Map;
import org.junit.Test;

public class StockLedgerTest {
    @Test
    public void stockRestocksEveryThreeDays() {
        StockLedger s = new StockLedger(3);
        assertEquals(16, s.left("general/vende/0", 16, 0));
        s.take("general/vende/0", 5, 0);
        assertEquals(11, s.left("general/vende/0", 16, 2));
        assertEquals(16, s.left("general/vende/0", 16, 3));
        s.take("general/vende/0", 16, 3);
        assertEquals(0, s.left("general/vende/0", 16, 4));
        s.restockNow(4);
        assertEquals(16, s.left("general/vende/0", 16, 4));
    }

    @Test
    public void restoreKeepsWhatWasUsed() {
        StockLedger r = StockLedger.restore(3, 1, Map.of("a", 4));
        assertEquals(6, r.left("a", 10, 5));
        assertEquals(10, r.left("a", 10, 6));
        assertEquals(2, StockLedger.restore(3, 1, Map.of("a", 4)).period() + 1);
    }

    @Test
    public void neverBelowZero() {
        StockLedger s = new StockLedger(3);
        s.take("x", 50, 0);
        assertEquals(0, s.left("x", 10, 0));
    }
}
