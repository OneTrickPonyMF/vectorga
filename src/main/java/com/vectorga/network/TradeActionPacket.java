package com.vectorga.network;

import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.OutpostData;
import com.vectorga.trade.TradeMath;
import com.vectorga.trade.TradeService;
import com.vectorga.trade.TraderRole;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

/**
 * El jugador apretó un botón: {@code action} es COMPRAR o VENDER (fila {@code index} de ofertas) o ACEPTAR, ENTREGAR o
 * COBRAR (encargo {@code index}).
 */
public record TradeActionPacket(int outpostId, String role, int action, int index) {
    public static final int COMPRAR = 0;
    public static final int VENDER = 1;
    public static final int ACEPTAR = 2;
    public static final int ENTREGAR = 3;
    public static final int COBRAR = 4;

    public static void encode(TradeActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.outpostId);
        buf.writeUtf(msg.role);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.index);
    }

    public static TradeActionPacket decode(FriendlyByteBuf buf) {
        return new TradeActionPacket(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(TradeActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer p = ctx.get().getSender();
        if (p == null) {
            return;
        }
        Optional<Outpost> o = OutpostData.get(p.serverLevel()).byId(msg.outpostId);
        if (o.isEmpty()) {
            return;
        }
        TraderRole role = TraderRole.byId(msg.role);
        if (msg.action == COMPRAR || msg.action == VENDER) {
            TradeMath.Result r = msg.action == COMPRAR ? TradeService.buy(p, o.get(), role, msg.index)
                    : TradeService.sell(p, o.get(), role, msg.index);
            if (r != TradeMath.Result.OK) {
                p.displayClientMessage(Component.translatable("vectorga.comercio." + r.name().toLowerCase(Locale.ROOT)), true);
            }
        } else {
            com.vectorga.jobs.JobService.Result r = switch (msg.action) {
                case ACEPTAR -> com.vectorga.jobs.JobService.accept(p, o.get(), msg.index);
                case ENTREGAR -> com.vectorga.jobs.JobService.deliver(p, o.get(), msg.index);
                default -> com.vectorga.jobs.JobService.claim(p, o.get(), msg.index);
            };
            p.displayClientMessage(Component.translatable("vectorga.encargos.r_" + r.name().toLowerCase(Locale.ROOT)), true);
        }
        ModNetwork.send(p, TradeStatePacket.of(p, o.get(), role));
    }
}
