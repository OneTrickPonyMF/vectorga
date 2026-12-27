package com.vectorga.notes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Lee las notas de los JSON y elige cuál sale en un cofre (lógica pura). */
public final class NoteBook {
    public static final String ANYWHERE = "cualquiera";

    private NoteBook() {}

    /** Un archivo de historia: {@code {"historia": "...", "notas": [{id, titulo, texto, lugares, peso}]}}. */
    public static List<Note> parseStory(JsonObject json) {
        String story = str(json, "historia");
        List<JsonObject> valid = new ArrayList<>();
        JsonArray arr = json.has("notas") && json.get("notas").isJsonArray() ? json.getAsJsonArray("notas") : new JsonArray();
        for (JsonElement e : arr) {
            if (e.isJsonObject() && !str(e.getAsJsonObject(), "id").isEmpty() && !str(e.getAsJsonObject(), "texto").isEmpty()) {
                valid.add(e.getAsJsonObject());
            }
        }
        List<Note> out = new ArrayList<>();
        for (int i = 0; i < valid.size(); i++) {
            JsonObject o = valid.get(i);
            out.add(new Note(str(o, "id"), Note.Kind.NOTA, str(o, "titulo"), str(o, "texto"), story, i + 1, valid.size(),
                    places(o), weight(o)));
        }
        return out;
    }

    /** El archivo de frases: {@code {"frases": ["texto", {"texto": "...", "autor": "..."}]}}. */
    public static List<Note> parsePhrases(JsonObject json) {
        List<Note> out = new ArrayList<>();
        JsonArray arr = json.has("frases") && json.get("frases").isJsonArray() ? json.getAsJsonArray("frases") : new JsonArray();
        for (JsonElement e : arr) {
            String text = "";
            String author = "";
            if (e.isJsonPrimitive()) {
                text = e.getAsString().trim();
            } else if (e.isJsonObject()) {
                text = str(e.getAsJsonObject(), "texto");
                author = str(e.getAsJsonObject(), "autor");
            }
            if (!text.isEmpty()) {
                out.add(new Note("frase_" + (out.size() + 1), Note.Kind.PAPELITO, author, text, "", 0, 0,
                        List.of(ANYWHERE), 1));
            }
        }
        return out;
    }

    public static boolean fits(Note n, String place) {
        return n.places().contains(ANYWHERE) || n.places().contains(place);
    }

    public static List<Note> candidates(List<Note> all, String place, Note.Kind kind) {
        return all.stream().filter(n -> n.kind() == kind && fits(n, place)).toList();
    }

    /** Por peso entre las que el jugador no leyó; si ya leyó todas, entre todas. randomUnit en [0, 1). */
    public static Note pick(List<Note> candidates, Set<String> read, double randomUnit) {
        List<Note> unread = candidates.stream().filter(n -> !read.contains(n.id())).toList();
        List<Note> pool = unread.isEmpty() ? candidates : unread;
        int total = pool.stream().mapToInt(Note::weight).sum();
        if (total <= 0) {
            return null;
        }
        double at = randomUnit * total;
        for (Note n : pool) {
            at -= n.weight();
            if (at < 0) {
                return n;
            }
        }
        return pool.get(pool.size() - 1);
    }

    public static int countRead(List<Note> all, Set<String> read, Note.Kind kind) {
        return (int) all.stream().filter(n -> n.kind() == kind && read.contains(n.id())).count();
    }

    public static int total(List<Note> all, Note.Kind kind) {
        return (int) all.stream().filter(n -> n.kind() == kind).count();
    }

    private static List<String> places(JsonObject o) {
        List<String> out = new ArrayList<>();
        if (o.has("lugares") && o.get("lugares").isJsonArray()) {
            for (JsonElement e : o.getAsJsonArray("lugares")) {
                if (e.isJsonPrimitive()) {
                    out.add(e.getAsString());
                }
            }
        }
        return out.isEmpty() ? List.of(ANYWHERE) : List.copyOf(out);
    }

    private static int weight(JsonObject o) {
        return o.has("peso") && o.get("peso").isJsonPrimitive() ? Math.max(1, o.get("peso").getAsInt()) : 1;
    }

    static String str(JsonObject o, String key) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString().trim() : "";
    }
}
