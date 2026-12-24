package com.vectorga.jobs;

import com.vectorga.VectorgaConfig;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** Encargos de cada jugador (del día real actual), su racha y los destinos compartidos por equipo. */
public final class JobData extends SavedData {
    private static final String NAME = "vectorga_encargos";

    /** Encargos de un jugador. */
    public static final class PlayerJobs {
        public long day = Long.MIN_VALUE;
        public List<Job> jobs = new ArrayList<>();
        public int streak;
        public long lastDoneDay = Long.MIN_VALUE / 2;
        public int rerolls;
    }

    private final Map<UUID, PlayerJobs> players = new HashMap<>();
    /** "equipo|día|TIPO" → destino "x,y,z" (para que los compañeros reciban el mismo). */
    private final Map<String, String> destinations = new HashMap<>();

    public static JobData get(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(JobData::load, JobData::new, NAME);
    }

    /** Día real de los encargos según la configuración (hora y zona de renovación). */
    public static long today() {
        ZoneId zone;
        LocalTime at;
        try {
            zone = ZoneId.of(VectorgaConfig.JOBS_ZONE.get());
            at = LocalTime.parse(VectorgaConfig.JOBS_RENEW_AT.get());
        } catch (RuntimeException e) {
            zone = ZoneId.of("America/Argentina/Buenos_Aires");
            at = LocalTime.of(6, 0);
        }
        return DailyCycle.dayKey(Instant.now(), zone, at);
    }

    /** Los encargos del jugador; si cambió el día, se renuevan (los no cumplidos se pierden). */
    public PlayerJobs jobsFor(ServerPlayer p) {
        PlayerJobs pj = players.computeIfAbsent(p.getUUID(), k -> new PlayerJobs());
        long today = today();
        if (pj.day != today) {
            pj.day = today;
            pj.rerolls = 0;
            pj.jobs = roll(p, today, 0);
            setDirty();
        }
        return pj;
    }

    /** Hay encargos nuevos para el jugador (cambió el día desde la última vez). */
    public boolean isStale(UUID id) {
        PlayerJobs pj = players.get(id);
        return pj == null || pj.day != today();
    }

    private List<Job> roll(ServerPlayer p, long day, int rerolls) {
        long seed = p.server.overworld().getSeed() ^ ((long) rerolls << 40);
        return new ArrayList<>(JobRoll.roll(seed, p.getUUID(), day, VectorgaConfig.JOBS_PER_DAY.get(),
                JobRequests.get().size()));
    }

    /** Sortea encargos nuevos ya (comando de administrador). */
    public void reroll(ServerPlayer p) {
        PlayerJobs pj = jobsFor(p);
        pj.rerolls++;
        pj.jobs = roll(p, pj.day, pj.rerolls);
        setDirty();
    }

    public void update(UUID id, Job job) {
        PlayerJobs pj = players.get(id);
        if (pj != null && job.slot() < pj.jobs.size()) {
            pj.jobs.set(job.slot(), job);
            setDirty();
        }
    }

    public PlayerJobs peek(UUID id) {
        return players.get(id);
    }

    public String destination(String team, long day, JobType type) {
        return destinations.get(team + "|" + day + "|" + type);
    }

    public void setDestination(String team, long day, JobType type, String target) {
        destinations.put(team + "|" + day + "|" + type, target);
        setDirty();
    }

    // Para pruebas y administración.
    public void setJobs(UUID id, List<Job> jobs) {
        players.computeIfAbsent(id, k -> new PlayerJobs()).jobs = new ArrayList<>(jobs);
        setDirty();
    }

    public void setDay(UUID id, long day) {
        players.computeIfAbsent(id, k -> new PlayerJobs()).day = day;
        setDirty();
    }

    public void setStreak(UUID id, int streak, long lastDoneDay) {
        PlayerJobs pj = players.computeIfAbsent(id, k -> new PlayerJobs());
        pj.streak = streak;
        pj.lastDoneDay = lastDoneDay;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        players.forEach((id, pj) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("Dia", pj.day);
            t.putInt("Racha", pj.streak);
            t.putLong("UltimoDia", pj.lastDoneDay);
            t.putInt("Sorteos", pj.rerolls);
            ListTag list = new ListTag();
            for (Job j : pj.jobs) {
                CompoundTag jt = new CompoundTag();
                jt.putInt("Lugar", j.slot());
                jt.putString("Tipo", j.type().name());
                jt.putString("Objetivo", j.target());
                jt.putInt("Cantidad", j.amount());
                jt.putInt("Premio", j.rewardBase());
                if (j.bonusItem() != null) {
                    jt.putString("Extra", j.bonusItem());
                }
                jt.putString("Estado", j.state().name());
                jt.putInt("Avance", j.progress());
                list.add(jt);
            }
            t.put("Encargos", list);
            all.put(id.toString(), t);
        });
        tag.put("Jugadores", all);
        CompoundTag dest = new CompoundTag();
        destinations.forEach(dest::putString);
        tag.put("Destinos", dest);
        return tag;
    }

    public static JobData load(CompoundTag tag) {
        JobData d = new JobData();
        CompoundTag all = tag.getCompound("Jugadores");
        for (String k : all.getAllKeys()) {
            CompoundTag t = all.getCompound(k);
            PlayerJobs pj = new PlayerJobs();
            pj.day = t.getLong("Dia");
            pj.streak = t.getInt("Racha");
            pj.lastDoneDay = t.getLong("UltimoDia");
            pj.rerolls = t.getInt("Sorteos");
            for (Tag e : t.getList("Encargos", Tag.TAG_COMPOUND)) {
                CompoundTag jt = (CompoundTag) e;
                pj.jobs.add(new Job(jt.getInt("Lugar"), JobType.valueOf(jt.getString("Tipo")), jt.getString("Objetivo"),
                        jt.getInt("Cantidad"), jt.getInt("Premio"), jt.contains("Extra") ? jt.getString("Extra") : null,
                        Job.State.valueOf(jt.getString("Estado")), jt.getInt("Avance")));
            }
            d.players.put(UUID.fromString(k), pj);
        }
        CompoundTag dest = tag.getCompound("Destinos");
        for (String k : dest.getAllKeys()) {
            d.destinations.put(k, dest.getString(k));
        }
        return d;
    }
}
