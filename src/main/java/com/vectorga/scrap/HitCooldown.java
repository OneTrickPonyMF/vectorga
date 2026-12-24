package com.vectorga.scrap;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Un golpe de martillo cuenta entero, pero como mucho uno cada {@code ticks} por jugador. */
public final class HitCooldown {
    private final int ticks;
    private final Map<UUID, Long> last = new HashMap<>();

    public HitCooldown(int ticks) {
        this.ticks = ticks;
    }

    public boolean tryHit(UUID player, long now) {
        Long prev = last.get(player);
        if (prev != null && now - prev < ticks) {
            return false;
        }
        last.put(player, now);
        return true;
    }
}
