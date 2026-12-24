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
public record TradeStatePacket(int outpostId, String role, int coupons, List<Row> sells, List<Row> buys, int streak,
                               List<JobRow> jobs) {
    /** Un encargo en la pestaña Encargos: descripción ya armada, estado y si el botón está activo. */
    public record JobRow(int slot, net.minecraft.network.chat.Component text, int reward, String state, boolean can) {
    }

    /** {@code index} es el de la oferta en los datos; {@code can}: el botón está activo. */
    public record Row(int index, ItemStack stack, int price, int left, boolean can) {
    }

    public static TradeStatePacket of(ServerPlayer p, Outpost o, TraderRole role) {
        int coupons = CouponWallet.count(p);
        TradeData data = TradeDataLoader.get(role);
        List<Row> sells = new ArrayList<>();
        List<TradeData.Offer> offered = TradeService.sellsFor(p.serverLevel(), o, role);
        for (int i = 0; i < offered.size(); i++) {
            TradeData.Offer offer = offered.get(i);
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
        com.vectorga.jobs.JobData.PlayerJobs pj = com.vectorga.jobs.JobData.get(p.serverLevel()).jobsFor(p);
        List<JobRow> jobs = new ArrayList<>();
        int nextStreak = com.vectorga.jobs.Streak.next(pj.streak, pj.lastDoneDay, pj.day);
        for (com.vectorga.jobs.Job j : pj.jobs) {
            boolean can = switch (j.state()) {
                case OFRECIDO, CUMPLIDO -> true;
                case ACEPTADO -> j.type() == com.vectorga.jobs.JobType.CONSEGUIR
                        && com.vectorga.jobs.JobService.request(j) != null
                        && TradeService.held(p, com.vectorga.jobs.JobService.request(j))
                        >= com.vectorga.jobs.JobService.request(j).count();
                case COBRADO -> false;
            };
            jobs.add(new JobRow(j.slot(), com.vectorga.jobs.JobText.describe(j, p),
                    com.vectorga.jobs.Rewards.coupons(j.rewardBase(), nextStreak), j.state().name(), can));
        }
        return new TradeStatePacket(o.id(), role.id(), coupons, sells, buys, pj.streak, jobs);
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
        buf.writeVarInt(msg.streak);
        buf.writeVarInt(msg.jobs.size());
        for (JobRow j : msg.jobs) {
            buf.writeVarInt(j.slot);
            buf.writeComponent(j.text);
            buf.writeVarInt(j.reward);
            buf.writeUtf(j.state);
            buf.writeBoolean(j.can);
        }
    }

    public static TradeStatePacket decode(FriendlyByteBuf buf) {
        int outpost = buf.readVarInt();
        String role = buf.readUtf();
        int coupons = buf.readVarInt();
        List<Row> sells = readRows(buf);
        List<Row> buys = readRows(buf);
        int streak = buf.readVarInt();
        int n = buf.readVarInt();
        List<JobRow> jobs = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            jobs.add(new JobRow(buf.readVarInt(), buf.readComponent(), buf.readVarInt(), buf.readUtf(), buf.readBoolean()));
        }
        return new TradeStatePacket(outpost, role, coupons, sells, buys, streak, jobs);
    }

    public static void handle(TradeStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.vectorga.client.TradeScreen.show(msg));
    }
}
