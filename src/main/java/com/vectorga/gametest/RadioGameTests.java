package com.vectorga.gametest;

import com.vectorga.VectorgaMod;
import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.OutpostRadio;
import com.vectorga.outpost.Variant;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pruebas de la radio que revela el puesto más cercano. */
@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadioGameTests {
    static final String T = VectorgaGameTests.T;

    @GameTest(template = T, batch = "radio_elegir", timeoutTicks = 250)
    public static void radioPicksNearestOutpost(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            Outpost o = VectorgaGameTests.openOutpost(h, Variant.FEDRA);
            Optional<Outpost> picked = OutpostRadio.pick(h.getLevel(), o.center().offset(30, 0, 0));
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(picked.isPresent() && picked.get().id() == o.id(), "eligió " + picked.map(Outpost::id));
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "radio_revelar", timeoutTicks = 250)
    public static void radioRevealMarksPlayer(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            Outpost o = VectorgaGameTests.openOutpost(h, Variant.LUCIERNAGAS);
            ServerPlayer p = VectorgaGameTests.realPlayer(h, Vec3.atCenterOf(o.center().offset(20, 1, 0)), false);
            OutpostRadio.RadioData data = OutpostRadio.RadioData.get(h.getLevel());
            boolean before = data.isRevealed(p.getUUID());
            Optional<Outpost> shown = OutpostRadio.reveal(p);
            boolean after = data.isRevealed(p.getUUID());
            VectorgaGameTests.removePlayer(h, p);
            VectorgaGameTests.removeOutpost(h, o);
            h.assertFalse(before, "ya estaba revelado");
            h.assertTrue(shown.isPresent() && shown.get().id() == o.id(), "reveló " + shown.map(Outpost::id));
            h.assertTrue(after, "no quedó marcado como revelado");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "radio_permiso")
    public static void radioCommandNeedsPermission(GameTestHelper h) {
        ServerPlayer p = VectorgaGameTests.realPlayer(h, h.absoluteVec(new Vec3(1, 2, 1)), false);
        int r = h.getLevel().getServer().getCommands().performPrefixedCommand(
                p.createCommandSourceStack().withPermission(0).withSuppressedOutput(),
                "vectorga radio " + p.getGameProfile().getName());
        VectorgaGameTests.removePlayer(h, p);
        h.assertTrue(r == 0, "un jugador sin permiso pudo usar /vectorga radio");
        h.succeed();
    }
}
