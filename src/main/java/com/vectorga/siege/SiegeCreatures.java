package com.vectorga.siege;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.vectorga.VectorgaMod;
import com.vectorga.spores.SporeCreatures;
import com.vectorga.spores.WeightedPick;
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

/** Infectados de los ataques a puestos: {@code data/vectorga/asedio/criaturas.json} (mismo formato que esporas). */
public final class SiegeCreatures extends SimpleJsonResourceReloadListener {
    private static volatile List<SporeCreatures.Creature> raw = List.of();

    public SiegeCreatures() {
        super(new Gson(), "asedio");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new SiegeCreatures());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "criaturas"));
        raw = json != null && json.isJsonObject() ? SporeCreatures.parse(json.getAsJsonObject()) : List.of();
    }

    public static List<WeightedPick.Entry<EntityType<?>>> get(long day) {
        List<WeightedPick.Entry<EntityType<?>>> out = new ArrayList<>();
        for (SporeCreatures.Creature c : SporeCreatures.available(raw, day)) {
            if (ForgeRegistries.ENTITY_TYPES.containsKey(c.id())) {
                out.add(new WeightedPick.Entry<>(ForgeRegistries.ENTITY_TYPES.getValue(c.id()), c.weight()));
            }
        }
        return out;
    }
}
