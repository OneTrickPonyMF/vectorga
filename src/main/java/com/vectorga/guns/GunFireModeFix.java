package com.vectorga.guns;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Arregla las armas de TACZ que llegan sin modo de disparo ("Unknown fire mode, unable to shoot"):
 * pasa con armas dadas por otros mods o configs que solo ponen GunId (por ejemplo los kits de clase).
 * Cada 2 segundos revisa el inventario de cada jugador en el servidor.
 */
public final class GunFireModeFix {
    static final String GUN_ID = "GunId";
    static final String FIRE_MODE = "GunFireMode";

    private GunFireModeFix() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()
                || event.player.tickCount % 40 != 0) {
            return;
        }
        fixInventory(event.player.getInventory());
    }

    /** Arregla todas las armas del contenedor; devuelve cuántas cambió. */
    public static int fixInventory(Container inv) {
        int fixed = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (fixStack(inv.getItem(i))) {
                fixed++;
            }
        }
        if (fixed > 0) {
            inv.setChanged();
        }
        return fixed;
    }

    public static boolean fixStack(ItemStack stack) {
        if (stack.isEmpty() || IGun.getIGunOrNull(stack) == null) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        boolean hasId = tag != null && tag.contains(GUN_ID, Tag.TAG_STRING);
        String mode = tag != null && tag.contains(FIRE_MODE, Tag.TAG_STRING) ? tag.getString(FIRE_MODE) : null;
        if (!FireModePick.needsFix(hasId, mode)) {
            return false;
        }
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(GUN_ID));
        List<String> modes = id == null ? List.of()
                : TimelessAPI.getCommonGunIndex(id)
                        .map(index -> index.getGunData().getFireModeSet())
                        .map(set -> set.stream().map(Enum::name).toList())
                        .orElse(List.of());
        tag.putString(FIRE_MODE, FireModePick.pick(modes));
        return true;
    }
}
