package com.vectorga.jobs;

import com.vectorga.VectorgaConfig;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.vectorga.entity.TraderEntity;
import com.vectorga.outpost.Outpost;
import com.vectorga.trade.CouponWallet;
import com.vectorga.trade.OfferStacks;
import com.vectorga.trade.TradeData;
import com.vectorga.trade.TradeService;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Aceptar, entregar y cobrar encargos en un puesto. */
public final class JobService {
    public enum Result { OK, CERRADO, NO_SE_PUEDE, SIN_OBJETOS, SIN_DESTINO }

    private JobService() {
    }

    private static boolean atOutpost(ServerPlayer p, Outpost o) {
        return TradeService.isOpen(p.serverLevel()) && !p.serverLevel().getEntitiesOfClass(TraderEntity.class,
                p.getBoundingBox().inflate(8), t -> t.outpostId() == o.id() && t.isAlive()).isEmpty();
    }

    private static Job slot(JobData.PlayerJobs pj, int slot) {
        return slot >= 0 && slot < pj.jobs.size() ? pj.jobs.get(slot) : null;
    }

    public static Result accept(ServerPlayer p, Outpost o, int slot) {
        if (!atOutpost(p, o)) {
            return Result.CERRADO;
        }
        ServerLevel level = p.serverLevel();
        JobData data = JobData.get(level);
        JobData.PlayerJobs pj = data.jobsFor(p);
        Job j = slot(pj, slot);
        if (j == null || j.state() != Job.State.OFRECIDO) {
            return Result.NO_SE_PUEDE;
        }
        String team = Teams.teamKey(p);
        if (j.type() == JobType.RECUPERAR || j.type() == JobType.LIMPIAR) {
            String target = data.destination(team, pj.day, j.type());
            if (target == null) {
                long seed = JobRoll.destinationSeed(level.getSeed(), team, pj.day, j.type());
                BlockPos at = null;
                boolean spores = false;
                if (j.type() == JobType.RECUPERAR
                        && new java.util.Random(seed ^ 0x5B0EL).nextDouble() < VectorgaConfig.SPORE_RECOVER.get()) {
                    at = Destinations.placePackageInSpores(level, o.center(), team, pj.day, seed);
                    spores = at != null;
                }
                if (at == null) {
                    at = j.type() == JobType.RECUPERAR ? Destinations.placePackage(level, o.center(), team, pj.day, seed)
                            : Destinations.pickCamp(level, o.center(), seed);
                }
                if (at != null) {
                    target = JobEvents.pos(at) + (spores ? ",esporas" : "");
                    data.setDestination(team, pj.day, j.type(), target);
                }
            }
            if (target == null) {
                if (j.type() == JobType.LIMPIAR) {
                    j = JobRoll.withoutCamp(j);
                } else {
                    return Result.SIN_DESTINO;
                }
            } else {
                j = j.withTarget(target);
                if (JobHudLine.inSpores(j)) {
                    j = j.withReward((int) Math.ceil(j.rewardBase() * 1.5));
                }
            }
        }
        data.update(p.getUUID(), j.withState(Job.State.ACEPTADO));
        return Result.OK;
    }

    public static Result deliver(ServerPlayer p, Outpost o, int slot) {
        if (!atOutpost(p, o)) {
            return Result.CERRADO;
        }
        JobData data = JobData.get(p.serverLevel());
        Job j = slot(data.jobsFor(p), slot);
        TradeData.Offer req = request(j);
        if (j == null || j.type() != JobType.CONSEGUIR || j.state() != Job.State.ACEPTADO || req == null) {
            return Result.NO_SE_PUEDE;
        }
        if (TradeService.held(p, req) < req.count()) {
            return Result.SIN_OBJETOS;
        }
        int left = req.count();
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (OfferStacks.matches(req, s)) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        p.getInventory().setChanged();
        data.update(p.getUUID(), j.withState(Job.State.CUMPLIDO));
        return Result.OK;
    }

    /** El pedido de un Conseguir ("pedido:N"), o null. */
    public static TradeData.Offer request(Job j) {
        if (j == null || !j.target().startsWith("pedido:")) {
            return null;
        }
        List<TradeData.Offer> all = JobRequests.get();
        try {
            int i = Integer.parseInt(j.target().substring(7));
            return i >= 0 && i < all.size() ? all.get(i) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Result claim(ServerPlayer p, Outpost o, int slot) {
        if (!atOutpost(p, o)) {
            return Result.CERRADO;
        }
        JobData data = JobData.get(p.serverLevel());
        JobData.PlayerJobs pj = data.jobsFor(p);
        Job j = slot(pj, slot);
        if (j == null || j.state() != Job.State.CUMPLIDO) {
            return Result.NO_SE_PUEDE;
        }
        int streak = Streak.next(pj.streak, pj.lastDoneDay, pj.day);
        data.setStreak(p.getUUID(), streak, pj.day);
        data.update(p.getUUID(), j.withState(Job.State.COBRADO));
        CouponWallet.give(p, Rewards.coupons(j.rewardBase(), streak));
        ItemStack bonus = bonus(j.bonusItem());
        if (!bonus.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(p, bonus);
        }
        return Result.OK;
    }

    static ItemStack bonus(String kind) {
        if (kind == null) {
            return ItemStack.EMPTY;
        }
        return switch (kind) {
            case "municion" -> OfferStacks.stack(new TradeData.Offer("municion_de", "tacz:glock_17", null, 17, 1, 1));
            case "botiquin" -> {
                ItemStack s = OfferStacks.stack(new TradeData.Offer("item", "firstaid:morphine", null, 1, 1, 1));
                yield s.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE) : s;
            }
            case "accesorio" -> AttachmentItemBuilder.create().setId(new ResourceLocation("tacz", "extended_mag_1"))
                    .setCount(1).build();
            case "plano" -> {
                ItemStack s = com.vectorga.trade.BlueprintOffers.starter(java.util.concurrent.ThreadLocalRandom.current().nextLong());
                yield s.isEmpty() ? bonus("municion") : s;
            }
            default -> ItemStack.EMPTY;
        };
    }
}
