package com.vectorga.siege;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Estado de los ataques: el último día que hubo uno, el que está en curso y los puestos que se perdieron. */
public final class SiegeData extends SavedData {
    private static final String NAME = "vectorga_asedio";

    /** Ataque en curso. */
    public static final class Active {
        public final int outpostId;
        public int wavesSent;
        public int secondsLeft;
        public int secondsSinceWave;
        public final Set<UUID> participants = new HashSet<>();

        Active(int outpostId, int secondsLeft) {
            this.outpostId = outpostId;
            this.secondsLeft = secondsLeft;
        }
    }

    private long lastDay = -1;
    private Active active;
    private final Map<Integer, Long> lostDay = new HashMap<>();

    public static SiegeData get(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(SiegeData::load, SiegeData::new, NAME);
    }

    public long lastDay() {
        return lastDay;
    }

    public Active active() {
        return active;
    }

    public Active start(int outpostId, long day, int seconds) {
        active = new Active(outpostId, seconds);
        lastDay = day;
        setDirty();
        return active;
    }

    public void markTried(long day) {
        lastDay = day;
        setDirty();
    }

    public void finish(boolean lost, long day) {
        if (active != null && lost) {
            lostDay.put(active.outpostId, day);
        }
        active = null;
        setDirty();
    }

    public long lostDay(int outpostId) {
        return lostDay.getOrDefault(outpostId, -1L);
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLong("UltimoDia", lastDay);
        CompoundTag lost = new CompoundTag();
        lostDay.forEach((k, v) -> lost.putLong(String.valueOf(k), v));
        tag.put("Perdidos", lost);
        if (active != null) {
            CompoundTag a = new CompoundTag();
            a.putInt("Puesto", active.outpostId);
            a.putInt("Olas", active.wavesSent);
            a.putInt("Quedan", active.secondsLeft);
            a.putInt("DesdeOla", active.secondsSinceWave);
            ListTag ps = new ListTag();
            for (UUID u : active.participants) {
                ps.add(NbtUtils.createUUID(u));
            }
            a.put("Jugadores", ps);
            tag.put("Activo", a);
        }
        return tag;
    }

    public static SiegeData load(CompoundTag tag) {
        SiegeData d = new SiegeData();
        d.lastDay = tag.contains("UltimoDia") ? tag.getLong("UltimoDia") : -1;
        CompoundTag lost = tag.getCompound("Perdidos");
        for (String k : lost.getAllKeys()) {
            try {
                d.lostDay.put(Integer.parseInt(k), lost.getLong(k));
            } catch (NumberFormatException ignored) {
                // clave rara: se ignora
            }
        }
        if (tag.contains("Activo")) {
            CompoundTag a = tag.getCompound("Activo");
            d.active = new Active(a.getInt("Puesto"), a.getInt("Quedan"));
            d.active.wavesSent = a.getInt("Olas");
            d.active.secondsSinceWave = a.getInt("DesdeOla");
            for (Tag t : a.getList("Jugadores", Tag.TAG_INT_ARRAY)) {
                d.active.participants.add(NbtUtils.loadUUID(t));
            }
        }
        return d;
    }
}
