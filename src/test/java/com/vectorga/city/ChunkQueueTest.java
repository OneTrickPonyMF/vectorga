package com.vectorga.city;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class ChunkQueueTest {
    @Test
    public void sameChunkIsQueuedOnce() {
        ChunkQueue q = new ChunkQueue();
        q.add("minecraft:overworld", 3, -2);
        q.add("minecraft:overworld", 3, -2);
        q.add("minecraft:the_nether", 3, -2);
        assertEquals(2, q.size());
    }

    @Test
    public void pollRespectsBudgetAndOrder() {
        ChunkQueue q = new ChunkQueue();
        for (int i = 0; i < 10; i++) {
            q.add("minecraft:overworld", i, 0);
        }
        List<ChunkQueue.Entry> first = q.poll(4);
        assertEquals(4, first.size());
        assertEquals(0, first.get(0).x());
        assertEquals(3, first.get(3).x());
        assertEquals(6, q.size());
        assertTrue(q.poll(0).isEmpty());
    }

    @Test
    public void chunkCanBeQueuedAgainAfterPolling() {
        ChunkQueue q = new ChunkQueue();
        q.add("minecraft:overworld", 1, 1);
        q.poll(1);
        q.add("minecraft:overworld", 1, 1);
        assertEquals(1, q.size());
    }
}
