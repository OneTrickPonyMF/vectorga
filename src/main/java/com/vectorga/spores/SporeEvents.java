package com.vectorga.spores;

import com.vectorga.VectorgaConfig;
import com.vectorga.network.ModNetwork;
import com.vectorga.network.SporeStatusPacket;
import com.vectorga.registry.ModSounds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Una vez por segundo: exposición, filtro y daño de cada jugador en las zonas de esporas. */
public final class SporeEvents {
    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation("vectorga", "esporas"));
    private static final Map<UUID, Exposure> EXPOSURE = new HashMap<>();
    private static final Set<UUID> INSIDE = new HashSet<>();
    private static int ticks;

    private SporeEvents() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++ticks % 20 != 0) {
            return;
        }
        boolean spawn = ticks % 100 == 0;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            tickPlayer(p);
            if (spawn && INSIDE.contains(p.getUUID())) {
                SporeSpawner.trySpawn(p.serverLevel(), p, new java.util.Random(p.getRandom().nextLong()));
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        EXPOSURE.remove(event.getEntity().getUUID());
        INSIDE.remove(event.getEntity().getUUID());
    }

    public static Exposure exposure(ServerPlayer p) {
        return EXPOSURE.computeIfAbsent(p.getUUID(), k -> new Exposure());
    }

    /** Un segundo de esporas para este jugador (público para las pruebas). */
    public static void tickPlayer(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        boolean inZone = level.dimension() == Level.OVERWORLD && !p.isCreative() && !p.isSpectator()
                && SporeData.get(level).contains(p.blockPosition());
        Exposure e = exposure(p);
        int warn = VectorgaConfig.SPORE_WARN.get();
        ItemStack head = p.getItemBySlot(EquipmentSlot.HEAD);
        boolean hasMask = Masks.isMask(head);
        boolean prot = false;
        if (inZone && hasMask) {
            FilterMath.Step s = FilterMath.step(Masks.filterSeconds(head), Masks.spares(p), VectorgaConfig.SPORE_FILTER.get());
            if (s.loadedSpare()) {
                Masks.takeSpare(p);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS,
                        1F, 1.2F);
            }
            Masks.setFilterSeconds(head, s.filterSeconds());
            prot = s.protectedNow();
        }
        double dmg = e.step(inZone, prot, warn, VectorgaConfig.SPORE_DAMAGE_START.get(), VectorgaConfig.SPORE_DAMAGE_MAX.get());
        if (inZone && !prot && e.secondsIn % 3 == 1) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), ModSounds.TOS.get(), SoundSource.PLAYERS, 1F,
                    0.9F + p.getRandom().nextFloat() * 0.2F);
        }
        if (dmg > 0) {
            p.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE)),
                    (float) dmg);
        }
        if (inZone) {
            INSIDE.add(p.getUUID());
            ModNetwork.send(p, new SporeStatusPacket(true, e.secondsIn, warn, hasMask,
                    hasMask ? Masks.filterSeconds(head) : 0, Masks.spares(p)));
        } else if (INSIDE.remove(p.getUUID())) {
            ModNetwork.send(p, SporeStatusPacket.OUTSIDE);
        }
    }
}
