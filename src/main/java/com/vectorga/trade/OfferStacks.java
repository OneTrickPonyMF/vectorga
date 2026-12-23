package com.vectorga.trade;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import com.vectorga.guns.FireModePick;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Arma el ItemStack de cada oferta y dice si un ítem del jugador le sirve a una oferta de compra. */
public final class OfferStacks {
    /** Claves de NBT que distinguen ítems de TACZ entre sí (calibre, arma, accesorio). */
    private static final List<String> KEYS = List.of("AmmoId", "GunId", "AttachmentId");

    private OfferStacks() {
    }

    /** El ítem de la oferta (un lote); vacío si el ítem, el arma o la munición no existen en este modpack. */
    public static ItemStack stack(TradeData.Offer o) {
        try {
            return switch (o.kind()) {
                case "arma" -> gun(o);
                case "municion_de" -> ammo(o);
                default -> item(o);
            };
        } catch (Exception e) {
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack item(TradeData.Offer o) throws Exception {
        ResourceLocation id = ResourceLocation.tryParse(o.id());
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        ItemStack s = new ItemStack(item, o.count());
        if (o.nbt() != null) {
            s.setTag(TagParser.parseTag(o.nbt()));
        }
        return s;
    }

    private static ItemStack gun(TradeData.Offer o) {
        ResourceLocation id = ResourceLocation.tryParse(o.id());
        if (id == null) {
            return ItemStack.EMPTY;
        }
        return TimelessAPI.getCommonGunIndex(id).map(index -> {
            List<String> modes = index.getGunData().getFireModeSet().stream().map(Enum::name).toList();
            return GunItemBuilder.create().setId(id).setCount(1)
                    .setFireMode(FireMode.valueOf(FireModePick.pick(modes)))
                    .setAmmoCount(index.getGunData().getAmmoAmount()).setAmmoInBarrel(true).build();
        }).orElse(ItemStack.EMPTY);
    }

    private static ItemStack ammo(TradeData.Offer o) {
        Optional<ResourceLocation> ammoId = ammoIdOf(o.id());
        return ammoId.map(a -> AmmoItemBuilder.create().setId(a).setCount(o.count()).build()).orElse(ItemStack.EMPTY);
    }

    private static Optional<ResourceLocation> ammoIdOf(String gunId) {
        ResourceLocation id = ResourceLocation.tryParse(gunId);
        if (id == null) {
            return Optional.empty();
        }
        return TimelessAPI.getCommonGunIndex(id).map(index -> index.getGunData().getAmmoId());
    }

    /** Si {@code held} es del mismo ítem que la oferta y, si la oferta lo define, del mismo calibre, arma o accesorio. */
    public static boolean matches(TradeData.Offer o, ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        ItemStack want = stack(o);
        if (want.isEmpty() || !held.is(want.getItem())) {
            return false;
        }
        CompoundTag wantTag = want.getTag();
        if (wantTag == null) {
            return true;
        }
        CompoundTag heldTag = held.getTag();
        for (String key : KEYS) {
            if (wantTag.contains(key)) {
                if (heldTag == null || !wantTag.getString(key).equals(heldTag.getString(key))) {
                    return false;
                }
            }
        }
        return true;
    }
}
