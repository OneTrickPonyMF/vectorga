package com.vectorga.jobs;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Sorteo reproducible de los encargos del día y de las semillas de sus destinos. */
public final class JobRoll {
    private static final int[] WEIGHTS = {35, 35, 20, 10}; // Conseguir, Cazar, Recuperar, Limpiar
    private static final String[] BONUS = {"municion", "botiquin", "accesorio", "plano"};

    private JobRoll() {
    }

    /** Premio base (mínimo y máximo de cupones) de cada tipo. */
    public static int[] range(JobType t) {
        return switch (t) {
            case CONSEGUIR -> new int[]{4, 6};
            case CAZAR -> new int[]{5, 8};
            case RECUPERAR -> new int[]{8, 12};
            case LIMPIAR -> new int[]{12, 18};
        };
    }

    /** {@code requests}: cuántos pedidos de Conseguir hay en los datos. */
    public static List<Job> roll(long worldSeed, UUID player, long day, int count, int requests) {
        Random r = new Random(worldSeed ^ player.getMostSignificantBits() * 31 ^ player.getLeastSignificantBits()
                ^ (day * 0x9E3779B97F4A7C15L));
        List<Job> out = new ArrayList<>();
        boolean recuperar = false;
        boolean limpiar = false;
        for (int slot = 0; slot < count; slot++) {
            JobType type;
            do {
                type = pick(r);
            } while ((type == JobType.RECUPERAR && recuperar) || (type == JobType.LIMPIAR && limpiar)
                    || (type == JobType.CONSEGUIR && requests <= 0));
            recuperar |= type == JobType.RECUPERAR;
            limpiar |= type == JobType.LIMPIAR;
            int[] range = range(type);
            int reward = range[0] + r.nextInt(range[1] - range[0] + 1);
            String target = "";
            int amount = 1;
            switch (type) {
                case CONSEGUIR -> target = "pedido:" + r.nextInt(requests);
                case CAZAR -> {
                    boolean raiders = r.nextInt(3) == 0;
                    target = raiders ? "saqueadores" : "infectados";
                    amount = raiders ? 3 + r.nextInt(4) : 8 + r.nextInt(8);
                }
                default -> {
                }
            }
            String bonus = r.nextDouble() < 0.2 ? BONUS[r.nextInt(BONUS.length)] : null;
            out.add(new Job(slot, type, target, amount, reward, bonus, Job.State.OFRECIDO, 0));
        }
        return out;
    }

    private static JobType pick(Random r) {
        int n = r.nextInt(100);
        int acc = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            acc += WEIGHTS[i];
            if (n < acc) {
                return JobType.values()[i];
            }
        }
        return JobType.CAZAR;
    }

    /** Semilla del destino: la misma para el mismo equipo (o jugador), día y tipo. */
    public static long destinationSeed(long worldSeed, String teamOrPlayer, long day, JobType type) {
        return worldSeed ^ ((long) teamOrPlayer.hashCode() << 20) ^ (day * 1_000_003L) ^ type.ordinal() * 7919L;
    }

    /** Un Limpiar sin campamento posible pasa a ser Cazar 5 saqueadores. */
    public static Job withoutCamp(Job j) {
        int[] r = range(JobType.CAZAR);
        int reward = Math.max(r[0], Math.min(r[1], j.rewardBase() / 2));
        return new Job(j.slot(), JobType.CAZAR, "saqueadores", 5, reward, j.bonusItem(), j.state(), 0);
    }
}
