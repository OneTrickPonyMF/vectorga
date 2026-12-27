package com.vectorga.notes;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.Test;

/** Revisa el contenido que va en el jar: notas y casetes (se corre desde la raíz del repo). */
public class ShippedContentTest {
    static final Path RES = Path.of("src/main/resources");

    static JsonObject read(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    static List<Note> allNotes() throws IOException {
        List<Note> out = new ArrayList<>();
        try (Stream<Path> files = Files.list(RES.resolve("data/vectorga/notas"))) {
            for (Path p : files.sorted().toList()) {
                out.addAll(p.getFileName().toString().equals("frases.json")
                        ? NoteBook.parsePhrases(read(p)) : NoteBook.parseStory(read(p)));
            }
        }
        return out;
    }

    @Test
    public void notesHaveUniqueIdsAndRealPlaces() throws IOException {
        Set<String> tables = new HashSet<>();
        try (Stream<Path> files = Files.list(RES.resolve("data/vectorga/loot_tables/chests"))) {
            files.forEach(p -> tables.add(p.getFileName().toString().replace(".json", "")));
        }
        List<Note> notes = allNotes();
        assertTrue("pocas notas: " + notes.size(), NoteBook.total(notes, Note.Kind.NOTA) >= 25);
        Set<String> ids = new HashSet<>();
        for (Note n : notes) {
            assertTrue("id repetido " + n.id(), ids.add(n.id()));
            for (String place : n.places()) {
                assertTrue(n.id() + ": lugar desconocido " + place,
                        place.equals(NoteBook.ANYWHERE) || tables.contains(place));
            }
        }
    }

    @Test
    public void everyTableWithNotesIsReachable() throws IOException {
        List<Note> notes = allNotes();
        for (String place : List.of("cocina", "farmacia", "hospital", "comisaria", "oficina", "ciudad_comun")) {
            assertFalse("sin notas para " + place, NoteBook.candidates(notes, place, Note.Kind.NOTA).isEmpty());
        }
    }

    @Test
    public void tapesHaveTheirSoundAndAudio() throws IOException {
        List<Tape> tapes = TapeList.parse(read(RES.resolve("data/vectorga/casetes/casetes.json")));
        assertFalse(tapes.isEmpty());
        JsonObject sounds = read(RES.resolve("assets/vectorga/sounds.json"));
        for (Tape t : tapes) {
            String key = t.sound().substring(t.sound().indexOf(':') + 1);
            assertTrue(t.id() + ": falta " + key + " en sounds.json", sounds.has(key));
            String file = sounds.getAsJsonObject(key).getAsJsonArray("sounds").get(0).getAsJsonObject()
                    .get("name").getAsString().replace("vectorga:", "");
            assertTrue(t.id() + ": falta el audio " + file,
                    Files.exists(RES.resolve("assets/vectorga/sounds/" + file + ".ogg")));
            assertTrue(t.id() + ": duración " + t.seconds(), t.seconds() >= 1 && t.seconds() <= 60);
        }
    }
}
