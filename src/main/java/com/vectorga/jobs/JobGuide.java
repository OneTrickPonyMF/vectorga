package com.vectorga.jobs;

import com.vectorga.network.JobHudPacket;
import com.vectorga.network.ModNetwork;
import java.util.ArrayList;
import java.util.List;
import com.vectorga.trade.OfferStacks;
import com.vectorga.trade.TradeData;
import com.vectorga.trade.TradeService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Guía de los encargos con destino: lo que muestra el cliente en pantalla y la columna de partículas de cerca. */
public final class JobGuide {
    static final double PARTICLES_RANGE = 64;

    private JobGuide() {
    }

    /** "x,y,z" (con o sin ",esporas") a coordenadas; null si no es una posición. */
    public static int[] parseTarget(String target) {
        return parse(target);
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
            for (Job j : pj.jobs) {
                if (j.state() != Job.State.ACEPTADO || (j.type() != JobType.RECUPERAR && j.type() != JobType.LIMPIAR)) {
                    continue;
                }
                int[] t = parse(j.target());
                if (t == null) {
                    continue;
                }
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
                ModNetwork.send(p, new JobHudPacket(rows(p, pj)));
            }
        }
    }

    /** Filas de la ventanita: encargos aceptados o cumplidos sin cobrar, en orden. */
    public static List<JobHudPacket.Row> rows(ServerPlayer p, JobData.PlayerJobs pj) {
        List<JobHudPacket.Row> out = new ArrayList<>();
        for (Job j : pj.jobs) {
            if (j.state() != Job.State.ACEPTADO && j.state() != Job.State.CUMPLIDO) {
                continue;
            }
            Component label;
            int held = 0;
            int needed = 0;
            if (j.type() == JobType.CONSEGUIR) {
                TradeData.Offer req = JobService.request(j);
                ItemStack s = req == null ? ItemStack.EMPTY : OfferStacks.stack(req);
                label = Component.translatable(JobHudLine.labelKey(j),
                        s.isEmpty() ? Component.literal("?") : s.getHoverName());
                if (req != null) {
                    held = TradeService.held(p, req);
                    needed = req.count();
                }
            } else {
                label = Component.translatable(JobHudLine.labelKey(j));
            }
            int[] t = (j.type() == JobType.RECUPERAR || j.type() == JobType.LIMPIAR) ? parse(j.target()) : null;
            out.add(new JobHudPacket.Row(label, JobHudLine.progress(j, held, needed), t != null,
                    t == null ? 0 : t[0], t == null ? 0 : t[2]));
        }
        return out;
    }
}
