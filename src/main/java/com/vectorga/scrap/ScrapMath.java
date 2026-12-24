package com.vectorga.scrap;

/** Cuánta chatarra y cuántas piezas pide una receta convertida (sin Minecraft: se prueba en local). */
public final class ScrapMath {
    public enum Metal { NUGGET, INGOT, BLOCK }

    private ScrapMath() {
    }

    /** Chatarra por metal: la mitad de los lingotes que representa (bloque = 9, pepita = 1/9), redondeado para arriba. */
    public static int scrapFor(Metal kind, int count) {
        double ingots = switch (kind) {
            case NUGGET -> count / 9.0;
            case INGOT -> count;
            case BLOCK -> count * 9.0;
        };
        return Math.max(1, (int) Math.ceil(ingots / 2.0));
    }

    /** Piezas de arma para fabricar un arma: el total de material original dividido 8, entre 2 y 6. */
    public static int partsForGun(int totalMaterials) {
        return Math.max(2, Math.min(6, Math.round(totalMaterials / 8f)));
    }
}
