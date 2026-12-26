package com.vectorga.trade;

import com.vectorga.VectorgaConfig;
import com.vectorga.entity.TraderEntity;
import com.vectorga.outpost.Outpost;
import com.vectorga.outpost.OutpostData;
import com.vectorga.outpost.OutpostSchedule;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Comprar y vender en un puesto: un lote por vez, con stock y topes compartidos por puesto. */
public final class TradeService {
    static final double REACH = 8;

    private TradeService() {
    }

    static String key(TraderRole role, boolean sells, int index) {
        return role.id() + (sells ? "/vende/" : "/compra/") + index;
    }

    public static boolean isOpen(ServerLevel level) {
        return OutpostSchedule.isOpen(level.getDayTime(), VectorgaConfig.OPEN_HOUR.get(), VectorgaConfig.CLOSE_HOUR.get());
    }

    static boolean nearTrader(ServerPlayer p, Outpost o, TraderRole role) {
        return !p.serverLevel().getEntitiesOfClass(TraderEntity.class, p.getBoundingBox().inflate(REACH),
                t -> t.outpostId() == o.id() && t.role() == role && t.isAlive()).isEmpty();
    }

    /** Lo que vende ese comerciante en este puesto: lo fijo de los datos y, el armero, los planos del período. */
    public static List<TradeData.Offer> sellsFor(ServerLevel level, Outpost o, TraderRole role) {
        List<TradeData.Offer> fixed = TradeDataLoader.get(role).sells();
        if (role != TraderRole.ARMERO) {
            return fixed;
        }
        List<TradeData.Offer> all = new java.util.ArrayList<>(fixed);
        all.addAll(BlueprintOffers.offers(level, o));
        return all;
    }

    /** Lo que queda de una oferta ({@code sells}: stock de lo que vende; si no, tope de lo que compra). */
    public static int stockLeft(ServerLevel level, Outpost o, TraderRole role, boolean sells, int index) {
        List<TradeData.Offer> offers = sells ? sellsFor(level, o, role) : TradeDataLoader.get(role).buys();
        if (index < 0 || index >= offers.size()) {
            return 0;
        }
        return OutpostData.get(level).stock(o.id()).left(key(role, sells, index), offers.get(index).limit(),
                OutpostSchedule.day(level.getDayTime()));
    }

    public static TradeMath.Result buy(ServerPlayer p, Outpost o, TraderRole role, int index) {
        ServerLevel level = p.serverLevel();
        if (!isOpen(level) || com.vectorga.siege.SiegeService.blocksTrade(level, o.id()) || !nearTrader(p, o, role)) {
            return TradeMath.Result.CERRADO;
        }
        List<TradeData.Offer> offers = sellsFor(level, o, role);
        if (index < 0 || index >= offers.size()) {
            return TradeMath.Result.SIN_STOCK;
        }
        TradeData.Offer offer = offers.get(index);
        ItemStack stack = OfferStacks.stack(offer);
        if (stack.isEmpty()) {
            return TradeMath.Result.SIN_STOCK;
        }
        TradeMath.Result r = TradeMath.buy(CouponWallet.count(p), offer.price(), stockLeft(level, o, role, true, index));
        if (r != TradeMath.Result.OK) {
            return r;
        }
        CouponWallet.take(p, offer.price());
        OutpostData data = OutpostData.get(level);
        data.stock(o.id()).take(key(role, true, index), 1, OutpostSchedule.day(level.getDayTime()));
        data.setDirty();
        ItemHandlerHelper.giveItemToPlayer(p, stack);
        return TradeMath.Result.OK;
    }

    public static TradeMath.Result sell(ServerPlayer p, Outpost o, TraderRole role, int index) {
        ServerLevel level = p.serverLevel();
        if (!isOpen(level) || com.vectorga.siege.SiegeService.blocksTrade(level, o.id()) || !nearTrader(p, o, role)) {
            return TradeMath.Result.CERRADO;
        }
        List<TradeData.Offer> offers = TradeDataLoader.get(role).buys();
        if (index < 0 || index >= offers.size()) {
            return TradeMath.Result.SIN_OBJETOS;
        }
        TradeData.Offer offer = offers.get(index);
        TradeMath.Result r = TradeMath.sell(held(p, offer), offer.count(), stockLeft(level, o, role, false, index));
        if (r != TradeMath.Result.OK) {
            return r;
        }
        int left = offer.count();
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (OfferStacks.matches(offer, s)) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        p.getInventory().setChanged();
        CouponWallet.give(p, offer.price());
        OutpostData data = OutpostData.get(level);
        data.stock(o.id()).take(key(role, false, index), 1, OutpostSchedule.day(level.getDayTime()));
        data.setDirty();
        return TradeMath.Result.OK;
    }

    /** Cuántos ítems del jugador le sirven a la oferta de compra. */
    public static int held(ServerPlayer p, TradeData.Offer offer) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (OfferStacks.matches(offer, s)) {
                n += s.getCount();
            }
        }
        return n;
    }
}
