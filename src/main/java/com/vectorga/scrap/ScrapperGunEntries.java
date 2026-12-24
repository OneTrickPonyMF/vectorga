package com.vectorga.scrap;

import com.google.gson.JsonObject;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Las armas de los paquetes que no trae el "Item Scrapper Pack - TACZ" (FAMAS y compañía) también se pueden
 * desguazar: después de cada carga de datos se les agrega una entrada que devuelve parte de su receta.
 */
public final class ScrapperGunEntries {
    static final String GUN_ITEM = "tacz:modern_kinetic_gun";

    private ScrapperGunEntries() {
    }

    @SubscribeEvent
    public static void onStarted(ServerStartedEvent event) {
        fill(event.getServer());
        pushIfLocal(event.getServer());
    }

    /** En una partida de un jugador la mesa lee la lista "del cliente" también al golpear: se la pasamos directo. */
    private static void pushIfLocal(MinecraftServer server) {
        if (ScrapperBridge.loaded() && !server.isDedicatedServer()) {
            server.execute(ScrapperBridge::pushToLocalClient);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onSync(OnDatapackSyncEvent event) {
        fill(event.getPlayerList().getServer());
        if (!ScrapperBridge.loaded()) {
            return;
        }
        pushIfLocal(event.getPlayerList().getServer());
        if (event.getPlayer() != null) {
            ScrapperBridge.sync(event.getPlayer());
        } else {
            for (ServerPlayer p : event.getPlayerList().getPlayers()) {
                ScrapperBridge.sync(p);
            }
        }
    }

    /** Agrega las entradas que falten; devuelve cuántas agregó. */
    public static int fill(MinecraftServer server) {
        if (!ScrapperBridge.loaded()) {
            return 0;
        }
        try {
            Map<String, String> recipes = recipeIds(server);
            List<String> ids = new ArrayList<>();
            TimelessAPI.getAllCommonGunIndex().forEach(e -> ids.add(e.getKey().toString()));
            List<JsonObject> add = new ArrayList<>();
            for (String g : ScrapperGuns.missing(ids, ScrapperBridge.nbtsFor(GUN_ITEM))) {
                add.add(ScrapperGuns.entry(g, recipes.get(g)));
            }
            int n = ScrapperBridge.add(GUN_ITEM, add);
            if (n > 0) {
                VectorgaMod.LOGGER.info("Vectorga: {} armas más se pueden desguazar", n);
            }
            return n;
        } catch (RuntimeException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude sumar armas a la mesa de desguace", e);
            return 0;
        }
    }

    /** Id del arma → id de su receta en la mesa de armero. */
    public static Map<String, String> recipeIds(MinecraftServer server) {
        Map<String, String> out = new HashMap<>();
        for (Recipe<?> r : server.getRecipeManager().getRecipes()) {
            if (r instanceof GunSmithTableRecipe g) {
                String gun = gunOf(g);
                if (gun != null) {
                    out.putIfAbsent(gun, g.getId().toString());
                }
            }
        }
        return out;
    }

    /** El arma que da la receta: por su resultado, o por el id ("tacz:gun/glock_17" → "tacz:glock_17"). */
    static String gunOf(GunSmithTableRecipe g) {
        try {
            g.init();
            ItemStack s = g.getOutput();
            IGun gun = s == null || s.isEmpty() ? null : IGun.getIGunOrNull(s);
            if (gun != null) {
                return gun.getGunId(s).toString();
            }
        } catch (RuntimeException e) {
            // sigue con el id
        }
        String path = g.getId().getPath();
        return path.startsWith("gun/") ? g.getId().getNamespace() + ":" + path.substring(4) : null;
    }
}
