package com.vectorga.notes;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.vectorga.VectorgaMod;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Notas de {@code data/<ns>/notas/<historia>.json} y papelitos de {@code data/<ns>/notas/frases.json}. */
public final class NoteData extends SimpleJsonResourceReloadListener {
    private static volatile List<Note> notes = List.of();

    public NoteData() {
        super(new Gson(), "notas");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new NoteData());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        List<Note> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResourceLocation file : files.keySet().stream().sorted().toList()) {
            JsonElement json = files.get(file);
            if (!json.isJsonObject()) {
                continue;
            }
            List<Note> parsed = file.getPath().equals("frases")
                    ? NoteBook.parsePhrases(json.getAsJsonObject()) : NoteBook.parseStory(json.getAsJsonObject());
            for (Note n : parsed) {
                if (seen.add(n.id())) {
                    out.add(n);
                } else {
                    VectorgaMod.LOGGER.warn("Nota repetida '{}' en {}", n.id(), file);
                }
            }
        }
        notes = List.copyOf(out);
        VectorgaMod.LOGGER.info("Notas cargadas: {}", notes.size());
    }

    public static List<Note> all() {
        return notes;
    }

    public static Note find(String id) {
        for (Note n : notes) {
            if (n.id().equals(id)) {
                return n;
            }
        }
        return null;
    }
}
