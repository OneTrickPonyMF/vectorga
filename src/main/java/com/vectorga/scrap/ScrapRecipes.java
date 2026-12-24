package com.vectorga.scrap;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.crafting.GunSmithTableIngredient;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import com.vectorga.VectorgaMod;
import com.vectorga.registry.ModItems;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Después de cargar las recetas, las de la mesa de armero de TACZ (de cualquier paquete de armas) pasan a pedir
 * chatarra en lugar de metal, y las armas piden además piezas de arma. Las recetas fijadas en
 * {@code data/vectorga/chatarra/recetas.json} se reemplazan tal cual (molotov, daga).
 */
public final class ScrapRecipes extends SimpleJsonResourceReloadListener {
    /** Una entrada de receta fijada: objeto o etiqueta y cantidad. */
    public record Input(ResourceLocation id, boolean tag, int count) {
    }

    private final RecipeManager recipes;
    /** Cuántas recetas se convirtieron en la última carga (para las pruebas). */
    public static volatile int lastChanged = -1;

    public ScrapRecipes(RecipeManager recipes) {
        super(new Gson(), "chatarra");
        this.recipes = recipes;
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ScrapRecipes(event.getServerResources().getRecipeManager()));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        JsonElement json = files.get(new ResourceLocation(VectorgaMod.MOD_ID, "recetas"));
        Map<ResourceLocation, List<Input>> fixed = json != null && json.isJsonObject()
                ? parseFixed(json.getAsJsonObject()) : Map.of();
        try {
            List<Recipe<?>> all = new ArrayList<>(recipes.getRecipes());
            int changed = 0;
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i) instanceof GunSmithTableRecipe g) {
                    GunSmithTableRecipe n = convert(g, fixed);
                    if (n != g) {
                        all.set(i, n);
                        changed++;
                    }
                }
            }
            if (changed > 0) {
                recipes.replaceRecipes(all);
            }
            lastChanged = changed;
            VectorgaMod.LOGGER.info("Vectorga: {} recetas de la mesa de armero pasan a usar chatarra", changed);
        } catch (RuntimeException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude convertir las recetas de TACZ a chatarra", e);
        }
    }

    /** {"recetas": {"lrtactical:throwable/molotov": [{"item": "vectorga:alcohol", "count": 1}, {"tag": "...", ...}]}} */
    public static Map<ResourceLocation, List<Input>> parseFixed(JsonObject json) {
        Map<ResourceLocation, List<Input>> out = new HashMap<>();
        if (!json.has("recetas")) {
            return out;
        }
        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("recetas").entrySet()) {
            List<Input> inputs = new ArrayList<>();
            for (JsonElement x : (JsonArray) e.getValue()) {
                JsonObject o = x.getAsJsonObject();
                boolean tag = o.has("tag");
                inputs.add(new Input(new ResourceLocation(o.get(tag ? "tag" : "item").getAsString()), tag,
                        o.has("count") ? o.get("count").getAsInt() : 1));
            }
            out.put(new ResourceLocation(e.getKey()), inputs);
        }
        return out;
    }

    /** La receta convertida, o la misma si no hay nada que cambiar. */
    public static GunSmithTableRecipe convert(GunSmithTableRecipe g, Map<ResourceLocation, List<Input>> fixed) {
        List<Input> fix = fixed.get(g.getId());
        if (fix != null) {
            List<GunSmithTableIngredient> in = new ArrayList<>();
            for (Input i : fix) {
                if (i.tag()) {
                    in.add(new GunSmithTableIngredient(Ingredient.of(TagKey.create(Registries.ITEM, i.id())), i.count()));
                } else if (ForgeRegistries.ITEMS.containsKey(i.id())) {
                    in.add(new GunSmithTableIngredient(Ingredient.of(ForgeRegistries.ITEMS.getValue(i.id())), i.count()));
                } else {
                    return g;
                }
            }
            return new GunSmithTableRecipe(g.getId(), g.getResult(), in);
        }
        int scrap = 0;
        int gems = 0;
        int total = 0;
        List<GunSmithTableIngredient> kept = new ArrayList<>();
        for (GunSmithTableIngredient in : g.getInputs()) {
            total += in.getCount();
            ScrapMath.Metal metal = metalOf(in.getIngredient());
            if (metal != null) {
                scrap += ScrapMath.scrapFor(metal, in.getCount());
            } else if (isRare(in.getIngredient())) {
                gems += in.getCount();
            } else {
                kept.add(in);
            }
        }
        boolean gun = isGun(g);
        int parts = gun ? Math.min(6, ScrapMath.partsForGun(total) + gems) : Math.min(3, gems);
        if (scrap == 0 && parts == 0) {
            return g;
        }
        List<GunSmithTableIngredient> in = new ArrayList<>();
        if (scrap > 0) {
            in.add(new GunSmithTableIngredient(Ingredient.of(ModItems.CHATARRA.get()), scrap));
        }
        if (parts > 0) {
            in.add(new GunSmithTableIngredient(Ingredient.of(ModItems.PIEZAS_ARMA.get()), parts));
        }
        in.addAll(kept);
        return new GunSmithTableRecipe(g.getId(), g.getResult(), in);
    }

    /**
     * El resultado es un arma. Nunca llamar a {@code init()} acá: TACZ arma el resultado una sola vez, más tarde,
     * cuando ya cargó las armas; si se llama antes queda vacío para siempre (la mesa no muestra ningún arma).
     */
    static boolean isGun(GunSmithTableRecipe g) {
        String type = rawType(g);
        if (type != null) {
            return type.equals("gun");
        }
        ItemStack out = g.getOutput();
        if (out != null && !out.isEmpty()) {
            return IGun.getIGunOrNull(out) != null;
        }
        ResourceLocation tab = g.getTab();
        String p = tab == null ? "" : tab.getPath();
        return List.of("pistol", "rifle", "sniper", "shotgun", "smg", "rpg", "mg").contains(p)
                || g.getId().getPath().startsWith("gun/");
    }

    /** El tipo del resultado todavía sin armar ("gun", "ammo", "attachment"), o null si ya se armó. */
    private static String rawType(GunSmithTableRecipe g) {
        try {
            java.lang.reflect.Field raw = g.getResult().getClass().getDeclaredField("raw");
            raw.setAccessible(true);
            Object r = raw.get(g.getResult());
            if (r == null) {
                return null;
            }
            java.lang.reflect.Field type = r.getClass().getDeclaredField("type");
            type.setAccessible(true);
            Object t = type.get(r);
            return t == null ? null : t.toString().toLowerCase(java.util.Locale.ROOT);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** {"tag": ...} o {"item": ...} de la entrada, sin resolver etiquetas; null si es otra cosa (varias opciones). */
    private static String[] keyOf(Ingredient ing) {
        JsonElement j = ing.toJson();
        if (j.isJsonArray() && j.getAsJsonArray().size() > 0) {
            j = j.getAsJsonArray().get(0);
        }
        if (!j.isJsonObject()) {
            return null;
        }
        JsonObject o = j.getAsJsonObject();
        if (o.has("tag")) {
            return new String[]{o.get("tag").getAsString(), "tag"};
        }
        return o.has("item") ? new String[]{o.get("item").getAsString(), "item"} : null;
    }

    private static ScrapMath.Metal metalOf(Ingredient ing) {
        String[] k = keyOf(ing);
        return k == null ? null : ScrapMath.metalOf(k[0], k[1].equals("tag"));
    }

    private static boolean isRare(Ingredient ing) {
        String[] k = keyOf(ing);
        return k != null && ScrapMath.isRare(k[0], k[1].equals("tag"));
    }
}
