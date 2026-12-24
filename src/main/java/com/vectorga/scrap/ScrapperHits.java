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
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START
                || !ScrapperBridge.isHammer(event.getEntity().getMainHandItem())) {
            return;
        }
        BlockPos main = ScrapperBridge.mainPos(event.getLevel().getBlockState(event.getPos()), event.getPos());
        if (main == null) {
            return;
        }
        event.setCanceled(true);
        if (event.getLevel() instanceof ServerLevel level
                && COOLDOWN.tryHit(event.getEntity().getUUID(), level.getGameTime())) {
            ScrapperBridge.hit(level, main, event.getEntity());
        }
    }
}
