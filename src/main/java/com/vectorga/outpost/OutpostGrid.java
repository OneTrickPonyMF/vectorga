package com.vectorga.outpost;

import java.util.Random;

/**
 * Dónde van los puestos que aparecen con el mundo: el mundo se divide en celdas de {@code cellChunks} chunks y cada
 * celda tiene un chunk candidato, a 8 chunks o más de sus bordes (así dos puestos nunca quedan pegados).
 */
public final class OutpostGrid {
    static final int EDGE = 8;
    private final long seed;
    private final int cellChunks;

    public OutpostGrid(long seed, int cellChunks) {
        this.seed = seed;
        this.cellChunks = Math.max(cellChunks, EDGE * 2 + 1);
    }

    private Random random(int cellX, int cellZ) {
        return new Random(seed ^ (cellX * 341873128712L) ^ (cellZ * 132897987541L));
    }

    public int[] candidate(int cellX, int cellZ) {
        Random r = random(cellX, cellZ);
        int span = cellChunks - EDGE * 2;
        return new int[]{cellX * cellChunks + EDGE + r.nextInt(span), cellZ * cellChunks + EDGE + r.nextInt(span)};
    }

    public int[] cellOf(int chunkX, int chunkZ) {
        return new int[]{Math.floorDiv(chunkX, cellChunks), Math.floorDiv(chunkZ, cellChunks)};
    }

    public boolean isCandidate(int chunkX, int chunkZ) {
        int[] cell = cellOf(chunkX, chunkZ);
        int[] c = candidate(cell[0], cell[1]);
        return c[0] == chunkX && c[1] == chunkZ;
    }

    public Variant variant(int cellX, int cellZ) {
        Random r = random(cellX, cellZ);
        r.nextInt();
        r.nextInt();
        return r.nextBoolean() ? Variant.FEDRA : Variant.LUCIERNAGAS;
    }
}
