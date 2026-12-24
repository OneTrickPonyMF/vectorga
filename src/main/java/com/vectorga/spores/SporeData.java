package com.vectorga.spores;

import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;

/** Zonas de esporas del mundo: cajas verticales por chunk. Se guarda en el overworld. */
public final class SporeData extends SavedData {
    private static final String NAME = "vectorga_esporas";
    private final Map<Long, List<SporeBox>> boxes = new HashMap<>();
    private int count;
    private static volatile boolean loggedFirst;

    public record Zone(int cx, int cz, SporeBox box) {
    }

    public static SporeData get(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(SporeData::load, SporeData::new, NAME);
    }

    public void add(int cx, int cz, SporeBox b) {
        boxes.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(b);
        count++;
        setDirty();
        if (!loggedFirst) {
            loggedFirst = true;
            VectorgaMod.LOGGER.info("Vectorga: primera zona de esporas registrada (chunk {}, {}, y {} a {})",
                    cx, cz, b.minY(), b.maxY());
        }
    }

    public List<SporeBox> at(int cx, int cz) {
        return boxes.getOrDefault(ChunkPos.asLong(cx, cz), List.of());
    }

    /** La caja que contiene la posición, o null. */
    public SporeBox boxAt(BlockPos p) {
        for (SporeBox b : at(p.getX() >> 4, p.getZ() >> 4)) {
            if (b.contains(p.getY())) {
                return b;
            }
        }
        return null;
    }

    public boolean contains(BlockPos p) {
        return boxAt(p) != null;
    }

    public int removeChunk(int cx, int cz) {
        List<SporeBox> gone = boxes.remove(ChunkPos.asLong(cx, cz));
        int n = gone == null ? 0 : gone.size();
        count -= n;
        if (n > 0) {
            setDirty();
        }
        return n;
    }

    public int count() {
        return count;
    }

    /** Zonas cuyo chunk está a {@code radius} bloques o menos (en horizontal) de la posición. */
    public List<Zone> near(BlockPos p, int radius) {
        List<Zone> out = new ArrayList<>();
        int r = (radius >> 4) + 1;
        int pcx = p.getX() >> 4;
        int pcz = p.getZ() >> 4;
        long r2 = (long) radius * radius;
        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                List<SporeBox> list = boxes.get(ChunkPos.asLong(cx, cz));
                if (list == null) {
                    continue;
                }
                long dx = (cx << 4) + 8 - p.getX();
                long dz = (cz << 4) + 8 - p.getZ();
                if (dx * dx + dz * dz > r2) {
                    continue;
                }
                for (SporeBox b : list) {
                    out.add(new Zone(cx, cz, b));
                }
            }
        }
        return out;
    }

    /** Todas las zonas (para elegir destinos lejanos sin recorrer chunks). */
    public List<Zone> all() {
        List<Zone> out = new ArrayList<>(count);
        boxes.forEach((k, list) -> {
            int cx = ChunkPos.getX(k);
            int cz = ChunkPos.getZ(k);
            for (SporeBox b : list) {
                out.add(new Zone(cx, cz, b));
            }
        });
        return out;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        boxes.forEach((k, l) -> {
            for (SporeBox b : l) {
                list.add(new IntArrayTag(new int[]{ChunkPos.getX(k), ChunkPos.getZ(k), b.minY(), b.maxY()}));
            }
        });
        tag.put("zonas", list);
        return tag;
    }

    public static SporeData load(CompoundTag tag) {
        SporeData d = new SporeData();
        for (Tag t : tag.getList("zonas", Tag.TAG_INT_ARRAY)) {
            int[] a = ((IntArrayTag) t).getAsIntArray();
            if (a.length == 4) {
                d.boxes.computeIfAbsent(ChunkPos.asLong(a[0], a[1]), k -> new ArrayList<>()).add(new SporeBox(a[2], a[3]));
                d.count++;
            }
        }
        return d;
    }
}
