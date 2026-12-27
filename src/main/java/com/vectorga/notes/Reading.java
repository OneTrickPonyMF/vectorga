package com.vectorga.notes;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

/** Qué notas leyó y qué casetes escuchó cada jugador (datos persistentes: sobreviven a la muerte). */
public final class Reading {
    public static final String NOTES = "vectorga_leidas";
    public static final String TAPES = "vectorga_escuchados";

    private Reading() {}

    public static Set<String> get(Player p, String key) {
        ListTag list = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getList(key, Tag.TAG_STRING);
        Set<String> out = new HashSet<>();
        for (int i = 0; i < list.size(); i++) {
            out.add(list.getString(i));
        }
        return out;
    }

    /** true si era nuevo. */
    public static boolean add(Player p, String key, String id) {
        CompoundTag data = p.getPersistentData();
        CompoundTag kept = data.getCompound(Player.PERSISTED_NBT_TAG);
        ListTag list = kept.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            if (list.getString(i).equals(id)) {
                return false;
            }
        }
        list.add(StringTag.valueOf(id));
        kept.put(key, list);
        data.put(Player.PERSISTED_NBT_TAG, kept);
        return true;
    }
}
