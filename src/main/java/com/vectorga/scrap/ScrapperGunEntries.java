package com.vectorga.scrap;

import com.google.gson.JsonObject;
import com.tacz.guns.api.TimelessAPI;
import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Todas las armas de TACZ (las de cualquier paquete) se pueden desguazar y dan chatarra y piezas según su tamaño:
 * después de cada carga de datos se ponen nuestras entradas primero en la lista de la mesa.
 */
public final class ScrapperGunEntries {
    static final String GUN_ITEM = "tacz:modern_kinetic_gun";

    private ScrapperGunEntries() {
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        fill(event.getServer());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSync(OnDatapackSyncEvent event) {
        fill(event.getPlayerList().getServer());
        if (!ScrapperBridge.loaded() || !ScrapperBridge.sharedList()) {
            return;
        }
        if (event.getPlayer() != null) {
            ScrapperBridge.sync(event.getPlayer());
        } else {
            for (ServerPlayer p : event.getPlayerList().getPlayers()) {
                ScrapperBridge.sync(p);
            }
        }
    }

    /** Pone las entradas de todas las armas; devuelve cuántas. */
    public static int fill(MinecraftServer server) {
        if (!ScrapperBridge.loaded()) {
            return 0;
        }
        try {
            List<JsonObject> add = new ArrayList<>();
            TimelessAPI.getAllCommonGunIndex().forEach(e -> {
                String type = e.getValue().getType();
                add.add(ScrapperGuns.entry(e.getKey().toString(), type == null ? null : type.toLowerCase(Locale.ROOT)));
            });
            int n = ScrapperBridge.putFirst(GUN_ITEM, add);
            if (n > 0) {
                VectorgaMod.LOGGER.info("Vectorga: {} armas se pueden desguazar", n);
            }
            return n;
        } catch (RuntimeException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude sumar armas a la mesa de desguace", e);
            return 0;
        }
    }
}
