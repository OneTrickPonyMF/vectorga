package com.vectorga.registry;

import com.vectorga.VectorgaMod;
import com.vectorga.entity.TraderEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, VectorgaMod.MOD_ID);

    public static final RegistryObject<EntityType<TraderEntity>> COMERCIANTE = ENTITIES.register("comerciante",
            () -> EntityType.Builder.<TraderEntity>of(TraderEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(8)
                    .build("comerciante"));

    private ModEntities() {
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(COMERCIANTE.get(), TraderEntity.createAttributes().build());
    }
}
