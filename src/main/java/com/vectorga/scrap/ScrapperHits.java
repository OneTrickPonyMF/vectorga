package com.vectorga.scrap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Golpear la mesa con el martillo: cada click cuenta como golpe entero (máximo uno cada medio segundo). El mod
 * original solo cuenta golpes con el ataque cargado, y si uno hace click seguido no avanza nunca.
 */
public final class ScrapperHits {
    private static final HitCooldown COOLDOWN = new HitCooldown(10);

    private ScrapperHits() {
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        // Solo del lado del servidor: si se cancela en el cliente, el golpe ni siquiera le llega al servidor.
        if (!(event.getLevel() instanceof ServerLevel level)
                || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || !ScrapperBridge.isHammer(event.getEntity().getMainHandItem())) {
            return;
        }
        BlockPos main = ScrapperBridge.mainPos(level.getBlockState(event.getPos()), event.getPos());
        if (main == null) {
            return;
        }
        event.setCanceled(true);
        if (COOLDOWN.tryHit(event.getEntity().getUUID(), level.getGameTime())) {
            net.minecraft.world.item.ItemStack in = ScrapperBridge.input(level, main);
            if (!in.isEmpty()) {
                com.vectorga.VectorgaMod.LOGGER.info("Vectorga: golpe de martillo en la mesa: {}",
                        ScrapperBridge.diagnose(in));
            }
            if (!in.isEmpty() && !ScrapperBridge.scrappable(in)) {
                com.vectorga.VectorgaMod.LOGGER.warn("Vectorga: la mesa no reconoce lo que tiene puesto: {}",
                        ScrapperBridge.diagnose(in));
            }
            ScrapperBridge.hit(level, main, event.getEntity());
        }
    }
}
