package com.vectorga.jobs;

import com.saqueadores.api.Camps;
import com.vectorga.city.BarrelSpots.Cell;
import com.vectorga.city.CityEvents;
import com.vectorga.city.ExtraBarrels;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import mcjty.lostcities.LostCities;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCities;
import mcjty.lostcities.api.ILostCityInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Elige y prepara los destinos de Recuperar (paquete en un edificio) y Limpiar (campamento poblado). */
public final class Destinations {
    private Destinations() {
    }

    /** Coloca un paquete en un piso de un edificio de ciudad a 150–600 bloques de {@code from}; null si no hay. */
    public static BlockPos placePackage(ServerLevel level, BlockPos from, String team, long day, long seed) {
        ILostCities api = LostCities.lostCitiesImp;
        ILostCityInformation info = api == null ? null : api.getLostInfo(level);
        if (info == null) {
            return null;
        }
        Random r = new Random(seed);
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = r.nextDouble() * Math.PI * 2;
            double dist = 150 + r.nextDouble() * 450;
            int cx = (int) Math.floor((from.getX() + Math.cos(angle) * dist) / 16);
            int cz = (int) Math.floor((from.getZ() + Math.sin(angle) * dist) / 16);
            ILostChunkInfo chunk = info.getChunkInfo(cx, cz);
            if (chunk == null || !chunk.isCity() || chunk.getBuildingType() == null || chunk.getNumFloors() <= 0) {
                continue;
            }
            level.getChunk(cx, cz);
            int groundY = info.getRealHeight(chunk.getCityLevel());
            List<Integer> ys = ExtraBarrels.floorYs(groundY, chunk.getNumFloors(), 0);
            int floorY = ys.get(r.nextInt(ys.size()));
            List<BlockPos> free = new ArrayList<>();
            for (int x = 1; x < 15; x++) {
                for (int z = 1; z < 15; z++) {
                    BlockPos feet = new BlockPos((cx << 4) + x, floorY + 1, (cz << 4) + z);
                    if (CityEvents.classify(level, feet) == Cell.FLOOR_AIR) {
                        free.add(feet);
                    }
                }
            }
            if (free.isEmpty()) {
                continue;
            }
            BlockPos at = free.get(r.nextInt(free.size()));
            SupplyPackageBlock.place(level, at, team, day);
            return at;
        }
        return null;
    }

    /** Un campamento poblado a 300–800 bloques de {@code from}; null si no hay. */
    public static BlockPos pickCamp(ServerLevel level, BlockPos from, long seed) {
        List<BlockPos> ok = new ArrayList<>();
        for (BlockPos c : Camps.populated(level)) {
            double d = Math.sqrt(c.distToCenterSqr(from.getX(), c.getY(), from.getZ()));
            if (d >= 300 && d <= 800) {
                ok.add(c);
            }
        }
        if (ok.isEmpty()) {
            return null;
        }
        ok.sort((a, b) -> Long.compare(a.asLong(), b.asLong()));
        return ok.get(new Random(seed).nextInt(ok.size()));
    }

    /** Coloca un paquete dentro de una zona de esporas a 150–600 bloques de {@code from}; null si no hay. */
    public static BlockPos placePackageInSpores(ServerLevel level, BlockPos from, String team, long day, long seed) {
        List<com.vectorga.spores.SporeData.Zone> ok = new ArrayList<>();
        for (com.vectorga.spores.SporeData.Zone z : com.vectorga.spores.SporeData.get(level).all()) {
            double dx = (z.cx() << 4) + 8 - from.getX();
            double dz = (z.cz() << 4) + 8 - from.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= 150 && d <= 600) {
                ok.add(z);
            }
        }
        ok.sort((a, b) -> a.cx() != b.cx() ? Integer.compare(a.cx(), b.cx())
                : a.cz() != b.cz() ? Integer.compare(a.cz(), b.cz()) : Integer.compare(a.box().minY(), b.box().minY()));
        Random r = new Random(seed ^ 0xE5B0L);
        java.util.Collections.shuffle(ok, r);
        for (int i = 0; i < Math.min(40, ok.size()); i++) {
            com.vectorga.spores.SporeData.Zone z = ok.get(i);
            level.getChunk(z.cx(), z.cz());
            List<BlockPos> free = new ArrayList<>();
            for (int y = z.box().minY(); y < z.box().maxY(); y++) {
                for (int x = 1; x < 15; x++) {
                    for (int zz = 1; zz < 15; zz++) {
                        BlockPos feet = new BlockPos((z.cx() << 4) + x, y, (z.cz() << 4) + zz);
                        if (CityEvents.classify(level, feet) == Cell.FLOOR_AIR) {
                            free.add(feet);
                        }
                    }
                }
            }
            if (!free.isEmpty()) {
                BlockPos at = free.get(r.nextInt(free.size()));
                SupplyPackageBlock.place(level, at, team, day);
                return at;
            }
        }
        return null;
    }
}
