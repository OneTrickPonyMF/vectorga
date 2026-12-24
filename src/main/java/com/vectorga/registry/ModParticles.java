package com.vectorga.registry;

import com.vectorga.VectorgaMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, VectorgaMod.MOD_ID);

    /** Espora que flota en las zonas de esporas. */
    public static final RegistryObject<SimpleParticleType> ESPORA = PARTICLES.register("espora",
            () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
