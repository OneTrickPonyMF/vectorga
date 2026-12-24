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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.common.Tags;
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

    /** El resultado es un arma (TACZ arma el ItemStack en init; si falla, se mira el grupo de la receta). */
    static boolean isGun(GunSmithTableRecipe g) {
        try {
            g.init();
            ItemStack out = g.getOutput();
            if (out != null && !out.isEmpty()) {
                return IGun.getIGunOrNull(out) != null;
            }
        } catch (RuntimeException e) {
            // sigue con el grupo
        }
        ResourceLocation tab = g.getTab();
        String p = tab == null ? "" : tab.getPath();
        return List.of("pistol", "rifle", "sniper", "shotgun", "smg", "rpg", "mg").contains(p)
                || g.getId().getPath().startsWith("gun/");
    }

    private static ScrapMath.Metal metalOf(Ingredient ing) {
        ItemStack[] items = ing.getItems();
        if (items.length == 0) {
            return null;
        }
        ItemStack s = items[0];
        if (s.is(Tags.Items.NUGGETS)) {
            return ScrapMath.Metal.NUGGET;
        }
        if (s.is(Tags.Items.INGOTS) && !s.is(Tags.Items.INGOTS_NETHERITE)) {
            return ScrapMath.Metal.INGOT;
        }
        Item it = s.getItem();
        if (it == Items.IRON_BLOCK || it == Items.GOLD_BLOCK || it == Items.COPPER_BLOCK) {
            return ScrapMath.Metal.BLOCK;
        }
        return null;
    }

    private static boolean isRare(Ingredient ing) {
        ItemStack[] items = ing.getItems();
        return items.length > 0 && (items[0].is(Tags.Items.GEMS_DIAMOND) || items[0].is(Tags.Items.GEMS_EMERALD)
                || items[0].is(Tags.Items.INGOTS_NETHERITE));
    }
}
