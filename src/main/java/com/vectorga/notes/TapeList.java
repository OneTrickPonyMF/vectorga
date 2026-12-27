package com.vectorga.notes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Lee {@code casetes.json} y elige qué casete sale (lógica pura). */
public final class TapeList {
    private TapeList() {}

    public static List<Tape> parse(JsonObject json) {
        List<Tape> out = new ArrayList<>();
        if (!json.has("casetes") || !json.get("casetes").isJsonArray()) {
            return out;
        }
        for (JsonElement e : json.getAsJsonArray("casetes")) {
            if (!e.isJsonObject()) {
                continue;
            }
            JsonObject o = e.getAsJsonObject();
            String id = NoteBook.str(o, "id");
            String sound = NoteBook.str(o, "sonido");
            if (id.isEmpty() || sound.isEmpty()) {
                continue;
            }
            String name = NoteBook.str(o, "nombre");
            int seconds = o.has("segundos") && o.get("segundos").isJsonPrimitive() ? o.get("segundos").getAsInt() : 10;
            out.add(new Tape(id, name.isEmpty() ? id : name, sound, seconds));
        }
        return out;
    }

    /** Uniforme entre los que el jugador no escuchó; si escuchó todos, entre todos. */
    public static Tape pick(List<Tape> tapes, Set<String> heard, double randomUnit) {
        List<Tape> fresh = tapes.stream().filter(t -> !heard.contains(t.id())).toList();
        List<Tape> pool = fresh.isEmpty() ? tapes : fresh;
        if (pool.isEmpty()) {
            return null;
        }
        return pool.get(Math.min(pool.size() - 1, (int) (randomUnit * pool.size())));
    }

    /** Espera del ítem mientras suena: todo el audio y medio segundo más. */
    public static int cooldownTicks(int seconds) {
        return Math.max(1, seconds) * 20 + 10;
    }
}
