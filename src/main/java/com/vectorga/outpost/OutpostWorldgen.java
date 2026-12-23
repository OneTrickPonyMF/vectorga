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

    static OutpostGrid grid(ServerLevel level) {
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
        OutpostGrid grid = grid(level);
        int[] cell = grid.cellOf(cx, cz);
        OutpostData data = OutpostData.get(level);
        boolean taken = data.all().stream().anyMatch(o -> {
            int[] oc = grid.cellOf(o.center().getX() >> 4, o.center().getZ() >> 4);
            return oc[0] == cell[0] && oc[1] == cell[1];
        });
        if (taken || nearCity(level, cx, cz) || wet(level, cx, cz)) {
            return;
        }
        try {
            OutpostPlacer.place(level, new BlockPos(cx * 16 + 8, 0, cz * 16 + 8), grid.variant(cell[0], cell[1]));
        } catch (RuntimeException e) {
            VectorgaMod.LOGGER.error("Vectorga: no pude colocar el puesto en el chunk {} {}", cx, cz, e);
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
