package com.vectorga.trade;

/** Reglas de una operación de comercio (un lote por vez). */
public final class TradeMath {
    public enum Result { OK, SIN_CUPONES, SIN_STOCK, SIN_OBJETOS, TOPE, CERRADO }

    private TradeMath() {
    }

    public static Result buy(int coupons, int price, int stockLeft) {
        if (stockLeft <= 0) {
            return Result.SIN_STOCK;
        }
        return coupons >= price ? Result.OK : Result.SIN_CUPONES;
    }

    public static Result sell(int itemsHeld, int perLot, int capLeft) {
        if (capLeft <= 0) {
            return Result.TOPE;
        }
        return itemsHeld >= perLot ? Result.OK : Result.SIN_OBJETOS;
    }
}
