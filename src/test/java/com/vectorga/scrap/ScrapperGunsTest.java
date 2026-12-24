package com.vectorga.scrap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.Test;

public class ScrapperGunsTest {
    @Test
    public void entryWithRecipeReturnsPartOfTheRecipe() {
        JsonObject e = ScrapperGuns.entry("elitex:famas", "elitex:famas");
        assertEquals("{GunId:\"elitex:famas\"}", e.get("requiredNbt").getAsString());
        JsonObject l = e.getAsJsonObject("lootable");
        assertTrue(l.get("autoGenerateFromRecipe").getAsBoolean());
        assertEquals("elitex:famas", l.get("recipeId").getAsString());
        assertEquals(25.0, l.getAsJsonObject("returnAmount").get("min").getAsDouble(), 0);
        assertEquals(35.0, l.getAsJsonObject("returnAmount").get("max").getAsDouble(), 0);
        assertTrue(e.get("useDurabilityMultiplier").getAsBoolean());
        assertEquals(0.0, e.get("explosionChance").getAsDouble(), 0);
    }

    @Test
    public void entryWithoutRecipeUsesTheGunLootTable() {
        JsonObject l = ScrapperGuns.entry("x:gun", null).getAsJsonObject("lootable");
        assertFalse(l.get("autoGenerateFromRecipe").getAsBoolean());
        assertEquals("vectorga:desarme/arma", l.get("lootTable").getAsString());
    }

    @Test
    public void missingSkipsGunsThatAlreadyHaveAnEntry() {
        List<String> m = ScrapperGuns.missing(List.of("tacz:glock_17", "elitex:famas", "a:b"),
                List.of("{GunId:\"tacz:glock_17\"}", "{GunId: \"a:b\"}"));
        assertEquals(List.of("elitex:famas"), m);
    }

    @Test
    public void missingIsSortedAndEmptyWhenACatchAllExists() {
        assertEquals(List.of("a:z", "b:a"), ScrapperGuns.missing(List.of("b:a", "a:z"), List.of()));
        assertEquals(List.of(), ScrapperGuns.missing(List.of("b:a"), java.util.Arrays.asList("", null)));
    }
}
