package com.vectorga.spores;

import com.vectorga.VectorgaConfig;
import com.vectorga.city.OwnBuildings;
import java.util.ArrayList;
import java.util.List;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCityInformation;
import mcjty.lostcities.api.RailChunkType;

/** Qué cajas de esporas tiene un chunk de Lost Cities recién generado. */
public final class SporeGen {
    private SporeGen() {
    }

    public static List<SporeBox> zonesFor(ILostCityInformation info, ILostChunkInfo chunk, long seed, int cx, int cz) {
        if (!VectorgaConfig.SPORES_ON.get()) {
            return List.of();
        }
        return zonesFor(info, chunk, seed, cx, cz, VectorgaConfig.SPORE_CELLAR.get(), VectorgaConfig.SPORE_TUNNEL.get(),
                VectorgaConfig.SPORE_STATION.get());
    }

    public static List<SporeBox> zonesFor(ILostCityInformation info, ILostChunkInfo chunk, long seed, int cx, int cz,
                                          double cellarChance, double tunnelChance, double stationChance) {
        List<SporeBox> out = new ArrayList<>();
        if (chunk == null) {
            return out;
        }
        int streetY = info.getRealHeight(chunk.getCityLevel());
        SporeBox cellar = cellarBox(info, chunk, seed, cx, cz, cellarChance);
        if (cellar != null) {
            out.add(cellar);
        }
        RailChunkType rail = chunk.getRailType();
        if (rail != null && rail != RailChunkType.NONE && !rail.isSurface()) {
            boolean infected = rail.isStation() ? SporeRoll.station(seed, cx, cz, stationChance)
                    : SporeRoll.tunnel(seed, cx, cz, tunnelChance);
            if (infected) {
                SporeBox t = SporeBox.tunnel(info.getRealHeight(chunk.getRailLevel()), streetY);
                if (t.maxY() >= t.minY()) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    /** Caja del sótano infectado del edificio de este chunk, o null. */
    public static SporeBox cellarBox(ILostCityInformation info, ILostChunkInfo chunk, long seed, int cx, int cz,
                                     double chance) {
        if (!chunk.isCity() || chunk.getBuildingType() == null || chunk.getNumCellars() <= 0) {
            return null;
        }
        if (OwnBuildings.typeOf(chunk.getBuildingId() == null ? null : chunk.getBuildingId().toString()).isPresent()) {
            return null;
        }
        int kx = cx;
        int kz = cz;
        ILostChunkInfo.MultiBuildingInfo mb = chunk.getMultiBuildingInfo();
        if (mb != null) {
            kx -= mb.offsetX();
            kz -= mb.offsetZ();
        }
        if (!SporeRoll.cellar(seed, kx, kz, chance)) {
            return null;
        }
        return SporeBox.cellar(info.getRealHeight(chunk.getCityLevel()), chunk.getNumCellars());
    }
}
