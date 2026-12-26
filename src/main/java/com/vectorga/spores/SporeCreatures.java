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

/**
 * Infectados que aparecen en las zonas de esporas: {@code data/vectorga/esporas/criaturas.json} (id, peso y
 * opcionalmente "desdeDia": el primer día de juego en que puede aparecer).
 */
public final class SporeCreatures extends SimpleJsonResourceReloadListener {
    public record Creature(ResourceLocation id, int weight, int fromDay) {
    }

    private static volatile List<Creature> raw = List.of();

    public SporeCreatures() {
        super(new Gson(), "esporas");
    }

    /** Las criaturas de mods instalados que ya pueden aparecer el día {@code day}. */
    public static List<WeightedPick.Entry<EntityType<?>>> get(long day) {
        List<WeightedPick.Entry<EntityType<?>>> out = new ArrayList<>();
        for (Creature c : available(raw, day)) {
            if (ForgeRegistries.ENTITY_TYPES.containsKey(c.id())) {
                out.add(new WeightedPick.Entry<>(ForgeRegistries.ENTITY_TYPES.getValue(c.id()), c.weight()));
            } else {
                VectorgaMod.LOGGER.debug("Vectorga: criatura de esporas {} no está instalada, se saltea", c.id());
            }
        }
        return out;
    }

    public static List<Creature> available(List<Creature> all, long day) {
        List<Creature> out = new ArrayList<>();
        for (Creature c : all) {
            if (day >= c.fromDay()) {
                out.add(c);
            }
        }
        return out;
    }

    public static List<Creature> parse(JsonObject json) {
        List<Creature> out = new ArrayList<>();
        if (json.has("criaturas")) {
            for (JsonElement e : json.getAsJsonArray("criaturas")) {
                JsonObject o = e.getAsJsonObject();
                ResourceLocation id = ResourceLocation.tryParse(o.get("id").getAsString());
                int weight = o.has("peso") ? o.get("peso").getAsInt() : 1;
                int from = o.has("desdeDia") ? o.get("desdeDia").getAsInt() : 0;
                if (id != null && weight > 0) {
                    out.add(new Creature(id, weight, from));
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
