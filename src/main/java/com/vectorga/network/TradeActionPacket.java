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

/** El jugador apretó Comprar ({@code buy}) o Vender en la fila {@code index}. */
public record TradeActionPacket(int outpostId, String role, boolean buy, int index) {
    public static void encode(TradeActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.outpostId);
        buf.writeUtf(msg.role);
        buf.writeBoolean(msg.buy);
        buf.writeVarInt(msg.index);
    }

    public static TradeActionPacket decode(FriendlyByteBuf buf) {
        return new TradeActionPacket(buf.readVarInt(), buf.readUtf(), buf.readBoolean(), buf.readVarInt());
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
        TradeMath.Result r = msg.buy ? TradeService.buy(p, o.get(), role, msg.index)
                : TradeService.sell(p, o.get(), role, msg.index);
        if (r != TradeMath.Result.OK) {
            p.displayClientMessage(Component.translatable("vectorga.comercio." + r.name().toLowerCase(Locale.ROOT)), true);
        }
        ModNetwork.send(p, TradeStatePacket.of(p, o.get(), role));
    }
}
