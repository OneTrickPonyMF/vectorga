package com.vectorga.trade;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Ofertas de un rol de comerciante, leídas de {@code data/vectorga/comercio/<rol>.json}.
 * {@code vende}: lo que el jugador le compra (con {@code stock}); {@code compra}: lo que le vende (con {@code tope}).
 */
public record TradeData(List<Offer> sells, List<Offer> buys) {
    public static final TradeData EMPTY = new TradeData(List.of(), List.of());

    /**
     * {@code kind}: {@code item} (con {@code nbt} opcional), {@code municion_de} (munición del arma {@code id}) o
     * {@code arma}. {@code limit} es el stock (vende) o el tope (compra) por reposición.
     */
    public record Offer(String kind, String id, String nbt, int count, int price, int limit) {
    }

    public static TradeData parse(JsonObject json) {
        return new TradeData(offers(json, "vende", "stock"), offers(json, "compra", "tope"));
    }

    private static List<Offer> offers(JsonObject json, String list, String limitKey) {
        List<Offer> out = new ArrayList<>();
        if (!json.has(list) || !json.get(list).isJsonArray()) {
            return out;
        }
        JsonArray arr = json.getAsJsonArray(list);
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) {
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            String kind = o.has("arma") ? "arma" : o.has("municion_de") ? "municion_de" : o.has("item") ? "item" : null;
            if (kind == null) {
                continue;
            }
            int price = intOr(o, "precio", 0);
            int limit = intOr(o, limitKey, 0);
            if (price <= 0 || limit <= 0) {
                continue;
            }
            String nbt = o.has("nbt") ? o.get("nbt").getAsString() : null;
            out.add(new Offer(kind, o.get(kind).getAsString(), nbt, Math.max(1, intOr(o, "cantidad", 1)), price, limit));
        }
        return List.copyOf(out);
    }

    private static int intOr(JsonObject o, String key, int def) {
        return o.has(key) ? o.get(key).getAsInt() : def;
    }
}
