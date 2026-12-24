package com.vectorga.jobs;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vectorga.VectorgaMod;
import com.vectorga.trade.TradeData;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Pedidos de los encargos "Conseguir": {@code data/vectorga/encargos/conseguir.json}. */
public final class JobRequests extends SimpleJsonResourceReloadListener {
    private static volatile List<TradeData.Offer> requests = List.of();

    public JobRequests() {
        super(new Gson(), "encargos");
    }

    public static List<TradeData.Offer> get() {
        return requests;
    }

    /** Pedidos en el mismo formato que las ofertas de compra (sin precio ni tope). */
    static List<TradeData.Offer> parse(JsonObject json) {
        JsonObject wrapped = new JsonObject();
        JsonArray buys = new JsonArray();
        if (json.has("pedidos")) {
            for (JsonElement e : json.getAsJsonArray("pedidos")) {
                JsonObject o = e.getAsJsonObject().deepCopy();
                o.addProperty("precio", 1);
                o.addProperty("tope", 1);
                buys.add(o);
            }
        }
        wrapped.add("compra", buys);
        return TradeData.parse(wrapped).buys();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "conseguir"));
        List<TradeData.Offer> next = new ArrayList<>();
        if (json != null && json.isJsonObject()) {
            next.addAll(parse(json.getAsJsonObject()));
        }
        requests = List.copyOf(next);
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new JobRequests());
    }
}
