package com.vectorga.notes;

/** Un casete: audio del grupo. {@code sound} es el id del sonido en sounds.json (lógica pura). */
public record Tape(String id, String name, String sound, int seconds) {}
