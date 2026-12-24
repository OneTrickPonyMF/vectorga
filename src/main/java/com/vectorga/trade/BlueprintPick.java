package com.vectorga.trade;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Qué planos de armas ofrece el armero en un período (sin Minecraft: se prueba en local). */
public final class BlueprintPick {
    /** Un arma de TACZ: id de plano ("ns:gun/arma") y tipo ("pistol", "rifle"...). */
    public record Candidate(String gunId, String type) {
    }

    /** Precio en cupones y peso para salir sorteado. */
    public record Rule(int price, int weight) {
    }

    private static final Set<String> TYPES = Set.of("pistol", "smg", "rifle", "shotgun", "sniper", "mg", "rpg");

    private BlueprintPick() {
    }

    public static Rule rule(Map<String, Rule> rules, String type) {
        Rule r = rules.get(type);
        return r != null ? r : rules.getOrDefault("default", new Rule(15, 20));
    }

    /** Hasta {@code count} planos distintos, sorteados con peso por tipo; mismo resultado para la misma semilla. */
    public static List<Candidate> pick(List<Candidate> all, Map<String, Rule> rules, int count, long seed) {
        List<Candidate> pool = new ArrayList<>(all);
        pool.sort(Comparator.comparing(Candidate::gunId));
        pool.removeIf(c -> rule(rules, c.type()).weight() <= 0);
        Random r = new Random(seed);
        List<Candidate> out = new ArrayList<>();
        while (out.size() < count && !pool.isEmpty()) {
            int total = 0;
            for (Candidate c : pool) {
                total += rule(rules, c.type()).weight();
            }
            int n = r.nextInt(total);
            for (int i = 0; i < pool.size(); i++) {
                n -= rule(rules, pool.get(i).type()).weight();
                if (n < 0) {
                    out.add(pool.remove(i));
                    break;
                }
            }
        }
        return out;
    }

    /** Ítem de TaCZ Blueprints para ese tipo de arma. */
    public static String itemFor(String type) {
        return "taczblueprints:blueprint_" + (TYPES.contains(type) ? type : "default");
    }

    public static String nbt(String gunId) {
        return "{GunId:\"" + gunId + "\"}";
    }
}
