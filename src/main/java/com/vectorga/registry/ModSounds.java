package com.vectorga.registry;

import com.vectorga.VectorgaMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,
            VectorgaMod.MOD_ID);

    /** Tos por las esporas (sintetizada: tools/gen_tos.py). */
    public static final RegistryObject<SoundEvent> TOS = SOUNDS.register("tos",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(VectorgaMod.MOD_ID, "tos")));

    private ModSounds() {
    }
}
