package com.vectorga.scrap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.google.gson.JsonObject;
import org.junit.Test;

public class ScrapperGunsTest {
    @Test
    public void entryUsesTheLootTableForTheGunSize() {
        JsonObject e = ScrapperGuns.entry("elitex:famas", "rifle");
        assertEquals("{GunId:\"elitex:famas\"}", e.get("requiredNbt").getAsString());
        JsonObject l = e.getAsJsonObject("lootable");
        assertFalse(l.get("autoGenerateFromRecipe").getAsBoolean());
        assertEquals("vectorga:desarme/arma_grande", l.get("lootTable").getAsString());
        assertEquals(3.0, e.get("requiredHits").getAsDouble(), 0);
        assertEquals(0.0, e.get("explosionChance").getAsDouble(), 0);
    }

    @Test
    public void lootDependsOnGunType() {
        assertEquals("vectorga:desarme/arma_chica", ScrapperGuns.lootFor("pistol"));
        assertEquals("vectorga:desarme/arma", ScrapperGuns.lootFor("smg"));
        assertEquals("vectorga:desarme/arma", ScrapperGuns.lootFor("shotgun"));
        assertEquals("vectorga:desarme/arma_grande", ScrapperGuns.lootFor("sniper"));
        assertEquals("vectorga:desarme/arma_grande", ScrapperGuns.lootFor("mg"));
        assertEquals("vectorga:desarme/arma", ScrapperGuns.lootFor(null));
        assertEquals("vectorga:desarme/arma", ScrapperGuns.lootFor("raro"));
    }

    @Test
    public void ourEntriesAreRecognized() {
        assertEquals(true, ScrapperGuns.isOurs("vectorga:desarme/arma_chica"));
        assertEquals(false, ScrapperGuns.isOurs("vectorga:desarme/metal"));
        assertEquals(false, ScrapperGuns.isOurs(null));
    }
}
