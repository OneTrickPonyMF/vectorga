package com.vectorga.spores;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Infectados que aparecen en las zonas de esporas: {@code data/vectorga/esporas/criaturas.json} (id y peso). */
public final class SporeCreatures extends SimpleJsonResourceReloadListener {
    private static volatile List<WeightedPick.Entry<ResourceLocation>> raw = List.of();

    public SporeCreatures() {
        super(new Gson(), "esporas");
    }

    /** Solo las criaturas de mods instalados. */
    public static List<WeightedPick.Entry<EntityType<?>>> get() {
        List<WeightedPick.Entry<EntityType<?>>> out = new ArrayList<>();
        for (WeightedPick.Entry<ResourceLocation> e : raw) {
            if (ForgeRegistries.ENTITY_TYPES.containsKey(e.value())) {
                out.add(new WeightedPick.Entry<>(ForgeRegistries.ENTITY_TYPES.getValue(e.value()), e.weight()));
            } else {
                VectorgaMod.LOGGER.debug("Vectorga: criatura de esporas {} no está instalada, se saltea", e.value());
            }
        }
        return out;
    }

    static List<WeightedPick.Entry<ResourceLocation>> parse(JsonObject json) {
        List<WeightedPick.Entry<ResourceLocation>> out = new ArrayList<>();
        if (json.has("criaturas")) {
            for (JsonElement e : json.getAsJsonArray("criaturas")) {
                JsonObject o = e.getAsJsonObject();
                ResourceLocation id = ResourceLocation.tryParse(o.get("id").getAsString());
                int weight = o.has("peso") ? o.get("peso").getAsInt() : 1;
                if (id != null && weight > 0) {
                    out.add(new WeightedPick.Entry<>(id, weight));
                }
            }
        }
        return out;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "criaturas"));
        raw = json != null && json.isJsonObject() ? List.copyOf(parse(json.getAsJsonObject())) : List.of();
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SporeCreatures());
    }
}
