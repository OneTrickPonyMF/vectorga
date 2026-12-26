package com.vectorga.siege;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.OutpostData;
import com.vectorga.outpost.OutpostSchedule;
import com.vectorga.registry.ModItems;
import com.vectorga.spores.WeightedPick;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/** Ataques de infectados a los puestos: arranque, olas, barra, resultado y recompensa. */
public final class SiegeService {
    public static final String TAG = "vectorga_asedio";
    /** Hasta dónde se ve la barra y se cuenta como defensor (bloques desde el centro). */
    static final int NEAR = 160;
    static final int HELP = 64;
    private static ServerBossEvent bar;
    private static final Random RANDOM = new Random();

    private SiegeService() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel level = event.getServer().overworld();
        SiegeData data = SiegeData.get(level);
        if (data.active() != null) {
            step(level, data);
        } else if (VectorgaConfig.SIEGE_ON.get()
                && !(level.getServer() instanceof net.minecraft.gametest.framework.GameTestServer)) {
            maybeStart(level, data);
        }
    }

    /** Un segundo del ataque en curso (las pruebas lo llaman directo). */
    public static void tick(ServerLevel level) {
        SiegeData data = SiegeData.get(level);
        if (data.active() != null) {
            step(level, data);
        }
    }

    /** Los infectados del ataque cerca del puesto. */
    public static List<Mob> mobsNear(ServerLevel level, BlockPos center) {
        return siegeMobs(level, center);
    }

    /** El puesto está bajo ataque o quedó cerrado por perder uno hoy: los comerciantes no atienden. */
    public static boolean blocksTrade(ServerLevel level, int outpostId) {
        SiegeData d = SiegeData.get(level);
        return (d.active() != null && d.active().outpostId == outpostId)
                || SiegeRules.closedAfterLoss(d.lostDay(outpostId), OutpostSchedule.day(level.getDayTime()));
    }

    public static boolean underSiege(ServerLevel level, int outpostId) {
        SiegeData.Active a = SiegeData.get(level).active();
        return a != null && a.outpostId == outpostId;
    }

    static void maybeStart(ServerLevel level, SiegeData data) {
        long time = level.getDayTime();
        long day = OutpostSchedule.day(time);
        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (!SiegeRules.shouldStart(day, data.lastDay(), VectorgaConfig.SIEGE_EVERY_DAYS.get(),
                OutpostSchedule.hour(time), VectorgaConfig.SIEGE_HOUR.get(), players.size(),
                VectorgaConfig.SIEGE_MIN_PLAYERS.get())) {
            return;
        }
        ServerPlayer who = players.get(RANDOM.nextInt(players.size()));
        Optional<Outpost> o = OutpostData.get(level).nearest(who.blockPosition());
        int reach = VectorgaConfig.SIEGE_REACH.get();
        if (o.isEmpty() || o.get().center().distSqr(who.blockPosition()) > (double) reach * reach) {
            data.markTried(day);
            return;
        }
        start(level, o.get());
    }

    /** Empieza un ataque a ese puesto (también lo usa el comando). */
    public static void start(ServerLevel level, Outpost o) {
        SiegeData data = SiegeData.get(level);
        data.start(o.id(), OutpostSchedule.day(level.getDayTime()), VectorgaConfig.SIEGE_MINUTES.get() * 60);
        Component who = Component.translatable("vectorga.radio." + o.variant().id());
        BlockPos c = o.center();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vectorga.asedio.empieza",
                who, c.getX(), c.getZ()).withStyle(ChatFormatting.RED), false);
        if (ModList.get().isLoaded("ftbchunks")) {
            String name = Component.translatable("vectorga.asedio.waypoint").getString().replace("\"", "");
            for (ServerPlayer p : level.players()) {
                try {
                    level.getServer().getCommands().performPrefixedCommand(
                            p.createCommandSourceStack().withPermission(2).withSuppressedOutput(),
                            "ftbchunks waypoint add \"" + name + "\" " + c.getX() + " " + (c.getY() + 1) + " "
                                    + c.getZ() + " red");
                } catch (RuntimeException e) {
                    VectorgaMod.LOGGER.warn("Vectorga: no pude marcar el ataque en el mapa", e);
                }
            }
        }
        VectorgaMod.LOGGER.info("Vectorga: empieza el ataque al puesto {} en {}", o.id(), c);
    }

    static void step(ServerLevel level, SiegeData data) {
        SiegeData.Active a = data.active();
        Optional<Outpost> found = OutpostData.get(level).byId(a.outpostId);
        if (found.isEmpty()) {
            end(level, data, null, false);
            return;
        }
        Outpost o = found.get();
        BlockPos c = o.center();
        a.secondsLeft--;
        a.secondsSinceWave++;
        boolean someoneNear = false;
        for (ServerPlayer p : level.players()) {
            if (!p.isSpectator() && p.distanceToSqr(c.getX() + 0.5, p.getY(), c.getZ() + 0.5) <= HELP * HELP) {
                a.participants.add(p.getUUID());
                someoneNear = true;
            }
        }
        List<Mob> alive = level.hasChunkAt(c) ? siegeMobs(level, c) : List.of();
        if (level.hasChunkAt(c) && a.wavesSent < SiegeRules.WAVES
                && (a.wavesSent == 0 || SiegeRules.nextWave(alive.size(), a.secondsSinceWave))) {
            a.wavesSent++;
            a.secondsSinceWave = 0;
            int n = SiegeRules.waveSize((int) level.players().stream().filter(p -> !p.isSpectator()).count(), a.wavesSent);
            spawnWave(level, o, n);
            alive = siegeMobs(level, c);
        }
        for (Mob m : alive) {
            if (m.getTarget() == null && m.getNavigation().isDone()) {
                m.getNavigation().moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, 1.0);
            }
        }
        updateBar(level, a, c, alive.size());
        SiegeRules.Outcome out = SiegeRules.outcome(a.wavesSent, SiegeRules.WAVES, alive.size(), a.secondsLeft);
        if (out == SiegeRules.Outcome.WON && !someoneNear) {
            out = a.secondsLeft <= 0 ? SiegeRules.Outcome.LOST : SiegeRules.Outcome.ONGOING;
        }
        if (out != SiegeRules.Outcome.ONGOING) {
            end(level, data, o, out == SiegeRules.Outcome.WON);
        }
        data.setDirty();
    }

    /** Termina el ataque en curso; {@code won} reparte la recompensa, si no el puesto queda cerrado hoy. */
    public static void end(ServerLevel level, SiegeData data, Outpost o, boolean won) {
        long day = OutpostSchedule.day(level.getDayTime());
        if (o != null && won) {
            int reward = VectorgaConfig.SIEGE_REWARD.get();
            for (UUID id : data.active().participants) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(id);
                if (p != null && reward > 0) {
                    ItemStack coupons = new ItemStack(ModItems.CUPON.get(), reward);
                    if (!p.getInventory().add(coupons)) {
                        p.drop(coupons, false);
                    }
                }
            }
            OutpostData od = OutpostData.get(level);
            od.stock(o.id()).restockNow(day);
            od.setDirty();
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vectorga.asedio.ganado",
                    reward).withStyle(ChatFormatting.GREEN), false);
        } else if (o != null) {
            level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("vectorga.asedio.perdido")
                    .withStyle(ChatFormatting.DARK_RED), false);
        }
        data.finish(o != null && !won, day);
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
    }

    static List<Mob> siegeMobs(ServerLevel level, BlockPos c) {
        return level.getEntitiesOfClass(Mob.class, new AABB(c).inflate(NEAR, 96, NEAR),
                m -> m.isAlive() && m.getTags().contains(TAG));
    }

    static void spawnWave(ServerLevel level, Outpost o, int count) {
        List<WeightedPick.Entry<EntityType<?>>> creatures = SiegeCreatures.get(OutpostSchedule.day(level.getDayTime()));
        if (creatures.isEmpty()) {
            return;
        }
        int r = VectorgaConfig.SAFE_RADIUS.get();
        BlockPos c = o.center();
        double side = RANDOM.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            for (int tries = 0; tries < 8; tries++) {
                double ang = side + (RANDOM.nextDouble() - 0.5) * Math.PI;
                double dist = r + 6 + RANDOM.nextDouble() * 12;
                int x = c.getX() + (int) Math.round(Math.cos(ang) * dist);
                int z = c.getZ() + (int) Math.round(Math.sin(ang) * dist);
                if (!level.hasChunkAt(new BlockPos(x, c.getY(), z))) {
                    continue;
                }
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos at = new BlockPos(x, y, z);
                BlockPos below = at.below();
                if (!level.getFluidState(below).isEmpty() || !level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
                    continue;
                }
                EntityType<?> type = WeightedPick.pick(creatures, RANDOM);
                Entity e = type == null ? null : type.create(level);
                if (!(e instanceof Mob mob)) {
                    if (e != null) {
                        e.discard();
                    }
                    continue;
                }
                mob.moveTo(x + 0.5, y, z + 0.5, RANDOM.nextFloat() * 360F, 0F);
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null, null);
                mob.addTag(TAG);
                mob.setPersistenceRequired();
                level.addFreshEntityWithPassengers(mob);
                break;
            }
        }
    }

    static void updateBar(ServerLevel level, SiegeData.Active a, BlockPos c, int alive) {
        if (bar == null) {
            bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        }
        int total = VectorgaConfig.SIEGE_MINUTES.get() * 60;
        bar.setName(Component.translatable("vectorga.asedio.barra", Math.max(1, a.wavesSent), SiegeRules.WAVES, alive,
                a.secondsLeft / 60, String.format("%02d", Math.max(0, a.secondsLeft) % 60)));
        bar.setProgress(Math.max(0F, Math.min(1F, a.secondsLeft / (float) total)));
        for (ServerPlayer p : level.players()) {
            boolean near = p.distanceToSqr(c.getX() + 0.5, p.getY(), c.getZ() + 0.5) <= NEAR * NEAR;
            if (near && !bar.getPlayers().contains(p)) {
                bar.addPlayer(p);
            } else if (!near && bar.getPlayers().contains(p)) {
                bar.removePlayer(p);
            }
        }
    }
}
