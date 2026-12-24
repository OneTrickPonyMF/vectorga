package com.vectorga.jobs;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/** A quién le cuenta un paso cumplido: compañeros cercanos que tienen ese mismo encargo. */
public final class TeamShare {
    public record Member(UUID id, double x, double z) {
    }

    private TeamShare() {
    }

    public static List<Member> receivers(List<Member> team, Member actor, double maxDist, Predicate<Member> hasJob) {
        List<Member> out = new ArrayList<>();
        for (Member m : team) {
            if (m.id().equals(actor.id())) {
                continue;
            }
            double dx = m.x() - actor.x();
            double dz = m.z() - actor.z();
            if (dx * dx + dz * dz <= maxDist * maxDist && hasJob.test(m)) {
                out.add(m);
            }
        }
        return out;
    }
}
