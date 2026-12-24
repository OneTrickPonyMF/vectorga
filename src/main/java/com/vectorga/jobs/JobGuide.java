package com.vectorga.jobs;

import com.vectorga.network.JobTargetsPacket;
import com.vectorga.network.ModNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Guía de los encargos con destino: lo que muestra el cliente en pantalla y la columna de partículas de cerca. */
public final class JobGuide {
    static final double PARTICLES_RANGE = 64;

    private JobGuide() {
    }

    static int[] parse(String target) {
        try {
            String[] p = target.split(",");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** Cada segundo: partículas a los que están cerca; cada 2 s, los destinos a todos. */
    static void tick(MinecraftServer server, int tick) {
        ServerLevel level = server.overworld();
        JobData data = JobData.get(level);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            JobData.PlayerJobs pj = data.peek(p.getUUID());
            if (pj == null) {
                continue;
            }
            List<JobTargetsPacket.Target> targets = new ArrayList<>();
            for (Job j : pj.jobs) {
                if (j.state() != Job.State.ACEPTADO || (j.type() != JobType.RECUPERAR && j.type() != JobType.LIMPIAR)) {
                    continue;
                }
                int[] t = parse(j.target());
                if (t == null) {
                    continue;
                }
                targets.add(new JobTargetsPacket.Target(j.type().name(), t[0], t[2]));
                double dx = t[0] + 0.5 - p.getX();
                double dz = t[2] + 0.5 - p.getZ();
                if (p.level() == level && dx * dx + dz * dz <= PARTICLES_RANGE * PARTICLES_RANGE) {
                    for (int y = 0; y < 20; y += 2) {
                        level.sendParticles(p, ParticleTypes.END_ROD, true, t[0] + 0.5, t[1] + 1 + y, t[2] + 0.5, 2,
                                0.1, 0.4, 0.1, 0.01);
                    }
                }
            }
            if (tick % 40 == 0) {
                ModNetwork.send(p, new JobTargetsPacket(targets));
            }
        }
    }
}
