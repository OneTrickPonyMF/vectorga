package com.vectorga.outpost;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import mcjty.lostcities.LostCities;
import mcjty.lostcities.api.ILostCities;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCityInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Puestos que aparecen con el mundo: un chunk candidato por celda de {@code distancia} bloques. Cuando ese chunk se
 * genera, el puesto se coloca en un tick del servidor (uno por tick), salvo que caiga en una ciudad o en el agua.
 */
public final class OutpostWorldgen {
    private static final Deque<long[]> QUEUE = new ArrayDeque<>();
    private static final Set<Long> QUEUED = new HashSet<>();

    private OutpostWorldgen() {
    }

    public static OutpostGrid grid(ServerLevel level) {
        return new OutpostGrid(level.getSeed(), Math.round(VectorgaConfig.OUTPOST_DISTANCE.get() / 16f));
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !VectorgaConfig.OUTPOST_WORLDGEN.get()) {
            return;
        }
        int cx = event.getChunk().getPos().x;
        int cz = event.getChunk().getPos().z;
        if (grid(level).isCandidate(cx, cz) && QUEUED.add(((long) cx << 32) ^ (cz & 0xFFFFFFFFL))) {
            QUEUE.add(new long[]{cx, cz});
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) {
            return;
        }
        long[] c = QUEUE.poll();
        int cx = (int) c[0];
        int cz = (int) c[1];
        QUEUED.remove(((long) cx << 32) ^ (cz & 0xFFFFFFFFL));
        ServerLevel level = event.getServer().overworld();
        int[] cell = grid(level).cellOf(cx, cz);
        tryPlaceCell(level, cell[0], cell[1]);
    }

    /**
     * El puesto de esa celda de la grilla: el que ya está, o uno nuevo en su chunk candidato (genera el chunk si hace
     * falta). Vacío si el candidato cae en una ciudad o en el agua.
     */
    public static java.util.Optional<Outpost> tryPlaceCell(ServerLevel level, int cellX, int cellZ) {
        OutpostGrid grid = grid(level);
        OutpostData data = OutpostData.get(level);
        java.util.Optional<Outpost> there = data.all().stream().filter(o -> {
            int[] oc = grid.cellOf(o.center().getX() >> 4, o.center().getZ() >> 4);
            return oc[0] == cellX && oc[1] == cellZ;
        }).findFirst();
        if (there.isPresent()) {
            return there;
        }
        int[] c = grid.candidate(cellX, cellZ);
        level.getChunk(c[0], c[1]);
        if (nearCity(level, c[0], c[1]) || wet(level, c[0], c[1])) {
            return java.util.Optional.empty();
        }
        try {
            return java.util.Optional.of(OutpostPlacer.place(level, new BlockPos(c[0] * 16 + 8, 0, c[1] * 16 + 8),
                    grid.variant(cellX, cellZ)));
        } catch (RuntimeException e) {
            VectorgaMod.LOGGER.error("Vectorga: no pude colocar el puesto en el chunk {} {}", c[0], c[1], e);
            return java.util.Optional.empty();
        }
    }

    private static boolean nearCity(ServerLevel level, int cx, int cz) {
        ILostCities api = LostCities.lostCitiesImp;
        ILostCityInformation info = api == null ? null : api.getLostInfo(level);
        if (info == null) {
            return false;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                ILostChunkInfo chunk = info.getChunkInfo(cx + dx, cz + dz);
                if (chunk != null && chunk.isCity()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean wet(ServerLevel level, int cx, int cz) {
        int x = cx * 16 + 8;
        int z = cz * 16 + 8;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
        return !level.getBlockState(new BlockPos(x, y, z)).getFluidState().isEmpty();
    }
}
