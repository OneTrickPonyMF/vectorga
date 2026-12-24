package com.vectorga.jobs;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Equipos de FTB Teams, por reflexión (si el mod no está o falla, cada jugador es su propio equipo). */
public final class Teams {
    private static Boolean available;

    private Teams() {
    }

    private static Optional<Object> partyTeam(UUID player) {
        if (Boolean.FALSE.equals(available)) {
            return Optional.empty();
        }
        try {
            Class<?> api = Class.forName("dev.ftb.mods.ftbteams.api.FTBTeamsAPI");
            Object inst = api.getMethod("api").invoke(null);
            if (!(Boolean) inst.getClass().getMethod("isManagerLoaded").invoke(inst)) {
                return Optional.empty();
            }
            Object manager = inst.getClass().getMethod("getManager").invoke(inst);
            Optional<?> team = (Optional<?>) manager.getClass().getMethod("getTeamForPlayerID", UUID.class)
                    .invoke(manager, player);
            available = true;
            if (team.isPresent()) {
                Object t = team.get();
                Method party = t.getClass().getMethod("isPartyTeam");
                if ((Boolean) party.invoke(t)) {
                    return Optional.of(t);
                }
            }
            return Optional.empty();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            available = false;
            return Optional.empty();
        }
    }

    /** Clave del equipo del jugador (id del equipo de FTB Teams, o su UUID si no tiene). */
    public static String teamKey(ServerPlayer p) {
        Optional<Object> t = partyTeam(p.getUUID());
        if (t.isPresent()) {
            try {
                return "equipo:" + t.get().getClass().getMethod("getId").invoke(t.get());
            } catch (ReflectiveOperationException | RuntimeException e) {
                return p.getUUID().toString();
            }
        }
        return p.getUUID().toString();
    }

    /** Compañeros conectados (sin el jugador). */
    public static List<ServerPlayer> mates(ServerPlayer p) {
        List<ServerPlayer> out = new ArrayList<>();
        Optional<Object> t = partyTeam(p.getUUID());
        if (t.isEmpty()) {
            return out;
        }
        try {
            Collection<?> members = (Collection<?>) t.get().getClass().getMethod("getMembers").invoke(t.get());
            for (Object m : members) {
                if (m instanceof UUID id && !id.equals(p.getUUID())) {
                    ServerPlayer mate = p.server.getPlayerList().getPlayer(id);
                    if (mate != null) {
                        out.add(mate);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            return out;
        }
        return out;
    }
}
