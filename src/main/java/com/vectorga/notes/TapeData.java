package com.vectorga.notes;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.vectorga.VectorgaMod;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Casetes de {@code data/vectorga/casetes/casetes.json}; el audio va en sounds.json. */
public final class TapeData extends SimpleJsonResourceReloadListener {
    private static volatile List<Tape> tapes = List.of();

    public TapeData() {
        super(new Gson(), "casetes");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TapeData());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "casetes"));
        tapes = json != null && json.isJsonObject() ? List.copyOf(TapeList.parse(json.getAsJsonObject())) : List.of();
    }

    public static List<Tape> all() {
        return tapes;
    }

    public static Tape find(String id) {
        for (Tape t : tapes) {
            if (t.id().equals(id)) {
                return t;
            }
        }
        return null;
    }
}
