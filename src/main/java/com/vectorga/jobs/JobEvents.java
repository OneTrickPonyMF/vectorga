package com.vectorga.jobs;

import com.saqueadores.api.CampClearedEvent;
import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Avance de los encargos: cazar, campamentos vaciados, paquetes; y aviso de encargos nuevos. */
public final class JobEvents {
    public static final TagKey<EntityType<?>> INFECTED =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(VectorgaMod.MOD_ID, "infectados"));
    private static final ResourceLocation SAQUEADOR = new ResourceLocation("saqueadores", "saqueador");
    /** Víctima → jugadores que le hicieron daño (se borra al morir; las entradas viejas se limpian cada tanto). */
    private static final Map<UUID, Set<UUID>> HITS = new HashMap<>();

    private JobEvents() {
    }

    static String pos(BlockPos p) {
        return p.getX() + "," + p.getY() + "," + p.getZ();
    }

    /** Suma {@code n} al encargo aceptado de ese tipo y objetivo del jugador y de sus compañeros cerca. */
    static void advance(ServerLevel level, ServerPlayer actor, JobType type, String target, int n) {
        JobData data = JobData.get(level);
        List<ServerPlayer> receivers = new ArrayList<>();
        receivers.add(actor);
        List<ServerPlayer> mates = Teams.mates(actor);
        List<TeamShare.Member> team = new ArrayList<>();
        team.add(new TeamShare.Member(actor.getUUID(), actor.getX(), actor.getZ()));
        for (ServerPlayer m : mates) {
            if (m.level() == actor.level()) {
                team.add(new TeamShare.Member(m.getUUID(), m.getX(), m.getZ()));
            }
        }
        for (TeamShare.Member m : TeamShare.receivers(team, team.get(0), VectorgaConfig.JOBS_TEAM_DISTANCE.get(),
                mm -> has(data, mm.id(), type, target))) {
            ServerPlayer mate = level.getServer().getPlayerList().getPlayer(m.id());
            if (mate != null) {
                receivers.add(mate);
            }
        }
        for (ServerPlayer p : receivers) {
            JobData.PlayerJobs pj = data.jobsFor(p);
            for (Job j : pj.jobs) {
                if (j.type() == type && j.state() == Job.State.ACEPTADO && samePlace(j.target(), target)) {
                    Job next = j.advance(n);
                    data.update(p.getUUID(), next);
                    if (next.state() == Job.State.CUMPLIDO) {
                        p.displayClientMessage(Component.translatable("vectorga.encargos.cumplido"), true);
                    }
                    break;
                }
            }
        }
    }

    private static boolean has(JobData data, UUID id, JobType type, String target) {
        JobData.PlayerJobs pj = data.peek(id);
        return pj != null && pj.jobs.stream().anyMatch(j -> j.type() == type && j.state() == Job.State.ACEPTADO
                && samePlace(j.target(), target));
    }

    /** El destino de un encargo es esa posición (con o sin la marca ",esporas"). */
    static boolean samePlace(String jobTarget, String target) {
        return jobTarget.equals(target) || jobTarget.equals(target + ",esporas");
    }

    /** Cumple un encargo con destino (Recuperar, Limpiar) del jugador y sus compañeros cercanos. */
    public static void completeTarget(ServerLevel level, ServerPlayer actor, JobType type, BlockPos where) {
        advance(level, actor, type, pos(where), Integer.MAX_VALUE / 2);
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getSource().getEntity() instanceof Player p)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim.getType().is(INFECTED) || SAQUEADOR.equals(ForgeRegistries.ENTITY_TYPES.getKey(victim.getType()))) {
            HITS.computeIfAbsent(victim.getUUID(), k -> new HashSet<>()).add(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        Set<UUID> who = HITS.remove(victim.getUUID());
        if (who == null) {
            return;
        }
        String kind = victim.getType().is(INFECTED) ? "infectados"
                : SAQUEADOR.equals(ForgeRegistries.ENTITY_TYPES.getKey(victim.getType())) ? "saqueadores" : null;
        if (kind == null) {
            return;
        }
        for (UUID id : who) {
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
            if (p != null) {
                advance(level, p, JobType.CAZAR, kind, 1);
            }
        }
    }

    @SubscribeEvent
    public static void onCampCleared(CampClearedEvent event) {
        for (UUID id : event.players()) {
            ServerPlayer p = event.level().getServer().getPlayerList().getPlayer(id);
            if (p != null) {
                completeTarget(event.level(), p, JobType.LIMPIAR, event.core());
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        int tick = event.getServer().getTickCount();
        if (tick % 400 == 0) {
            ServerLevel level = event.getServer().overworld();
            JobData data = JobData.get(level);
            for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
                if (data.isStale(p.getUUID())) {
                    data.jobsFor(p);
                    p.displayClientMessage(Component.translatable("vectorga.encargos.nuevos"), false);
                }
            }
        }
        if (tick % 6000 == 0 && HITS.size() > 5000) {
            HITS.clear();
        }
        if (tick % 20 == 0) {
            JobGuide.tick(event.getServer(), tick);
        }
    }
}
