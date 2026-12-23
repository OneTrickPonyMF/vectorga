package com.vectorga.trade;

import com.vectorga.registry.ModItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

/** Cupones en el inventario del jugador. */
public final class CouponWallet {
    private CouponWallet() {
    }

    public static int count(Player p) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ModItems.CUPON.get())) {
                n += s.getCount();
            }
        }
        return n;
    }

    /** Saca {@code amount} cupones; si no alcanzan, no saca ninguno y devuelve false. */
    public static boolean take(Player p, int amount) {
        if (count(p) < amount) {
            return false;
        }
        int left = amount;
        for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(ModItems.CUPON.get())) {
                int n = Math.min(left, s.getCount());
                s.shrink(n);
                left -= n;
            }
        }
        p.getInventory().setChanged();
        return true;
    }

    /** Da cupones; lo que no entra cae a los pies. */
    public static void give(Player p, int amount) {
        int left = amount;
        while (left > 0) {
            int n = Math.min(left, 64);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModItems.CUPON.get(), n));
            left -= n;
        }
    }
}
