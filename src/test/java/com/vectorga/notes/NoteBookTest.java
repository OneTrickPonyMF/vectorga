package com.vectorga.notes;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class NoteBookTest {
    static JsonObject j(String s) {
        return JsonParser.parseString(s).getAsJsonObject();
    }

    static final String RIOS = "{\"historia\":\"Familia Ríos\",\"notas\":["
            + "{\"id\":\"rios_1\",\"titulo\":\"Lista\",\"texto\":\"pan\",\"lugares\":[\"cocina\"]},"
            + "{\"id\":\"rios_2\",\"titulo\":\"Heladera\",\"texto\":\"papá tose\",\"lugares\":[\"cocina\",\"ciudad_comun\"]},"
            + "{\"id\":\"rios_3\",\"titulo\":\"Final\",\"texto\":\"nos fuimos\",\"lugares\":[\"cualquiera\"],\"peso\":2}]}";

    @Test
    public void storyNotesKnowTheirPartAndTotal() {
        List<Note> n = NoteBook.parseStory(j(RIOS));
        assertEquals(3, n.size());
        assertEquals("rios_2", n.get(1).id());
        assertEquals(2, n.get(1).part());
        assertEquals(3, n.get(1).parts());
        assertEquals("Familia Ríos", n.get(1).story());
        assertEquals(Note.Kind.NOTA, n.get(1).kind());
        assertEquals(2, n.get(2).weight());
        assertEquals(1, n.get(0).weight());
    }

    @Test
    public void notesWithoutIdOrTextAreSkipped() {
        List<Note> n = NoteBook.parseStory(j("{\"notas\":[{\"titulo\":\"x\",\"texto\":\"y\"},{\"id\":\"a\",\"texto\":\"\"},"
                + "{\"id\":\"b\",\"texto\":\"ok\"}]}"));
        assertEquals(1, n.size());
        assertEquals("b", n.get(0).id());
        assertEquals("", n.get(0).story());
        assertEquals(List.of("cualquiera"), n.get(0).places());
    }

    @Test
    public void phrasesBecomePapelitosAnywhere() {
        List<Note> f = NoteBook.parsePhrases(j("{\"frases\":[{\"texto\":\"¡Arriba Vectorga!\",\"autor\":\"Sektor\"},"
                + "\"sin autor\",{\"autor\":\"nadie\"}]}"));
        assertEquals(2, f.size());
        assertEquals(Note.Kind.PAPELITO, f.get(0).kind());
        assertEquals("frase_1", f.get(0).id());
        assertEquals("¡Arriba Vectorga!", f.get(0).text());
        assertEquals("Sektor", f.get(0).title());
        assertEquals("frase_2", f.get(1).id());
        assertEquals("", f.get(1).title());
        assertTrue(NoteBook.fits(f.get(1), "armeria"));
    }

    @Test
    public void candidatesMatchThePlaceOrAnywhere() {
        List<Note> n = NoteBook.parseStory(j(RIOS));
        assertEquals(List.of("rios_1", "rios_2", "rios_3"), ids(NoteBook.candidates(n, "cocina", Note.Kind.NOTA)));
        assertEquals(List.of("rios_2", "rios_3"), ids(NoteBook.candidates(n, "ciudad_comun", Note.Kind.NOTA)));
        assertEquals(List.of("rios_3"), ids(NoteBook.candidates(n, "comisaria", Note.Kind.NOTA)));
        assertTrue(NoteBook.candidates(n, "cocina", Note.Kind.PAPELITO).isEmpty());
    }

    @Test
    public void pickPrefersWhatThePlayerHasNotRead() {
        List<Note> n = NoteBook.parseStory(j(RIOS));
        for (double r = 0; r < 1; r += 0.05) {
            assertEquals("rios_2", NoteBook.pick(n, Set.of("rios_1", "rios_3"), r).id());
        }
        // todo leído: vuelve a salir cualquiera, por peso (1, 1, 2 → la tercera ocupa la mitad)
        assertEquals("rios_1", NoteBook.pick(n, Set.of("rios_1", "rios_2", "rios_3"), 0.1).id());
        assertEquals("rios_3", NoteBook.pick(n, Set.of("rios_1", "rios_2", "rios_3"), 0.6).id());
        assertNull(NoteBook.pick(List.of(), Set.of(), 0.5));
    }

    @Test
    public void countsOnlyKnownNotesOfThatKind() {
        List<Note> n = NoteBook.parseStory(j(RIOS));
        assertEquals(2, NoteBook.countRead(n, Set.of("rios_1", "rios_3", "viejo_borrado"), Note.Kind.NOTA));
        assertEquals(3, NoteBook.total(n, Note.Kind.NOTA));
        assertEquals(0, NoteBook.total(n, Note.Kind.PAPELITO));
    }

    static List<String> ids(List<Note> n) {
        return n.stream().map(Note::id).toList();
    }
}
