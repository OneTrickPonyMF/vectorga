package com.vectorga.spores;

import com.vectorga.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Máscaras (etiqueta vectorga:mascaras) y el filtro que llevan adentro. */
public final class Masks {
    public static final TagKey<Item> TAG = ItemTags.create(new ResourceLocation("vectorga", "mascaras"));
    /** Segundos de filtro que le quedan a la máscara. */
    public static final String FILTER_KEY = "vectorga_filtro";
    /** Solo para pruebas: un casco de cuero con esta marca cuenta como máscara (no hay mods de máscaras en las pruebas). */
    public static final String TEST_KEY = "vectorga_mascara_prueba";

    private Masks() {
    }

    public static boolean isMask(ItemStack s) {
        if (s.isEmpty()) {
            return false;
        }
        if (s.is(TAG)) {
            return true;
        }
        return s.is(Items.LEATHER_HELMET) && s.hasTag() && s.getTag().getBoolean(TEST_KEY);
    }

    /** Segundos de filtro; una máscara que nunca se usó viene con un filtro lleno. */
    public static int filterSeconds(ItemStack mask) {
        CompoundTag t = mask.getTag();
        boolean has = t != null && t.contains(FILTER_KEY);
        return FilterMath.stored(has, has ? t.getInt(FILTER_KEY) : 0, com.vectorga.VectorgaConfig.SPORE_FILTER.get());
    }

    public static void setFilterSeconds(ItemStack mask, int seconds) {
        mask.getOrCreateTag().putInt(FILTER_KEY, Math.max(0, seconds));
    }

    /** Filtros de repuesto en el inventario. */
    public static int spares(Player p) {
        return p.getInventory().countItem(ModItems.FILTRO.get());
    }

    /** Saca un filtro del inventario; false si no había. */
    public static boolean takeSpare(Player p) {
        var inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.is(ModItems.FILTRO.get())) {
                s.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** "m:ss". */
    public static String clock(int seconds) {
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }
}
