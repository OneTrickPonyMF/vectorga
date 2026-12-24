package com.vectorga.scrap;

import com.google.gson.JsonObject;
import java.util.Set;

/**
 * Entradas de la mesa de desguace (Item Scrapper) para las armas de TACZ: chatarra y piezas según el tamaño del
 * arma. Se usan tablas de botín porque la mesa no sabe leer las recetas de la mesa de armero que están cargadas.
 */
public final class ScrapperGuns {
    private static final Set<String> SMALL = Set.of("pistol");
    private static final Set<String> BIG = Set.of("rifle", "sniper", "mg", "rpg");
    private static final Set<String> OURS = Set.of(
            "vectorga:desarme/arma_chica", "vectorga:desarme/arma", "vectorga:desarme/arma_grande");

    private ScrapperGuns() {
    }

    public static String lootFor(String type) {
        if (type != null && SMALL.contains(type)) {
            return "vectorga:desarme/arma_chica";
        }
        if (type != null && BIG.contains(type)) {
            return "vectorga:desarme/arma_grande";
        }
        return "vectorga:desarme/arma";
    }

    public static boolean isOurs(String lootTable) {
        return lootTable != null && OURS.contains(lootTable);
    }

    public static JsonObject entry(String gunId, String type) {
        JsonObject e = new JsonObject();
        e.addProperty("requiredNbt", "{GunId:\"" + gunId + "\"}");
        e.addProperty("requiredHits", 3.0);
        e.addProperty("explosionChance", 0.0);
        e.addProperty("explosionPower", 0.0);
        e.addProperty("useDurabilityMultiplier", false);
        e.addProperty("roundingType", "STANDARD");
        JsonObject l = new JsonObject();
        l.addProperty("autoGenerateFromRecipe", false);
        l.addProperty("lootTable", lootFor(type));
        e.add("lootable", l);
        return e;
    }
}
