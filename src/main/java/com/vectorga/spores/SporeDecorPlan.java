package com.vectorga.spores;

import java.util.Random;

/** Cuánto se decora un chunk con esporas: hongos, musgo, sangre verde, cuerpo y colgado. */
public record SporeDecorPlan(int growths, int moss, int blood, boolean body, boolean hanging) {
    public static SporeDecorPlan roll(long seed) {
        Random r = new Random(seed ^ 0xDEC0AL);
        return new SporeDecorPlan(10 + r.nextInt(9), 8 + r.nextInt(9), 3 + r.nextInt(4), r.nextInt(3) == 0,
                r.nextInt(8) == 0);
    }
}
