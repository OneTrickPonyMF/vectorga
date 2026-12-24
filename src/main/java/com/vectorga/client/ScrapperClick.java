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
        if (ScrapperBridge.isHammer(held) || !ScrapperBridge.scrappable(held)) {
            return;
        }
        ModNetwork.CHANNEL.sendToServer(new ScrapperPlacePacket(pos));
        event.setSwingHand(true);
        event.setCanceled(true);
    }
}
