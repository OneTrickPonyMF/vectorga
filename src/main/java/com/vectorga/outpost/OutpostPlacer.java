package com.vectorga.outpost;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.entity.TraderEntity;
import com.vectorga.registry.ModEntities;
import com.vectorga.trade.TraderRole;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.AABB;

/** Coloca un puesto: plantilla sobre el terreno, cimientos, comerciantes en sus marcadores y registro. */
public final class OutpostPlacer {
    static final int HALF = 16;
    private static final int FOUNDATION = 8;

    private OutpostPlacer() {
    }

    /** Coloca el puesto centrado en la columna de {@code center} (la altura se toma del terreno). */
    public static Outpost place(ServerLevel level, BlockPos center, Variant v) {
        ResourceLocation id = new ResourceLocation(VectorgaMod.MOD_ID, "puesto/" + v.id());
        Optional<StructureTemplate> found = level.getStructureManager().get(id);
        if (found.isEmpty()) {
            throw new IllegalStateException("falta la plantilla " + id);
        }
        StructureTemplate template = found.get();
        int groundY = medianSurface(level, center) - 1;
        BlockPos origin = new BlockPos(center.getX() - HALF, groundY, center.getZ() - HALF);
        foundation(level, origin, template.getSize().getX(), template.getSize().getZ());
        StructurePlaceSettings settings = new StructurePlaceSettings();
        template.placeInWorld(level, origin, origin, settings, level.getRandom(), 2);

        BlockPos realCenter = origin.offset(HALF, 1, HALF);
        Map<TraderRole, BlockPos> spots = new EnumMap<>(TraderRole.class);
        BlockPos gate = null;
        for (StructureTemplate.StructureBlockInfo info : template.filterBlocks(origin, settings, Blocks.STRUCTURE_BLOCK)) {
            level.setBlock(info.pos(), Blocks.AIR.defaultBlockState(), 2);
            String meta = info.nbt() == null ? "" : info.nbt().getString("metadata");
            if (meta.startsWith("comerciante:")) {
                TraderRole role = TraderRole.byId(meta.substring("comerciante:".length()));
                if (v.large() || role == TraderRole.GENERAL) {
                    spots.put(role, info.pos());
                }
            } else if (meta.equals("salida")) {
                gate = info.pos();
            }
        }
        BlockPos exit = exitFor(level, realCenter, gate == null ? realCenter.south(HALF) : gate);
        OutpostData data = OutpostData.get(level);
        Outpost o = data.add(realCenter, v, exit, spots);
        respawnMissingTraders(level, o);
        VectorgaMod.LOGGER.info("Vectorga: puesto {} ({}) en {}", o.id(), v.id(), realCenter.toShortString());
        return o;
    }

    /** La salida queda en la dirección del portón, apenas afuera de la zona segura, sobre el terreno. */
    static BlockPos exitFor(ServerLevel level, BlockPos center, BlockPos gate) {
        double[] p = SafeZone.pushOut(center.getX() + 0.5, center.getZ() + 0.5, gate.getX() + 0.5, gate.getZ() + 0.5,
                VectorgaConfig.SAFE_RADIUS.get(), 3);
        int x = (int) Math.floor(p[0]);
        int z = (int) Math.floor(p[1]);
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, y, z);
    }

    /** Pone los comerciantes que falten (por rol, dentro del puesto). Devuelve cuántos puso. */
    public static int respawnMissingTraders(ServerLevel level, Outpost o) {
        List<TraderEntity> present = level.getEntitiesOfClass(TraderEntity.class,
                new AABB(o.center()).inflate(HALF + 8, 16, HALF + 8), t -> t.outpostId() == o.id() && t.isAlive());
        int placed = 0;
        for (Map.Entry<TraderRole, BlockPos> e : o.traderSpots().entrySet()) {
            if (present.stream().anyMatch(t -> t.role() == e.getKey())) {
                continue;
            }
            TraderEntity t = ModEntities.COMERCIANTE.get().create(level);
            if (t == null) {
                continue;
            }
            BlockPos p = e.getValue();
            float yaw = facingToward(p, o.center());
            t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, 0F);
            t.setYHeadRot(yaw);
            t.setYBodyRot(yaw);
            t.setRole(e.getKey());
            t.setOutpostId(o.id());
            t.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null, null);
            if (level.addFreshEntity(t)) {
                placed++;
            }
        }
        return placed;
    }

    private static float facingToward(BlockPos from, BlockPos to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
    }

    private static int medianSurface(ServerLevel level, BlockPos center) {
        List<Integer> ys = new ArrayList<>();
        for (int dx = -HALF; dx <= HALF; dx += 4) {
            for (int dz = -HALF; dz <= HALF; dz += 4) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                level.getChunk(x >> 4, z >> 4);
                ys.add(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
            }
        }
        Integer[] arr = ys.toArray(new Integer[0]);
        Arrays.sort(arr);
        return arr[arr.length / 2];
    }

    /** Rellena con tierra debajo del piso donde haya aire o agua (hasta 8 bloques), para que no quede flotando. */
    private static void foundation(ServerLevel level, BlockPos origin, int sizeX, int sizeZ) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                for (int dy = 1; dy <= FOUNDATION; dy++) {
                    p.set(origin.getX() + x, origin.getY() - dy, origin.getZ() + z);
                    var state = level.getBlockState(p);
                    if (!state.isAir() && state.getFluidState().isEmpty() && !state.canBeReplaced()) {
                        break;
                    }
                    level.setBlock(p, Blocks.DIRT.defaultBlockState(), 2);
                }
            }
        }
    }
}
