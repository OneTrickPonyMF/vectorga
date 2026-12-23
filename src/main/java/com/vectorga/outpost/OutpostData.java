package com.vectorga.outpost;

import com.vectorga.VectorgaConfig;
import com.vectorga.trade.StockLedger;
import com.vectorga.trade.TraderRole;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/** Los puestos del mundo, su stock y el último día en que avisaron el cierre. Se guarda en el overworld. */
public final class OutpostData extends SavedData {
    private static final String NAME = "vectorga_puestos";
    private final List<Outpost> outposts = new ArrayList<>();
    private final Map<Integer, StockLedger> stock = new HashMap<>();
    private final Map<Integer, Long> warned = new HashMap<>();
    private int nextId = 1;

    public static OutpostData get(ServerLevel any) {
        return any.getServer().overworld().getDataStorage().computeIfAbsent(OutpostData::load, OutpostData::new, NAME);
    }

    public List<Outpost> all() {
        return List.copyOf(outposts);
    }

    public Outpost add(BlockPos center, Variant v, BlockPos exit, Map<TraderRole, BlockPos> spots) {
        Outpost o = new Outpost(nextId++, center.immutable(), v, exit.immutable(), Map.copyOf(spots));
        outposts.add(o);
        setDirty();
        return o;
    }

    public void remove(int id) {
        outposts.removeIf(o -> o.id() == id);
        stock.remove(id);
        warned.remove(id);
        setDirty();
    }

    public Optional<Outpost> byId(int id) {
        return outposts.stream().filter(o -> o.id() == id).findFirst();
    }

    /** El puesto cuya zona segura contiene el punto (x, z). */
    public Optional<Outpost> at(double x, double z) {
        double r = VectorgaConfig.SAFE_RADIUS.get();
        for (Outpost o : outposts) {
            if (SafeZone.inside(o.center().getX() + 0.5, o.center().getZ() + 0.5, x, z, r)) {
                return Optional.of(o);
            }
        }
        return Optional.empty();
    }

    public Optional<Outpost> nearest(BlockPos pos) {
        return outposts.stream().min(Comparator.comparingDouble(o -> o.center().distSqr(pos)));
    }

    public StockLedger stock(int id) {
        return stock.computeIfAbsent(id, k -> new StockLedger(VectorgaConfig.RESTOCK_DAYS.get()));
    }

    public long lastWarnDay(int id) {
        return warned.getOrDefault(id, -1L);
    }

    public void setLastWarnDay(int id, long day) {
        warned.put(id, day);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Outpost o : outposts) {
            CompoundTag t = new CompoundTag();
            t.putInt("Id", o.id());
            t.put("Centro", NbtUtils.writeBlockPos(o.center()));
            t.putString("Tipo", o.variant().id());
            t.put("Salida", NbtUtils.writeBlockPos(o.exit()));
            CompoundTag spots = new CompoundTag();
            o.traderSpots().forEach((r, p) -> spots.put(r.id(), NbtUtils.writeBlockPos(p)));
            t.put("Comerciantes", spots);
            StockLedger s = stock.get(o.id());
            if (s != null) {
                CompoundTag st = new CompoundTag();
                st.putLong("Periodo", s.period());
                CompoundTag used = new CompoundTag();
                s.used().forEach(used::putInt);
                st.put("Usado", used);
                t.put("Stock", st);
            }
            t.putLong("Aviso", warned.getOrDefault(o.id(), -1L));
            list.add(t);
        }
        tag.put("Puestos", list);
        tag.putInt("Siguiente", nextId);
        return tag;
    }

    public static OutpostData load(CompoundTag tag) {
        OutpostData d = new OutpostData();
        d.nextId = Math.max(1, tag.getInt("Siguiente"));
        for (Tag el : tag.getList("Puestos", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) el;
            Map<TraderRole, BlockPos> spots = new EnumMap<>(TraderRole.class);
            CompoundTag sp = t.getCompound("Comerciantes");
            for (String k : sp.getAllKeys()) {
                spots.put(TraderRole.byId(k), NbtUtils.readBlockPos(sp.getCompound(k)));
            }
            Outpost o = new Outpost(t.getInt("Id"), NbtUtils.readBlockPos(t.getCompound("Centro")),
                    Variant.byId(t.getString("Tipo")), NbtUtils.readBlockPos(t.getCompound("Salida")), Map.copyOf(spots));
            d.outposts.add(o);
            if (t.contains("Stock")) {
                CompoundTag st = t.getCompound("Stock");
                CompoundTag used = st.getCompound("Usado");
                Map<String, Integer> m = new HashMap<>();
                for (String k : used.getAllKeys()) {
                    m.put(k, used.getInt(k));
                }
                d.stock.put(o.id(), StockLedger.restore(VectorgaConfig.RESTOCK_DAYS.get(), st.getLong("Periodo"), m));
            }
            d.warned.put(o.id(), t.getLong("Aviso"));
            d.nextId = Math.max(d.nextId, o.id() + 1);
        }
        return d;
    }
}
