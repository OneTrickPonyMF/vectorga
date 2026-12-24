package com.vectorga.trade;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tacz.guns.api.TimelessAPI;
import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.OutpostSchedule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

/**
 * Planos de armas (TaCZ Blueprints) que vende el armero: {@code data/vectorga/planos/armero.json}. La selección cambia
 * en cada reposición y es distinta en cada puesto.
 */
public final class BlueprintOffers extends SimpleJsonResourceReloadListener {
    private static volatile int count = 3;
    private static volatile Map<String, BlueprintPick.Rule> rules = Map.of();

    public BlueprintOffers() {
        super(new Gson(), "planos");
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new BlueprintOffers());
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "armero"));
        Map<String, BlueprintPick.Rule> next = new HashMap<>();
        int n = 3;
        if (json != null && json.isJsonObject()) {
            JsonObject o = json.getAsJsonObject();
            n = o.has("ofertas") ? o.get("ofertas").getAsInt() : 3;
            if (o.has("tipos")) {
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("tipos").entrySet()) {
                    JsonObject t = e.getValue().getAsJsonObject();
                    next.put(e.getKey(), new BlueprintPick.Rule(t.get("precio").getAsInt(),
                            t.has("peso") ? t.get("peso").getAsInt() : 1));
                }
            }
        }
        count = Math.max(0, n);
        rules = Map.copyOf(next);
    }

    /** Las ofertas de planos de este puesto en el período actual (vacío sin TaCZ Blueprints). */
    public static List<TradeData.Offer> offers(ServerLevel level, Outpost o) {
        if (!ModList.get().isLoaded("taczblueprints") || count == 0) {
            return List.of();
        }
        List<BlueprintPick.Candidate> all = new ArrayList<>();
        try {
            TimelessAPI.getAllCommonGunIndex().forEach(e -> {
                String type = e.getValue().getType() == null ? "" : e.getValue().getType().toLowerCase(Locale.ROOT);
                all.add(new BlueprintPick.Candidate(e.getKey().getNamespace() + ":gun/" + e.getKey().getPath(), type));
            });
        } catch (RuntimeException e) {
            return List.of();
        }
        long period = OutpostSchedule.day(level.getDayTime()) / Math.max(1, VectorgaConfig.RESTOCK_DAYS.get());
        long seed = level.getSeed() ^ (o.id() * 0x9E3779B97F4A7C15L) ^ (period * 1000003L);
        List<TradeData.Offer> out = new ArrayList<>();
        for (BlueprintPick.Candidate c : BlueprintPick.pick(all, rules, count, seed)) {
            out.add(new TradeData.Offer("item", BlueprintPick.itemFor(c.type()), BlueprintPick.nbt(c.gunId()), 1,
                    BlueprintPick.rule(rules, c.type()).price(), 1));
        }
        return out;
    }

    /** Un plano de pistola o subfusil al azar (premio de encargos); vacío sin TaCZ Blueprints. */
    public static net.minecraft.world.item.ItemStack starter(long seed) {
        if (!ModList.get().isLoaded("taczblueprints")) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        List<BlueprintPick.Candidate> all = new ArrayList<>();
        TimelessAPI.getAllCommonGunIndex().forEach(e -> {
            String type = e.getValue().getType() == null ? "" : e.getValue().getType().toLowerCase(Locale.ROOT);
            if (type.equals("pistol") || type.equals("smg")) {
                all.add(new BlueprintPick.Candidate(e.getKey().getNamespace() + ":gun/" + e.getKey().getPath(), type));
            }
        });
        List<BlueprintPick.Candidate> c = BlueprintPick.pick(all, Map.of("default", new BlueprintPick.Rule(1, 1)), 1, seed);
        if (c.isEmpty()) {
            return net.minecraft.world.item.ItemStack.EMPTY;
        }
        return OfferStacks.stack(new TradeData.Offer("item", BlueprintPick.itemFor(c.get(0).type()),
                BlueprintPick.nbt(c.get(0).gunId()), 1, 1, 1));
    }
}
