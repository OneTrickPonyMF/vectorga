package com.vectorga.client;

import com.vectorga.VectorgaMod;
import com.vectorga.jobs.JobGuideMath;
import com.vectorga.network.JobTargetsPacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Arriba a la derecha: "Recuperar: 340 m al NE" por cada encargo aceptado con destino. */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class JobHud {
    private static volatile List<JobTargetsPacket.Target> targets = List.of();

    private JobHud() {
    }

    public static void set(List<JobTargetsPacket.Target> list) {
        targets = List.copyOf(list);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "encargos", (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || targets.isEmpty()) {
                return;
            }
            int y = 6;
            for (JobTargetsPacket.Target t : targets) {
                double dx = t.x() + 0.5 - mc.player.getX();
                double dz = t.z() + 0.5 - mc.player.getZ();
                Component line = Component.translatable("vectorga.encargos.guia_" + t.type().toLowerCase(),
                        JobGuideMath.meters(dx, dz), JobGuideMath.cardinal(dx, dz));
                int w = mc.font.width(line);
                g.fill(width - w - 10, y - 2, width - 4, y + 10, 0x80000000);
                g.drawString(mc.font, line, width - w - 7, y, 0xFFE8D8B0, false);
                y += 14;
            }
        });
    }
}
