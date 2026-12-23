package com.vectorga.loot;

import com.vectorga.VectorgaConfig;
import com.vectorga.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** Los saqueadores sueltan cupones al morir (sin tocar el mod Saqueadores). */
public final class SaqueadorDropsEvents {
    static final ResourceLocation SAQUEADOR = new ResourceLocation("saqueadores", "saqueador");

    private SaqueadorDropsEvents() {}

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide() || !SAQUEADOR.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()))) {
            return;
        }
        int n = CouponDrops.count(VectorgaConfig.COUPON_DROP_MIN.get(), VectorgaConfig.COUPON_DROP_MAX.get(),
                e.getRandom().nextDouble());
        if (n > 0) {
            event.getDrops().add(new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(),
                    new ItemStack(ModItems.CUPON.get(), n)));
        }
    }
}
