package com.vectorga.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.vectorga.VectorgaMod;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/** Tecla , (coma): muestra u oculta la ventanita de encargos. */
@Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientKeys {
    static final KeyMapping TOGGLE_JOBS = new KeyMapping("key.vectorga.encargos", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_COMMA, "key.categories.vectorga");

    private ClientKeys() {
    }

    @SubscribeEvent
    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_JOBS);
    }

    @Mod.EventBusSubscriber(modid = VectorgaMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class Ticks {
        private Ticks() {
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END) {
                while (TOGGLE_JOBS.consumeClick()) {
                    JobHud.visible = !JobHud.visible;
                }
            }
        }
    }
}
