package com.vectorga.trade;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

public class TradeDataTest {
    private static final String JSON = """
            {
              "vende":  [ { "item": "minecraft:bread", "cantidad": 2, "precio": 2, "stock": 16 },
                          { "municion_de": "tacz:glock_17", "cantidad": 15, "precio": 3, "stock": 10 },
                          { "arma": "tacz:glock_17", "precio": 40, "stock": 1 },
                          { "item": "tacz:attachment", "nbt": "{AttachmentId:\\"tacz:scope_1x\\"}", "cantidad": 1, "precio": 25, "stock": 2 },
                          { "item": "minecraft:apple", "precio": 0, "stock": 5 },
                          { "item": "minecraft:carrot", "precio": 2, "stock": 0 } ],
              "compra": [ { "item": "minecraft:rotten_flesh", "cantidad": 16, "precio": 1, "tope": 8 } ]
            }
            """;

    @Test
    public void parsesOffers() {
        TradeData d = TradeData.parse(JsonParser.parseString(JSON).getAsJsonObject());
        assertEquals(4, d.sells().size());
        assertEquals(1, d.buys().size());
        TradeData.Offer ammo = d.sells().get(1);
        assertEquals("municion_de", ammo.kind());
        assertEquals("tacz:glock_17", ammo.id());
        assertEquals(15, ammo.count());
        assertEquals(10, ammo.limit());
        TradeData.Offer gun = d.sells().get(2);
        assertEquals("arma", gun.kind());
        assertEquals(1, gun.count());
        assertNull(gun.nbt());
        assertEquals("{AttachmentId:\"tacz:scope_1x\"}", d.sells().get(3).nbt());
        assertEquals(8, d.buys().get(0).limit());
    }

    @Test
    public void emptyJsonGivesNoOffers() {
        TradeData d = TradeData.parse(new JsonObject());
        assertEquals(0, d.sells().size());
        assertEquals(0, d.buys().size());
    }
}
