package com.vectorga.client;

import com.vectorga.VectorgaMod;
import com.vectorga.network.SporeStatusPacket;
import com.vectorga.registry.ModParticles;
import com.vectorga.spores.Masks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Velo verdoso, aviso y estado del filtro dentro de las esporas; partículas en el aire alrededor del jugador. */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SporeHud {
    private static final int VEIL_RGB = 0x6E7A3C;
    private static final int TEXT = 0xFFE8D8B0;
    private static final int WARN = 0xFFE07A5F;
    private static volatile SporeStatusPacket status = SporeStatusPacket.OUTSIDE;
    private static final float FOG_R = 0.30F;
    private static final float FOG_G = 0.40F;
    private static final float FOG_B = 0.18F;
    private static final float FOG_FAR = 24F;
    /** 0 = sin niebla de esporas, 1 = toda; sube y baja en un segundo. */
    private static float fogBlend;

    private SporeHud() {
    }

    public static void set(SporeStatusPacket s) {
        status = s;
    }

    @SubscribeEvent
    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerBelow(VanillaGuiOverlay.HOTBAR.id(), "esporas_velo", (gui, g, partial, width, height) -> {
            SporeStatusPacket s = status;
            if (!s.inZone() || s.secondsIn() <= 0 || Minecraft.getInstance().options.hideGui) {
                return;
            }
            float alpha = Math.min(0.6F, s.secondsIn() / (Math.max(1, s.warn()) * 1.5F));
            veil(g, width, height, alpha);
        });
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "esporas", (gui, g, partial, width, height) -> {
            Minecraft mc = Minecraft.getInstance();
            SporeStatusPacket s = status;
            if (!s.inZone() || mc.player == null || mc.options.hideGui) {
                return;
            }
            int y = HudConfig.top(height) + JobHud.height();
            if (s.hasMask() && s.filterSeconds() > 0) {
                Component line = Component.translatable("vectorga.esporas.filtro", Masks.clock(s.filterSeconds()),
                        s.spares());
                box(g, mc, line, width, y, s.filterSeconds() < 30 ? WARN : TEXT);
            } else if (s.hasMask() && s.secondsIn() > 0) {
                box(g, mc, Component.translatable("vectorga.esporas.sin_filtro"), width, y, WARN);
            } else if (s.secondsIn() > 0) {
                box(g, mc, Component.translatable("vectorga.esporas.aviso"), width, y, WARN);
            }
        });
    }

    private static void box(GuiGraphics g, Minecraft mc, Component line, int width, int y, int color) {
        int w = mc.font.width(line);
        int x0 = HudConfig.left() ? 7 : width - w - 7;
        g.fill(x0 - 3, y - 3, x0 + w + 3, y + 11, 0x80000000);
        g.drawString(mc.font, line, x0, y, color, false);
    }

    /** Bordes que se oscurecen hacia afuera, en capas. */
    private static void veil(GuiGraphics g, int w, int h, float alpha) {
        int steps = 12;
        int depth = Math.max(8, Math.min(w, h) / 5);
        int a = Math.max(1, (int) (alpha * 255 / steps * 2));
        int color = (a << 24) | VEIL_RGB;
        for (int i = 0; i < steps; i++) {
            int t = depth * (steps - i) / steps;
            g.fill(0, 0, w, t / 2, color);
            g.fill(0, h - t / 2, w, h, color);
            g.fill(0, 0, t, h, color);
            g.fill(w - t, 0, w, h, color);
        }
    }

    @Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Forge {
        private Forge() {
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.END || mc.player == null || mc.level == null || mc.isPaused()) {
                return;
            }
            float target = status.inZone() ? 1F : 0F;
            fogBlend += Math.signum(target - fogBlend) * Math.min(0.05F, Math.abs(target - fogBlend));
            if (!status.inZone()) {
                return;
            }
            RandomSource r = mc.player.getRandom();
            for (int i = 0; i < 6; i++) {
                double x = mc.player.getX() + (r.nextDouble() - 0.5) * 12;
                double y = mc.player.getY() + r.nextDouble() * 3;
                double z = mc.player.getZ() + (r.nextDouble() - 0.5) * 12;
                mc.level.addParticle(ModParticles.ESPORA.get(), x, y, z, 0, (r.nextDouble() - 0.5) * 0.004, 0);
            }
        }

        /** El aire de las esporas: niebla verde que se acerca a ~24 bloques (con o sin máscara). */
        @SubscribeEvent
        public static void onFogColor(net.minecraftforge.client.event.ViewportEvent.ComputeFogColor event) {
            float b = fogBlend;
            if (b <= 0F) {
                return;
            }
            event.setRed(lerp(event.getRed(), FOG_R, b));
            event.setGreen(lerp(event.getGreen(), FOG_G, b));
            event.setBlue(lerp(event.getBlue(), FOG_B, b));
        }

        @SubscribeEvent
        public static void onRenderFog(net.minecraftforge.client.event.ViewportEvent.RenderFog event) {
            float b = fogBlend;
            if (b <= 0F || event.getMode() != net.minecraft.client.renderer.FogRenderer.FogMode.FOG_TERRAIN) {
                return;
            }
            float far = Math.min(event.getFarPlaneDistance(), lerp(event.getFarPlaneDistance(), FOG_FAR, b));
            event.setFarPlaneDistance(far);
            event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), lerp(event.getNearPlaneDistance(), 0F, b)));
            event.setCanceled(true);
        }

        private static float lerp(float a, float c, float t) {
            return a + (c - a) * t;
        }

        @SubscribeEvent
        public static void onLogout(net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
            status = SporeStatusPacket.OUTSIDE;
            fogBlend = 0F;
        }

        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent event) {
            if (Masks.isMask(event.getItemStack()) && event.getItemStack().hasTag()
                    && event.getItemStack().getTag().contains(Masks.FILTER_KEY)) {
                List<Component> tip = event.getToolTip();
                tip.add(Component.translatable("vectorga.esporas.tooltip",
                        Masks.clock(Masks.filterSeconds(event.getItemStack()))).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
