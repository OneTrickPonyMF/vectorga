package com.vectorga.client;

import com.vectorga.VectorgaMod;
import com.vectorga.network.ModNetwork;
import com.vectorga.network.ScrapperPlacePacket;
import com.vectorga.scrap.ScrapperBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Click derecho sobre la mesa de desguace con algo desguazable (armas incluidas) lo pone en la mesa, igual que la
 * tecla del mod. Va antes que TACZ, que de otro modo se come el click cuando tenés un arma en la mano.
 */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ScrapperClick {
    private ScrapperClick() {
    }

    /** Saca el cartel "Press [+] to place item" del mod; lo reemplaza {@link #onOverlay}. */
    public static void hideOriginalPrompt() {
        try {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(
                    Class.forName("com.keerdm.item_scrapper.client.ScrapperOverlayRenderer"));
        } catch (ClassNotFoundException | LinkageError | RuntimeException e) {
            // sin el mod no hay cartel
        }
    }

    @SubscribeEvent
    public static void onOverlay(net.minecraftforge.client.event.RenderGuiOverlayEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CROSSHAIR.id())
                || mc.player == null || mc.level == null || mc.screen != null
                || !(mc.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockPos main = ScrapperBridge.mainPos(mc.level.getBlockState(hit.getBlockPos()), hit.getBlockPos());
        if (main == null) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        String key;
        if (ScrapperBridge.isHammer(held)) {
            key = ScrapperBridge.input(mc.level, main).isEmpty() ? null : "vectorga.desguace.golpear";
        } else {
            key = ScrapperBridge.scrappable(held) ? "vectorga.desguace.poner" : null;
        }
        if (key == null) {
            return;
        }
        net.minecraft.network.chat.Component text = net.minecraft.network.chat.Component.translatable(key);
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        event.getGuiGraphics().drawString(mc.font, text, (w - mc.font.width(text)) / 2, h / 2 + 12, 0xFFFFFF, true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || mc.player == null
                || mc.level == null || mc.player.isShiftKeyDown()
                || !(mc.hitResult instanceof BlockHitResult hit)) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (ScrapperBridge.mainPos(mc.level.getBlockState(pos), pos) == null) {
            return;
        }
        ItemStack held = mc.player.getMainHandItem();
        if (ScrapperBridge.isHammer(held) || held.isEmpty()) {
            return;
        }
        if (!ScrapperBridge.scrappable(held)) {
            VectorgaMod.LOGGER.info("Vectorga: la mesa no acepta lo que tenés en la mano: {}",
                    ScrapperBridge.diagnose(held));
            return;
        }
        ModNetwork.CHANNEL.sendToServer(new ScrapperPlacePacket(pos));
        event.setSwingHand(true);
        event.setCanceled(true);
    }
}
