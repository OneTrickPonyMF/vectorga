package com.vectorga.city;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Iterator;
import java.util.List;

/**
 * Chunks recién generados que esperan sus barriles extra (lógica pura).
 * Lost Cities termina de escribir un chunk (ruinas, escombros) después de su evento de generación, así que los
 * barriles se ponen recién cuando el chunk ya está cargado, unos pocos por tick.
 */
public final class ChunkQueue {
    public record Entry(String dimension, int x, int z) {}

    private final LinkedHashSet<Entry> pending = new LinkedHashSet<>();

    public synchronized void add(String dimension, int x, int z) {
        pending.add(new Entry(dimension, x, z));
    }

    /** Saca hasta {@code max} chunks, en el orden en que llegaron. */
    public synchronized List<Entry> poll(int max) {
        List<Entry> out = new ArrayList<>();
        Iterator<Entry> it = pending.iterator();
        while (it.hasNext() && out.size() < max) {
            out.add(it.next());
            it.remove();
        }
        return out;
    }

    public synchronized int size() {
        return pending.size();
    }
}
