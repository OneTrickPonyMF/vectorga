package com.vectorga.network;

import com.vectorga.outpost.Outpost;
import com.vectorga.trade.CouponWallet;
import com.vectorga.trade.OfferStacks;
import com.vectorga.trade.TradeData;
import com.vectorga.trade.TradeDataLoader;
import com.vectorga.trade.TradeService;
import com.vectorga.trade.TraderRole;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

/** Lo que muestra la pantalla de comercio: cupones del jugador y las ofertas con lo que queda de cada una. */
public record TradeStatePacket(int outpostId, String role, int coupons, List<Row> sells, List<Row> buys) {
    /** {@code index} es el de la oferta en los datos; {@code can}: el botón está activo. */
    public record Row(int index, ItemStack stack, int price, int left, boolean can) {
    }

    public static TradeStatePacket of(ServerPlayer p, Outpost o, TraderRole role) {
        int coupons = CouponWallet.count(p);
        TradeData data = TradeDataLoader.get(role);
        List<Row> sells = new ArrayList<>();
        for (int i = 0; i < data.sells().size(); i++) {
            TradeData.Offer offer = data.sells().get(i);
            ItemStack s = OfferStacks.stack(offer);
            if (!s.isEmpty()) {
                int left = TradeService.stockLeft(p.serverLevel(), o, role, true, i);
                sells.add(new Row(i, s, offer.price(), left, left > 0 && coupons >= offer.price()));
            }
        }
        List<Row> buys = new ArrayList<>();
        for (int i = 0; i < data.buys().size(); i++) {
            TradeData.Offer offer = data.buys().get(i);
            ItemStack s = OfferStacks.stack(offer);
            if (!s.isEmpty()) {
                int left = TradeService.stockLeft(p.serverLevel(), o, role, false, i);
                buys.add(new Row(i, s, offer.price(), left, left > 0 && TradeService.held(p, offer) >= offer.count()));
            }
        }
        return new TradeStatePacket(o.id(), role.id(), coupons, sells, buys);
    }

    private static void writeRows(FriendlyByteBuf buf, List<Row> rows) {
        buf.writeVarInt(rows.size());
        for (Row r : rows) {
            buf.writeVarInt(r.index);
            buf.writeItem(r.stack);
            buf.writeVarInt(r.price);
            buf.writeVarInt(r.left);
            buf.writeBoolean(r.can);
        }
    }

    private static List<Row> readRows(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<Row> rows = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            rows.add(new Row(buf.readVarInt(), buf.readItem(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean()));
        }
        return rows;
    }

    public static void encode(TradeStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.outpostId);
        buf.writeUtf(msg.role);
        buf.writeVarInt(msg.coupons);
        writeRows(buf, msg.sells);
        writeRows(buf, msg.buys);
    }

    public static TradeStatePacket decode(FriendlyByteBuf buf) {
        return new TradeStatePacket(buf.readVarInt(), buf.readUtf(), buf.readVarInt(), readRows(buf), readRows(buf));
    }

    public static void handle(TradeStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.TradeScreen.show(msg));
    }
}
