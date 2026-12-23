package com.vectorga;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(VectorgaMod.MOD_ID)
public class VectorgaMod {
    public static final String MOD_ID = "vectorga";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VectorgaMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, VectorgaConfig.SPEC);
        LOGGER.info("Vectorga cargado");
    }
}
