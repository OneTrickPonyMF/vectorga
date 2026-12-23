package com.vectorga.trade;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TradeMathTest {
    @Test
    public void buyNeedsCouponsAndStock() {
        assertEquals(TradeMath.Result.OK, TradeMath.buy(10, 4, 1));
        assertEquals(TradeMath.Result.OK, TradeMath.buy(4, 4, 1));
        assertEquals(TradeMath.Result.SIN_CUPONES, TradeMath.buy(3, 4, 1));
        assertEquals(TradeMath.Result.SIN_STOCK, TradeMath.buy(10, 4, 0));
    }

    @Test
    public void sellNeedsItemsAndCap() {
        assertEquals(TradeMath.Result.OK, TradeMath.sell(8, 8, 2));
        assertEquals(TradeMath.Result.SIN_OBJETOS, TradeMath.sell(7, 8, 2));
        assertEquals(TradeMath.Result.TOPE, TradeMath.sell(16, 8, 0));
    }
}
