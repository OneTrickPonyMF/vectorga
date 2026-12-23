package com.vectorga.gametest;

import com.vectorga.VectorgaMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class VectorgaGameTests {
    static final String T = "gametest/plataforma";

    @GameTest(template = T, batch = "base")
    public static void modLoaded(GameTestHelper h) {
        h.assertTrue(ModList.get().isLoaded("lostcities"), "falta Lost Cities");
        h.assertTrue(ModList.get().isLoaded("saqueadores"), "falta Saqueadores");
        h.succeed();
    }
}
