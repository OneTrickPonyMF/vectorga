package com.vectorga.gametest;

import com.tacz.guns.crafting.GunSmithTableIngredient;
import com.tacz.guns.crafting.GunSmithTableRecipe;
import com.vectorga.VectorgaMod;
import com.vectorga.registry.ModItems;
import com.vectorga.scrap.ScrapRecipes;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pruebas de las recetas con chatarra. */
@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class ScrapGameTests {
    static final String T = VectorgaGameTests.T;

    static int count(List<GunSmithTableIngredient> in, Item item) {
        int n = 0;
        for (GunSmithTableIngredient i : in) {
            if (i.getIngredient().test(new net.minecraft.world.item.ItemStack(item))) {
                n += i.getCount();
            }
        }
        return n;
    }

    static GunSmithTableRecipe recipe(GameTestHelper h, String id) {
        Optional<? extends Recipe<?>> r = h.getLevel().getRecipeManager().byKey(new ResourceLocation(id));
        h.assertTrue(r.isPresent() && r.get() instanceof GunSmithTableRecipe, "no está la receta " + id);
        return (GunSmithTableRecipe) r.get();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void taczAmmoUsesScrap(GameTestHelper h) {
        GunSmithTableRecipe r = recipe(h, "tacz:ammo/45acp");
        int scrap = count(r.getInputs(), ModItems.CHATARRA.get());
        int copper = count(r.getInputs(), Items.COPPER_INGOT);
        int powder = count(r.getInputs(), Items.GUNPOWDER);
        StringBuilder in = new StringBuilder();
        for (GunSmithTableIngredient i : r.getInputs()) {
            in.append(java.util.Arrays.stream(i.getIngredient().getItems()).map(x -> x.getItem().toString()).toList())
                    .append('x').append(i.getCount()).append(' ');
        }
        h.assertTrue(scrap == 5, "chatarra " + scrap + " entradas " + in + " convertidas " + ScrapRecipes.lastChanged);
        h.assertTrue(copper == 0, "sigue pidiendo cobre: " + copper);
        h.assertTrue(powder == 2, "pólvora " + powder);
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void taczGunNeedsParts(GameTestHelper h) {
        GunSmithTableRecipe r = recipe(h, "tacz:gun/glock_17");
        int parts = count(r.getInputs(), ModItems.PIEZAS_ARMA.get());
        h.assertTrue(parts >= 2 && parts <= 6, "piezas " + parts);
        h.assertTrue(count(r.getInputs(), Items.IRON_INGOT) == 0, "sigue pidiendo hierro");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void fixedRecipeReplacesInputs(GameTestHelper h) {
        GunSmithTableRecipe base = recipe(h, "tacz:ammo/45acp");
        GunSmithTableRecipe fake = new GunSmithTableRecipe(new ResourceLocation("lrtactical", "throwable/molotov"),
                base.getResult(), List.of(new GunSmithTableIngredient(Ingredient.of(Items.BLAZE_POWDER), 3)));
        Map<ResourceLocation, List<ScrapRecipes.Input>> fixed = ScrapRecipes.parseFixed(com.google.gson.JsonParser
                .parseString("{\"recetas\":{\"lrtactical:throwable/molotov\":[{\"item\":\"vectorga:alcohol\",\"count\":1},"
                        + "{\"item\":\"vectorga:tela\"},{\"item\":\"minecraft:glass_bottle\"}]}}").getAsJsonObject());
        GunSmithTableRecipe out = ScrapRecipes.convert(fake, fixed);
        h.assertTrue(count(out.getInputs(), ModItems.ALCOHOL.get()) == 1, "alcohol");
        h.assertTrue(count(out.getInputs(), ModItems.TELA.get()) == 1, "tela");
        h.assertTrue(count(out.getInputs(), Items.GLASS_BOTTLE) == 1, "botella");
        h.assertTrue(count(out.getInputs(), Items.BLAZE_POWDER) == 0, "quedó el polvo de blaze");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void filterUsesScrap(GameTestHelper h) {
        Optional<? extends Recipe<?>> r = h.getLevel().getRecipeManager().byKey(new ResourceLocation("vectorga", "filtro"));
        h.assertTrue(r.isPresent(), "no está la receta del filtro");
        boolean scrap = r.get().getIngredients().stream()
                .anyMatch(i -> i.test(new net.minecraft.world.item.ItemStack(ModItems.CHATARRA.get())));
        h.assertTrue(scrap, "el filtro no pide chatarra");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_datos")
    public static void scrapTablesLoad(GameTestHelper h) {
        for (String t : List.of("metal", "electro")) {
            boolean scrap = VectorgaGameTests.roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "desarme/" + t)).stream()
                    .anyMatch(s -> s.is(ModItems.CHATARRA.get()));
            h.assertTrue(scrap, "desarme/" + t + " no dio chatarra");
        }
        boolean cloth = VectorgaGameTests.roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "desarme/tela")).stream()
                .anyMatch(s -> s.is(ModItems.TELA.get()));
        h.assertTrue(cloth, "desarme/tela no dio tela");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_datos")
    public static void tradeBuysScrap(GameTestHelper h) {
        com.vectorga.trade.TradeData general = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.GENERAL);
        boolean buys = general.buys().stream().anyMatch(o -> "vectorga:chatarra".equals(o.id()));
        h.assertTrue(buys, "el general no compra chatarra");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_datos")
    public static void gunpowderCanBeFoundAndBought(GameTestHelper h) {
        boolean found = false;
        for (int i = 0; i < 20 && !found; i++) {
            found = VectorgaGameTests.roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/armeria")).stream()
                    .anyMatch(s -> s.is(Items.GUNPOWDER));
        }
        h.assertTrue(found, "la armería no dio pólvora en 20 tiradas");
        boolean ammoScrap = VectorgaGameTests.roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "desarme/municion"))
                .stream().anyMatch(s -> s.is(Items.GUNPOWDER));
        h.assertTrue(ammoScrap, "desarmar munición no dio pólvora");
        com.vectorga.trade.TradeData armero = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.ARMERO);
        h.assertTrue(armero.sells().stream().anyMatch(o -> "minecraft:gunpowder".equals(o.id())), "el armero no vende pólvora");
        h.succeed();
    }

    @GameTest(template = T, batch = "planos", timeoutTicks = 250)
    public static void armeroKeepsFixedOffersWithoutBlueprintMod(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = VectorgaGameTests.openOutpost(h, com.vectorga.outpost.Variant.FEDRA);
            List<com.vectorga.trade.TradeData.Offer> all = com.vectorga.trade.TradeService.sellsFor(h.getLevel(), o,
                    com.vectorga.trade.TraderRole.ARMERO);
            int fixed = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.ARMERO).sells().size();
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(all.size() == fixed, "sin TaCZ Blueprints el armero tiene " + all.size() + " ofertas, esperaba " + fixed);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "desguace")
    public static void gunScrapLootGivesScrapAndParts(GameTestHelper h) {
        for (String t : new String[]{"arma_chica", "arma", "arma_grande"}) {
            java.util.List<net.minecraft.world.item.ItemStack> loot = VectorgaGameTests.roll(h,
                    new net.minecraft.resources.ResourceLocation("vectorga", "desarme/" + t));
            h.assertTrue(loot.stream().filter(x -> x.is(ModItems.CHATARRA.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum() >= 1, t + ": sin chatarra " + loot);
            h.assertTrue(loot.stream().filter(x -> x.is(ModItems.PIEZAS_ARMA.get())).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum() >= 1, t + ": sin piezas " + loot);
        }
        h.assertTrue(com.vectorga.scrap.ScrapperGunEntries.fill(h.getLevel().getServer()) == 0,
                "sin Item Scrapper no debería agregar nada");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void convertedGunRecipeStillMakesTheGun(GameTestHelper h) {
        GunSmithTableRecipe r = recipe(h, "tacz:gun/glock_17");
        net.minecraft.world.item.ItemStack out = r.getOutput();
        com.tacz.guns.api.item.IGun gun = out == null ? null : com.tacz.guns.api.item.IGun.getIGunOrNull(out);
        h.assertTrue(gun != null, "la receta de la Glock ya no da un arma: " + out);
        h.assertTrue("tacz:glock_17".equals(gun.getGunId(out).toString()), "da otra arma: " + gun.getGunId(out));
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_recetas")
    public static void noGunSmithRecipeGivesAir(GameTestHelper h) {
        java.util.List<String> empty = new java.util.ArrayList<>();
        int total = 0;
        for (Recipe<?> r : h.getLevel().getRecipeManager().getRecipes()) {
            if (r instanceof GunSmithTableRecipe g) {
                total++;
                net.minecraft.world.item.ItemStack out = g.getOutput();
                if (out == null || out.isEmpty()) {
                    empty.add(g.getId().toString());
                }
            }
        }
        h.assertTrue(total > 50, "pocas recetas de la mesa de armas: " + total);
        h.assertTrue(empty.isEmpty(), empty.size() + " de " + total + " recetas dan aire, por ejemplo "
                + empty.subList(0, Math.min(5, empty.size())));
        h.succeed();
    }
}
