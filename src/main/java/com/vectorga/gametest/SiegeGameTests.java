package com.vectorga.gametest;

import com.vectorga.VectorgaMod;
import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.Variant;
import com.vectorga.registry.ModItems;
import com.vectorga.siege.SiegeData;
import com.vectorga.siege.SiegeService;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class SiegeGameTests {
    static final String T = VectorgaGameTests.T;

    private static int clear(GameTestHelper h, Outpost o) {
        int n = 0;
        for (Mob m : SiegeService.mobsNear(h.getLevel(), o.center())) {
            m.discard();
            n++;
        }
        return n;
    }

    @GameTest(template = T, batch = "asedio_gana", timeoutTicks = 400)
    public static void defendedOutpostRewardsDefenders(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            Outpost o = VectorgaGameTests.openOutpost(h, Variant.FEDRA);
            ServerPlayer p = VectorgaGameTests.realPlayer(h, VectorgaGameTests.inZone(o, 2, 2), false);
            boolean loaded = h.getLevel().isPositionEntityTicking(o.center());
            SiegeService.start(h.getLevel(), o);
            boolean blocked = SiegeService.blocksTrade(h.getLevel(), o.id());
            int[] waves = new int[3];
            for (int w = 0; w < 3; w++) {
                SiegeService.tick(h.getLevel());
                waves[w] = clear(h, o);
            }
            SiegeService.tick(h.getLevel());
            boolean over = SiegeData.get(h.getLevel()).active() == null;
            int coupons = VectorgaGameTests.count(p, ModItems.CUPON.get());
            boolean blockedAfter = SiegeService.blocksTrade(h.getLevel(), o.id());
            VectorgaGameTests.removePlayer(h, p);
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(blocked, "durante el ataque los comerciantes no deberían atender");
            h.assertTrue(waves[0] > 0 && waves[1] > 0 && waves[2] > 0,
                    "olas: " + waves[0] + ", " + waves[1] + ", " + waves[2] + " (chunk del centro cargado: "
                            + loaded + ")");
            h.assertTrue(over, "el ataque debería haber terminado");
            h.assertTrue(coupons == 6, "el defensor cobró " + coupons + " cupones");
            h.assertFalse(blockedAfter, "ganado el ataque, el puesto vuelve a atender");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "asedio_dano", timeoutTicks = 500)
    public static void siegeLiftsZoneProtectionAgainstMonsters(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            Outpost o = VectorgaGameTests.openOutpost(h, Variant.FEDRA);
            ServerPlayer p = VectorgaGameTests.realPlayer(h, VectorgaGameTests.inZone(o, 3, 0), false);
            ServerPlayer friend = VectorgaGameTests.realPlayer(h, VectorgaGameTests.inZone(o, 4, 0), false);
            // Un jugador recién entrado no recibe daño por 3 segundos: se espera a que se le pase.
            h.runAfterDelay(65, () -> siegeDamage(h, o, p, friend));
        });
    }

    private static void siegeDamage(GameTestHelper h, Outpost o, ServerPlayer p, ServerPlayer friend) {
        {
            net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
            net.minecraft.world.phys.Vec3 at = VectorgaGameTests.inZone(o, 5, 0);
            z.moveTo(at.x, at.y, at.z);
            h.getLevel().addFreshEntity(z);
            com.vectorga.entity.TraderEntity trader = h.getLevel().getEntitiesOfClass(com.vectorga.entity.TraderEntity.class,
                    new net.minecraft.world.phys.AABB(o.center()).inflate(40)).get(0);

            boolean zombieSafeBefore = !z.hurt(h.getLevel().damageSources().playerAttack(p), 2F);
            SiegeService.start(h.getLevel(), o);
            boolean zombieHit = z.hurt(h.getLevel().damageSources().playerAttack(p), 2F);
            boolean playerHit = p.hurt(h.getLevel().damageSources().mobAttack(z), 2F);
            boolean friendSafe = !friend.hurt(h.getLevel().damageSources().playerAttack(p), 2F);
            boolean traderSafe = !trader.hurt(h.getLevel().damageSources().mobAttack(z), 2F)
                    && !trader.hurt(h.getLevel().damageSources().playerAttack(p), 2F);
            SiegeService.end(h.getLevel(), SiegeData.get(h.getLevel()), null, false);

            z.discard();
            clear(h, o);
            VectorgaGameTests.removePlayer(h, p);
            VectorgaGameTests.removePlayer(h, friend);
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(zombieSafeBefore, "sin ataque, la zona segura protege");
            h.assertTrue(zombieHit, "durante el ataque se le tiene que poder pegar a los infectados");
            h.assertTrue(playerHit, "durante el ataque los infectados tienen que poder lastimar");
            h.assertTrue(friendSafe, "entre jugadores no hay daño ni durante el ataque");
            h.assertTrue(traderSafe, "los comerciantes no se lastiman");
            h.succeed();
        }
    }

    @GameTest(template = T, batch = "asedio_pierde", timeoutTicks = 400)
    public static void lostOutpostClosesForTheDay(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            Outpost o = VectorgaGameTests.openOutpost(h, Variant.LUCIERNAGAS);
            ServerPlayer p = VectorgaGameTests.realPlayer(h, VectorgaGameTests.inZone(o, 2, 2), false);
            SiegeService.start(h.getLevel(), o);
            SiegeData.get(h.getLevel()).active().secondsLeft = 1;
            SiegeService.tick(h.getLevel());
            boolean over = SiegeData.get(h.getLevel()).active() == null;
            boolean closed = SiegeService.blocksTrade(h.getLevel(), o.id());
            int coupons = VectorgaGameTests.count(p, ModItems.CUPON.get());
            clear(h, o);
            VectorgaGameTests.removePlayer(h, p);
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(over, "se acabó el tiempo: el ataque debería terminar");
            h.assertTrue(closed, "perdido el ataque, el puesto queda cerrado hoy");
            h.assertTrue(coupons == 0, "no debería cobrar: " + coupons);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "suministros")
    public static void airdropsBringPackLoot(GameTestHelper h) {
        for (String kind : new String[]{"weaponairdrop", "medicalairdrop", "smallairdrop", "largeairdrop"}) {
            java.util.List<net.minecraft.world.item.ItemStack> loot = VectorgaGameTests.roll(h,
                    new net.minecraft.resources.ResourceLocation("zombiekit", "chests/" + kind + "3"));
            h.assertTrue(!loot.isEmpty(), kind + " vino vacío");
            for (net.minecraft.world.item.ItemStack s : loot) {
                String id = String.valueOf(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(s.getItem()));
                h.assertFalse(id.contains("diamond") || id.contains("netherite") || id.contains("totem"),
                        kind + " trae " + id);
            }
        }
        h.succeed();
    }
}
