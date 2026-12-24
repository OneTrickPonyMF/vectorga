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

    private static final java.util.Set<String> METALS = java.util.Set.of("iron", "gold", "copper", "steel", "aluminum",
            "aluminium", "tin", "lead", "brass", "bronze", "zinc", "nickel", "silver");

    /**
     * Qué metal es una entrada de receta, por su etiqueta ({@code tag}) o su id, sin resolver etiquetas (al cargar las
     * recetas todavía no están). null si no es metal (la netherita cuenta como rara).
     */
    public static Metal metalOf(String key, boolean tag) {
        String path = key.substring(key.indexOf(':') + 1);
        if (tag) {
            String[] p = path.split("/");
            if (p.length == 2 && METALS.contains(p[1])) {
                return switch (p[0]) {
                    case "ingots" -> Metal.INGOT;
                    case "nuggets" -> Metal.NUGGET;
                    case "storage_blocks" -> Metal.BLOCK;
                    default -> null;
                };
            }
            if (path.equals("ingots") || path.equals("nuggets")) {
                return path.equals("ingots") ? Metal.INGOT : Metal.NUGGET;
            }
            return null;
        }
        for (String m : METALS) {
            if (path.equals(m + "_ingot")) {
                return Metal.INGOT;
            }
            if (path.equals(m + "_nugget")) {
                return Metal.NUGGET;
            }
            if (path.equals(m + "_block")) {
                return Metal.BLOCK;
            }
        }
        return null;
    }

    /** Diamante, esmeralda o netherita: se cambian por piezas de arma. */
    public static boolean isRare(String key, boolean tag) {
        String path = key.substring(key.indexOf(':') + 1);
        if (tag) {
            return path.equals("gems/diamond") || path.equals("gems/emerald") || path.equals("ingots/netherite");
        }
        return path.equals("diamond") || path.equals("emerald") || path.equals("netherite_ingot");
    }
}
