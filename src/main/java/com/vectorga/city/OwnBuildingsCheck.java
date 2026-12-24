package com.vectorga.city;

import com.vectorga.VectorgaMod;
import mcjty.lostcities.LostCities;
import mcjty.lostcities.api.ILostCities;
import mcjty.lostcities.api.ILostCityInformation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Al iniciar el servidor, cuenta cuántos edificios propios encuentra Lost Cities y lo escribe en el log. */
public final class OwnBuildingsCheck {
    public static final int TOTAL = OwnBuildings.SINGLE.size() + OwnBuildings.MULTI.size();

    private OwnBuildingsCheck() {
    }

    public static int countLoaded(ServerLevel level) {
        ILostCities api = LostCities.lostCitiesImp;
        ILostCityInformation info = api == null ? null : api.getLostInfo(level);
        if (info == null) {
            return -1;
        }
        int n = 0;
        for (String b : OwnBuildings.SINGLE) {
            try {
                if (info.getBuildings().get(level, new ResourceLocation(OwnBuildings.NAMESPACE, b)) != null) {
                    n++;
                }
            } catch (RuntimeException e) {
                VectorgaMod.LOGGER.warn("Vectorga: Lost Cities no encuentra el edificio {}: {}", b, e.getMessage());
            }
        }
        for (String m : OwnBuildings.MULTI) {
            try {
                if (info.getMultiBuildings().get(level, new ResourceLocation(OwnBuildings.NAMESPACE, m)) != null) {
                    n++;
                }
            } catch (RuntimeException e) {
                VectorgaMod.LOGGER.warn("Vectorga: Lost Cities no encuentra el multiedificio {}: {}", m, e.getMessage());
            }
        }
        return n;
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        int n = countLoaded(event.getServer().overworld());
        if (n < 0) {
            VectorgaMod.LOGGER.info("Vectorga: el overworld no tiene ciudades de Lost Cities");
        } else if (n == TOTAL) {
            VectorgaMod.LOGGER.info("Vectorga: {} de {} edificios propios cargados en Lost Cities", n, TOTAL);
        } else {
            VectorgaMod.LOGGER.warn("Vectorga: {} de {} edificios propios cargados en Lost Cities", n, TOTAL);
        }
    }
}
