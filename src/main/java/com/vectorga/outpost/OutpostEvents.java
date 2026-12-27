package com.vectorga.outpost;

import com.saqueadores.api.ProtectedAreas;
import com.vectorga.VectorgaConfig;
import com.vectorga.entity.TraderEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Zona segura y horario de los puestos (solo en el overworld). */
public final class OutpostEvents {
    private static final int SPAWN_MARGIN = 8;
    private static final int WATCH_MARGIN = 32;

    private OutpostEvents() {
    }

    /** Se llama una vez al cargar el mod: los saqueadores no apuntan ni patrullan dentro de los puestos. */
    public static void registerProtectedArea() {
        ProtectedAreas.register("vectorga:puestos", (level, x, y, z) -> level instanceof ServerLevel sl
                && sl.dimension() == Level.OVERWORLD && OutpostData.get(sl).at(x, z).isPresent());
    }

    private static Optional<Outpost> zoneAt(Level level, double x, double z) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) {
            return Optional.empty();
        }
        return OutpostData.get(sl).at(x, z);
    }

    private static boolean inZone(Entity e) {
        return zoneAt(e.level(), e.getX(), e.getZ()).isPresent();
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                || event.getSource().is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) {
            return; // /kill y el vacío siguen funcionando
        }
        Entity victim = event.getEntity();
        Entity attacker = event.getSource().getEntity();
        Optional<Outpost> victimZone = zoneAt(victim.level(), victim.getX(), victim.getZ());
        Optional<Outpost> attackerZone = attacker instanceof Player
                ? zoneAt(attacker.level(), attacker.getX(), attacker.getZ()) : Optional.empty();
        if (victimZone.isEmpty() && attackerZone.isEmpty()) {
            return;
        }
        // Los comerciantes nunca se lastiman, y entre jugadores no hay daño dentro de un puesto.
        if (victim instanceof com.vectorga.entity.TraderEntity || (victim instanceof Player && attacker instanceof Player)) {
            event.setCanceled(true);
            return;
        }
        // Durante un ataque, la zona de ese puesto deja de proteger contra (y a) los monstruos.
        if (!protects(victim.level(), victimZone) && !protects(victim.level(), attackerZone)) {
            return;
        }
        event.setCanceled(true);
    }

    /** true si hay zona y no está bajo ataque. */
    private static boolean protects(Level level, Optional<Outpost> zone) {
        return zone.isPresent() && !(level instanceof ServerLevel sl
                && com.vectorga.siege.SiegeService.underSiege(sl, zone.get().id()));
    }

    private static boolean mayBuild(Player p) {
        return p == null ? false : p.isCreative() || p.hasPermissions(2);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        BlockPos p = event.getPos();
        if (!mayBuild(event.getPlayer()) && zoneAt((Level) event.getLevel(), p.getX() + 0.5, p.getZ() + 0.5).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        BlockPos p = event.getPos();
        Player player = event.getEntity() instanceof Player pl ? pl : null;
        if (event.getLevel() instanceof Level level && !mayBuild(player)
                && zoneAt(level, p.getX() + 0.5, p.getZ() + 0.5).isPresent()) {
            event.setCanceled(true);
        }
    }

    private static boolean nearZone(Level level, double x, double z) {
        if (!(level instanceof ServerLevel sl) || sl.dimension() != Level.OVERWORLD) {
            return false;
        }
        double r = VectorgaConfig.SAFE_RADIUS.get() + SPAWN_MARGIN;
        for (Outpost o : OutpostData.get(sl).all()) {
            if (SafeZone.inside(o.center().getX() + 0.5, o.center().getZ() + 0.5, x, z, r)) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getEntity() instanceof Enemy && nearZone(event.getEntity().level(), event.getX(), event.getZ())) {
            event.setSpawnCancelled(true);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpawnPlacement(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getEntityType().getCategory() == net.minecraft.world.entity.MobCategory.MONSTER
                && event.getLevel() instanceof ServerLevel sl
                && nearZone(sl, event.getPos().getX() + 0.5, event.getPos().getZ() + 0.5)) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel level = event.getServer().overworld();
        OutpostData data = OutpostData.get(level);
        if (data.all().isEmpty()) {
            return;
        }
        int r = VectorgaConfig.SAFE_RADIUS.get();
        long time = level.getDayTime();
        boolean open = OutpostSchedule.isOpen(time, VectorgaConfig.OPEN_HOUR.get(), VectorgaConfig.CLOSE_HOUR.get());
        boolean warn = OutpostSchedule.inWarning(time, VectorgaConfig.CLOSE_HOUR.get(), VectorgaConfig.WARN_HOURS.get());
        long day = OutpostSchedule.day(time);
        for (Outpost o : data.all()) {
            if (!level.hasChunkAt(o.center())) {
                continue;
            }
            double cx = o.center().getX() + 0.5;
            double cz = o.center().getZ() + 0.5;
            AABB watch = new AABB(o.center()).inflate(r + WATCH_MARGIN, 64, r + WATCH_MARGIN);
            List<Mob> monsters = level.getEntitiesOfClass(Mob.class, watch,
                    m -> m instanceof Enemy && !(m instanceof TraderEntity) && SafeZone.inside(cx, cz, m.getX(), m.getZ(), r)
                            && !com.vectorga.siege.SiegeService.underSiege(level, o.id()));
            for (Mob m : monsters) {
                double[] out = SafeZone.pushOut(cx, cz, m.getX(), m.getZ(), r, 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(out[0]),
                        (int) Math.floor(out[1]));
                m.teleportTo(out[0], y, out[1]);
                m.getNavigation().stop();
            }
            for (ServerPlayer p : level.players()) {
                if (p.isSpectator() || !SafeZone.inside(cx, cz, p.getX(), p.getZ(), r)) {
                    continue;
                }
                if (!open && !p.isCreative()) {
                    p.teleportTo(level, o.exit().getX() + 0.5, o.exit().getY(), o.exit().getZ() + 0.5, p.getYRot(), p.getXRot());
                    p.displayClientMessage(Component.translatable("vectorga.puesto.cerro",
                            VectorgaConfig.OPEN_HOUR.get()), false);
                } else if (open && warn && data.lastWarnDay(o.id()) != day) {
                    title(p, Component.translatable("vectorga.puesto.cierra_pronto"));
                }
            }
            if (open && warn && data.lastWarnDay(o.id()) != day) {
                data.setLastWarnDay(o.id(), day);
            }
        }
    }

    private static void title(ServerPlayer p, Component text) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(text));
    }
}
