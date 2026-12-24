package com.vectorga.client;

import com.vectorga.VectorgaMod;
import com.vectorga.jobs.JobGuideMath;
import com.vectorga.jobs.JobHudLine;
import com.vectorga.network.JobHudPacket;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Arriba a la derecha: los encargos aceptados del jugador con su avance o su rumbo. Se esconde con J. */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class JobHud {
    private static final int BG = 0x80000000;
    private static final int TEXT = 0xFFE8D8B0;
    private static final int DONE = 0xFF8BD17C;
    private static volatile List<JobHudPacket.Row> rows = List.of();
    static volatile boolean visible = true;

    private JobHud() {
    }

    public static void set(List<JobHudPacket.Row> list) {
        rows = List.copyOf(list);
    }

    /** Alto que ocupa el panel (para poner debajo el de esporas). */
    static int height() {
        List<JobHudPacket.Row> r = rows;
        return (!visible || r.isEmpty()) ? 0 : 6 + 14 * (r.size() + 1);
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "encargos", (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            List<JobHudPacket.Row> list = rows;
            if (mc.player == null || mc.options.hideGui || !visible || list.isEmpty()) {
                return;
            }
            Component[] right = new Component[list.size()];
            int labelW = mc.font.width(Component.translatable("vectorga.hud.titulo"));
            int rightW = 0;
            for (int i = 0; i < list.size(); i++) {
                JobHudPacket.Row r = list.get(i);
                if (JobHudLine.DONE.equals(r.progress())) {
                    right[i] = Component.translatable("vectorga.hud.cobrar");
                } else if (r.progress() != null) {
                    right[i] = Component.literal(r.progress());
                } else if (r.hasTarget()) {
                    double dx = r.x() + 0.5 - mc.player.getX();
                    double dz = r.z() + 0.5 - mc.player.getZ();
                    right[i] = Component.literal(JobGuideMath.meters(dx, dz) + " m " + JobGuideMath.cardinal(dx, dz));
                } else {
                    right[i] = Component.empty();
                }
                labelW = Math.max(labelW, mc.font.width(r.label()));
                rightW = Math.max(rightW, mc.font.width(right[i]));
            }
            int w = labelW + 12 + rightW;
            int x0 = HudConfig.left() ? 7 : width - w - 7;
            int y = HudConfig.top(height);
            g.fill(x0 - 3, y - 3, x0 + w + 3, y + 14 * (list.size() + 1) - 2, BG);
            g.drawString(mc.font, Component.translatable("vectorga.hud.titulo"), x0, y, TEXT, false);
            y += 14;
            for (int i = 0; i < list.size(); i++) {
                JobHudPacket.Row r = list.get(i);
                boolean done = JobHudLine.DONE.equals(r.progress());
                g.drawString(mc.font, r.label(), x0, y, done ? DONE : TEXT, false);
                g.drawString(mc.font, right[i], x0 + w - mc.font.width(right[i]), y, done ? DONE : TEXT, false);
                y += 14;
            }
        });
    }
}
