package com.vectorga.spores;

import com.vectorga.VectorgaConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;

/** Hace aparecer infectados dentro de las zonas de esporas cerca de los jugadores. */
public final class SporeSpawner {
    /** Marca de los infectados que aparecen por las esporas. */
    public static final String TAG = "vectorga_esporas";

    static final int ATTEMPTS = 12;
    static final int MIN_DIST = 12;
    static final int COUNT_RADIUS = 32;

    private SporeSpawner() {
    }

    /** Un infectado nuevo si el jugador está en una zona y hay menos del tope; null si no corresponde. */
    public static Entity trySpawn(ServerLevel level, ServerPlayer p, Random r) {
        if (!VectorgaConfig.MUTANTS_ON.get()) {
            return null;
        }
        SporeData data = SporeData.get(level);
        if (!data.contains(p.blockPosition())) {
            return null;
        }
        int present = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(COUNT_RADIUS),
                m -> m.isAlive() && m.getType().is(com.vectorga.jobs.JobEvents.INFECTED) && data.contains(m.blockPosition())).size();
        if (present >= VectorgaConfig.MUTANTS_CAP.get()) {
            return null;
        }
        List<WeightedPick.Entry<EntityType<?>>> creatures = SporeCreatures.get(level.getDayTime() / 24000L);
        if (creatures.isEmpty()) {
            return null;
        }
        List<SporeData.Zone> zones = new ArrayList<>();
        int pcx = p.blockPosition().getX() >> 4;
        int pcz = p.blockPosition().getZ() >> 4;
        for (int cx = pcx - 1; cx <= pcx + 1; cx++) {
            for (int cz = pcz - 1; cz <= pcz + 1; cz++) {
                for (SporeBox b : data.at(cx, cz)) {
                    zones.add(new SporeData.Zone(cx, cz, b));
                }
            }
        }
        for (int i = 0; i < ATTEMPTS; i++) {
            SporeData.Zone z = zones.get(r.nextInt(zones.size()));
            BlockPos at = floorIn(level, (z.cx() << 4) + r.nextInt(16), (z.cz() << 4) + r.nextInt(16), z.box());
            if (at == null || !farFromPlayers(level, at) || level.getBrightness(LightLayer.BLOCK, at) > 7) {
                continue;
            }
            EntityType<?> type = WeightedPick.pick(creatures, r);
            Entity e = type == null ? null : type.create(level);
            if (!(e instanceof Mob mob)) {
                if (e != null) {
                    e.discard();
                }
                continue;
            }
            mob.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, r.nextFloat() * 360F, 0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
            mob.addTag(TAG);
            level.addFreshEntityWithPassengers(mob);
            return mob;
        }
        return null;
    }

    /** Primer lugar de pie (aire, aire arriba, piso firme) bajando desde el techo de la caja en esa columna. */
    /**
     * Las reglas de aparición del modpack (InControl) frenan a los infectados fuertes bajo tierra. Los de las esporas
     * ya respetan su día ("desdeDia" en criaturas.json), así que nadie más los bloquea.
     */
    @net.minecraftforge.eventbus.api.SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST,
            receiveCanceled = true)
    public static void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (event.isCanceled() && !event.loadedFromDisk() && (event.getEntity().getTags().contains(TAG)
                || event.getEntity().getTags().contains(com.vectorga.siege.SiegeService.TAG))) {
            event.setCanceled(false);
        }
    }

    static BlockPos floorIn(ServerLevel level, int x, int z, SporeBox box) {
        for (int y = box.maxY() - 1; y >= box.minY(); y--) {
            BlockPos feet = new BlockPos(x, y, z);
            BlockPos below = feet.below();
            if (level.getBlockState(feet).isAir() && level.getBlockState(feet.above()).isAir()
                    && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                return feet;
            }
        }
        return null;
    }

    static boolean farFromPlayers(ServerLevel level, BlockPos at) {
        for (Player pl : level.players()) {
            if (pl.distanceToSqr(at.getX() + 0.5, at.getY(), at.getZ() + 0.5) < MIN_DIST * MIN_DIST) {
                return false;
            }
        }
        return true;
    }
}
