package com.vectorga.spores;

/** Tramo vertical (inclusivo) de un chunk con esporas. */
public record SporeBox(int minY, int maxY) {
    /** Altura de un piso de Lost Cities. */
    public static final int FLOOR_HEIGHT = 6;
    /** Alto de la caja de un túnel de subte, desde el piso de las vías. */
    public static final int TUNNEL_HEIGHT = 8;

    public boolean contains(int y) {
        return y >= minY && y <= maxY;
    }

    /** Todos los niveles de sótano de un edificio; termina justo debajo de la planta baja. */
    public static SporeBox cellar(int groundY, int cellars) {
        return new SporeBox(groundY - FLOOR_HEIGHT * cellars, groundY - 1);
    }

    /** Túnel desde el piso de las vías, recortado para no llegar a la calle. */
    public static SporeBox tunnel(int railY, int streetY) {
        return new SporeBox(railY, Math.min(railY + TUNNEL_HEIGHT - 1, streetY - 1));
    }
}
