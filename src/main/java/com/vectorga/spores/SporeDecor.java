package com.vectorga.spores;

import com.vectorga.registry.ModBlocks;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;

/** Hongos y crecimientos de esporas dentro de una caja. */
public final class SporeDecor {
    private static final int ATTEMPTS = 96;

    private SporeDecor() {
    }

    /** Pone de 6 a 12 crecimientos (piso o techo) dentro de la caja; devuelve cuántos puso. */
    public static int place(WorldGenLevel level, int cx, int cz, SporeBox box, long seed) {
        Random r = new Random(seed ^ 0x5B0E5L);
        int want = 6 + r.nextInt(7);
        int placed = 0;
        int height = box.maxY() - box.minY() + 1;
        for (int i = 0; i < ATTEMPTS && placed < want; i++) {
            BlockPos p = new BlockPos((cx << 4) + r.nextInt(16), box.minY() + r.nextInt(height), (cz << 4) + r.nextInt(16));
            if (!level.getBlockState(p).isAir()) {
                continue;
            }
            BlockPos below = p.below();
            BlockPos above = p.above();
            if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                level.setBlock(p, ModBlocks.ESPORAS_SUELO.get().defaultBlockState(), 2);
                placed++;
            } else if (above.getY() <= box.maxY() + 1
                    && level.getBlockState(above).isFaceSturdy(level, above, Direction.DOWN)) {
                level.setBlock(p, ModBlocks.ESPORAS_COLGANTES.get().defaultBlockState(), 2);
                placed++;
            }
        }
        return placed;
    }
}
