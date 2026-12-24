package com.vectorga.jobs;

import com.vectorga.trade.OfferStacks;
import com.vectorga.trade.TradeData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Texto de un encargo para la pantalla y el comando. */
public final class JobText {
    private JobText() {
    }

    public static Component describe(Job j, ServerPlayer p) {
        Component body = switch (j.type()) {
            case CONSEGUIR -> {
                TradeData.Offer req = JobService.request(j);
                ItemStack s = req == null ? ItemStack.EMPTY : OfferStacks.stack(req);
                yield Component.translatable("vectorga.encargos.conseguir", req == null ? 0 : req.count(),
                        s.isEmpty() ? Component.literal("?") : s.getHoverName());
            }
            case CAZAR -> Component.translatable("vectorga.encargos.cazar_" + j.target(), j.amount(), j.progress());
            case RECUPERAR -> where(JobHudLine.inSpores(j) ? "vectorga.encargos.recuperar_esporas"
                    : "vectorga.encargos.recuperar", j, p);
            case LIMPIAR -> where("vectorga.encargos.limpiar", j, p);
        };
        if (j.bonusItem() != null) {
            body = Component.empty().append(body).append(" ")
                    .append(Component.translatable("vectorga.encargos.extra_" + j.bonusItem()));
        }
        return body;
    }

    private static Component where(String key, Job j, ServerPlayer p) {
        int[] t = JobGuide.parse(j.target());
        if (t == null) {
            return Component.translatable(key + "_sin_destino");
        }
        double dx = t[0] + 0.5 - p.getX();
        double dz = t[2] + 0.5 - p.getZ();
        return Component.translatable(key, JobGuideMath.meters(dx, dz), JobGuideMath.cardinal(dx, dz));
    }
}
