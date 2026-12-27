package com.vectorga.notes;

import java.util.List;

/** Una nota o papelito: texto que se encuentra en los cofres de la ciudad (lógica pura). */
public record Note(String id, Kind kind, String title, String text, String story, int part, int parts,
                   List<String> places, int weight) {
    public enum Kind { NOTA, PAPELITO }
}
