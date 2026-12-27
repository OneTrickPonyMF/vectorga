package com.vectorga;

import com.mojang.logging.LogUtils;
import com.vectorga.city.CityEvents;
import com.vectorga.command.VectorgaCommand;
import com.vectorga.loot.SaqueadorDropsEvents;
import com.vectorga.registry.ModItems;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(VectorgaMod.MOD_ID)
public class VectorgaMod {
    public static final String MOD_ID = "vectorga";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VectorgaMod() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(modBus);
        ModItems.LOOT_MODIFIERS.register(modBus);
        modBus.addListener(ModItems::onCreativeTab);
        com.vectorga.registry.ModEntities.ENTITIES.register(modBus);
        com.vectorga.registry.ModBlocks.BLOCKS.register(modBus);
        com.vectorga.registry.ModParticles.PARTICLES.register(modBus);
        com.vectorga.registry.ModSounds.SOUNDS.register(modBus);
        com.vectorga.registry.ModBlocks.BLOCK_ENTITIES.register(modBus);
        modBus.addListener(com.vectorga.registry.ModEntities::onAttributes);
        MinecraftForge.EVENT_BUS.addListener(VectorgaCommand::onRegisterCommands);
        MinecraftForge.EVENT_BUS.register(SaqueadorDropsEvents.class);
        MinecraftForge.EVENT_BUS.register(CityEvents.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.guns.GunFireModeFix.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.trade.TradeDataLoader.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.outpost.OutpostEvents.class);
        com.vectorga.outpost.OutpostEvents.registerProtectedArea();
        com.vectorga.network.ModNetwork.register();
        MinecraftForge.EVENT_BUS.register(com.vectorga.outpost.OutpostWorldgen.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.city.OwnBuildingsCheck.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.jobs.JobRequests.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.jobs.JobEvents.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.spores.SporeEvents.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.spores.SporeSpawner.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.siege.SiegeService.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.siege.SiegeCreatures.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.outpost.OutpostRadio.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.scrap.ScrapRecipes.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.trade.BlueprintOffers.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.scrap.ScrapperGunEntries.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.scrap.ScrapperHits.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.spores.SporeCreatures.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.notes.NoteData.class);
        MinecraftForge.EVENT_BUS.register(com.vectorga.notes.TapeData.class);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, VectorgaConfig.SPEC);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, com.vectorga.client.HudConfig.SPEC);
        }
        LOGGER.info("Vectorga cargado");
    }
}
