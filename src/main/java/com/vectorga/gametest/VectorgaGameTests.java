package com.vectorga.gametest;

import com.vectorga.VectorgaMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.vectorga.command.VectorgaCommand;
import com.vectorga.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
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

    @GameTest(template = T, batch = "cupones")
    public static void couponStacksTo64(GameTestHelper h) {
        h.assertTrue(new ItemStack(ModItems.CUPON.get()).getMaxStackSize() == 64, "el cupón no se apila de a 64");
        h.succeed();
    }

    @GameTest(template = T, batch = "cupones")
    public static void couponCommandGivesAmount(GameTestHelper h) {
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        int given = VectorgaCommand.giveCoupons(p, 100);
        int count = p.getInventory().countItem(ModItems.CUPON.get());
        p.getInventory().clearContent();
        h.assertTrue(given == 100, "entregó " + given);
        h.assertTrue(count == 100, "en el inventario hay " + count);
        h.succeed();
    }
}
