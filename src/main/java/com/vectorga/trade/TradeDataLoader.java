package com.vectorga.trade;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.vectorga.VectorgaMod;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Lee {@code data/vectorga/comercio/<rol>.json} al cargar o recargar los datos del servidor. */
public final class TradeDataLoader extends SimpleJsonResourceReloadListener {
    private static volatile Map<TraderRole, TradeData> data = new EnumMap<>(TraderRole.class);

    public TradeDataLoader() {
        super(new Gson(), "comercio");
    }

    public static TradeData get(TraderRole role) {
        return data.getOrDefault(role, TradeData.EMPTY);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<TraderRole, TradeData> next = new EnumMap<>(TraderRole.class);
        for (TraderRole role : TraderRole.values()) {
            JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, role.id()));
            if (json != null && json.isJsonObject()) {
                try {
                    next.put(role, TradeData.parse(json.getAsJsonObject()));
                } catch (RuntimeException e) {
                    VectorgaMod.LOGGER.error("Vectorga: no pude leer comercio/{}.json: {}", role.id(), e.getMessage());
                }
            }
        }
        data = next;
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TradeDataLoader());
    }
}
