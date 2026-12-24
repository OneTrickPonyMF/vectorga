package com.vectorga.outpost;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.jobs.JobGuideMath;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * Al segundo día de juego de cada jugador, la radio le avisa una vez dónde queda el puesto de comercio más cercano
 * (mensaje en el chat y punto en el mapa de FTB Chunks, si está).
 */
public final class OutpostRadio {
    private static int ticks;

    private OutpostRadio() {
    }

    /** Día de la primera conexión, si ya se le reveló y el último día que se intentó, por jugador. */
    public static final class RadioData extends SavedData {
        private static final String NAME = "vectorga_radio";
        private final Map<UUID, Long> firstDay = new HashMap<>();
        private final Map<UUID, Long> lastTry = new HashMap<>();
        private final Set<UUID> revealed = new HashSet<>();

        public static RadioData get(ServerLevel any) {
            return any.getServer().overworld().getDataStorage().computeIfAbsent(RadioData::load, RadioData::new, NAME);
        }

        public long firstDay(UUID id, long today) {
            Long d = firstDay.get(id);
            if (d == null) {
                firstDay.put(id, today);
                setDirty();
                return today;
            }
            return d;
        }

        public boolean isRevealed(UUID id) {
            return revealed.contains(id);
        }

        public void markRevealed(UUID id) {
            if (revealed.add(id)) {
                setDirty();
            }
        }

        public long lastTry(UUID id) {
            return lastTry.getOrDefault(id, -1L);
        }

        public void setLastTry(UUID id, long day) {
            lastTry.put(id, day);
            setDirty();
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            ListTag list = new ListTag();
            firstDay.forEach((id, day) -> {
                CompoundTag t = new CompoundTag();
                t.putUUID("id", id);
                t.putLong("primerDia", day);
                t.putLong("intento", lastTry.getOrDefault(id, -1L));
                t.putBoolean("revelado", revealed.contains(id));
                list.add(t);
            });
            tag.put("jugadores", list);
            return tag;
        }

        public static RadioData load(CompoundTag tag) {
            RadioData d = new RadioData();
            for (Tag x : tag.getList("jugadores", Tag.TAG_COMPOUND)) {
                CompoundTag t = (CompoundTag) x;
                UUID id = t.getUUID("id");
                d.firstDay.put(id, t.getLong("primerDia"));
                d.lastTry.put(id, t.getLong("intento"));
                if (t.getBoolean("revelado")) {
                    d.revealed.add(id);
                }
            }
            return d;
        }
    }

    static long today(ServerLevel level) {
        return OutpostSchedule.day(level.getDayTime());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            ServerLevel level = p.serverLevel();
            RadioData.get(level).firstDay(p.getUUID(), today(level));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % 200 != 0 || !VectorgaConfig.OUTPOST_WORLDGEN.get()) {
            return;
        }
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            ServerLevel level = p.serverLevel();
            if (level.dimension() != Level.OVERWORLD) {
                continue;
            }
            RadioData data = RadioData.get(level);
            long today = today(level);
            if (RadioSchedule.due(data.firstDay(p.getUUID(), today), today, data.isRevealed(p.getUUID()),
                    data.lastTry(p.getUUID()))) {
                data.setLastTry(p.getUUID(), today);
                reveal(p);
            }
        }
    }

    /** El puesto más cercano que ya existe (a menos de 1,5 veces la distancia entre puestos), o uno nuevo de la grilla. */
    public static Optional<Outpost> pick(ServerLevel level, BlockPos pos) {
        double max = VectorgaConfig.OUTPOST_DISTANCE.get() * 1.5;
        Optional<Outpost> near = OutpostData.get(level).nearest(pos);
        if (near.isPresent() && near.get().center().distSqr(pos) <= max * max) {
            return near;
        }
        OutpostGrid grid = OutpostWorldgen.grid(level);
        int[] cell = grid.cellOf(pos.getX() >> 4, pos.getZ() >> 4);
        for (int[] c : RadioSchedule.cellsByDistance(cell[0], cell[1])) {
            Optional<Outpost> o = OutpostWorldgen.tryPlaceCell(level, c[0], c[1]);
            if (o.isPresent()) {
                return o;
            }
        }
        return near;
    }

    /** Avisa por radio y marca el puesto en el mapa. Vacío si no hay ningún puesto posible cerca. */
    public static Optional<Outpost> reveal(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Optional<Outpost> found = pick(level, p.blockPosition());
        if (found.isEmpty()) {
            return found;
        }
        Outpost o = found.get();
        double dx = o.center().getX() + 0.5 - p.getX();
        double dz = o.center().getZ() + 0.5 - p.getZ();
        Component who = Component.translatable("vectorga.radio." + o.variant().id());
        p.sendSystemMessage(Component.translatable("vectorga.radio.puesto", who, JobGuideMath.meters(dx, dz),
                JobGuideMath.cardinal(dx, dz), VectorgaConfig.OPEN_HOUR.get(), VectorgaConfig.CLOSE_HOUR.get())
                .withStyle(ChatFormatting.GOLD));
        if (ModList.get().isLoaded("ftbchunks")) {
            String name = Component.translatable("vectorga.radio.waypoint." + o.variant().id()).getString();
            String color = o.variant() == Variant.FEDRA ? "aqua" : "yellow";
            BlockPos c = o.center();
            String cmd = "ftbchunks waypoint add \"" + name.replace("\"", "") + "\" " + c.getX() + " " + (c.getY() + 1)
                    + " " + c.getZ() + " " + color;
            try {
                level.getServer().getCommands().performPrefixedCommand(
                        p.createCommandSourceStack().withPermission(2).withSuppressedOutput(), cmd);
            } catch (RuntimeException e) {
                VectorgaMod.LOGGER.warn("Vectorga: no pude marcar el puesto en el mapa de FTB Chunks", e);
            }
        }
        RadioData.get(level).markRevealed(p.getUUID());
        return found;
    }
}
