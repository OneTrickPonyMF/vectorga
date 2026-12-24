package com.vectorga.scrap;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Entradas de la mesa de desguace (Item Scrapper) para las armas de TACZ que no traen una propia. */
public final class ScrapperGuns {
    public static final String GUN_LOOT = "vectorga:desarme/arma";

    private ScrapperGuns() {
    }

    /** La entrada para un arma: devuelve 25–35 % de su receta, o la tabla genérica si no tiene receta. */
    public static JsonObject entry(String gunId, String recipeId) {
        JsonObject e = new JsonObject();
        e.addProperty("requiredNbt", nbt(gunId));
        e.addProperty("requiredHits", 3.0);
        e.addProperty("explosionChance", 0.0);
        e.addProperty("explosionPower", 0.0);
        e.addProperty("useDurabilityMultiplier", true);
        e.addProperty("roundingType", "STANDARD");
        JsonObject l = new JsonObject();
        if (recipeId != null) {
            l.addProperty("autoGenerateFromRecipe", true);
            l.addProperty("recipeId", recipeId);
            l.addProperty("amountForMaxReturn", 1);
            JsonObject r = new JsonObject();
            r.addProperty("min", 25.0);
            r.addProperty("max", 35.0);
            l.add("returnAmount", r);
        } else {
            l.addProperty("autoGenerateFromRecipe", false);
            l.addProperty("lootTable", GUN_LOOT);
        }
        e.add("lootable", l);
        return e;
    }

    /** Las armas sin entrada, ordenadas; ninguna si ya hay una entrada que sirve para cualquier arma. */
    public static List<String> missing(Collection<String> gunIds, Collection<String> configuredNbts) {
        Set<String> have = new HashSet<>();
        for (String n : configuredNbts) {
            if (n == null || n.isBlank()) {
                return List.of();
            }
            have.add(n.replaceAll("\\s", ""));
        }
        List<String> out = new ArrayList<>();
        for (String g : gunIds) {
            if (!have.contains(nbt(g))) {
                out.add(g);
            }
        }
        out.sort(null);
        return out;
    }

    static String nbt(String gunId) {
        return "{GunId:\"" + gunId + "\"}";
    }
}
