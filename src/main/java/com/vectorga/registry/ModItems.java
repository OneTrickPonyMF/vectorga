package com.vectorga.registry;

import com.vectorga.VectorgaMod;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, VectorgaMod.MOD_ID);

    /** Cupón de racionamiento: el dinero del server. Ítem físico, se apila de a 64. */
    public static final RegistryObject<Item> CUPON = ITEMS.register("cupon",
            () -> new Item(new Item.Properties().stacksTo(64)));

    /** Paquete de suministros de un encargo "Recuperar". */
    public static final RegistryObject<Item> PAQUETE = ITEMS.register("paquete",
            () -> new Item(new Item.Properties().stacksTo(1)));

    /** Filtro de máscara contra esporas: se carga solo en la máscara. */
    public static final RegistryObject<Item> FILTRO = ITEMS.register("filtro",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ESPORAS_SUELO = ITEMS.register("esporas_suelo",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.ESPORAS_SUELO.get(), new Item.Properties()));
    public static final RegistryObject<Item> ESPORAS_COLGANTES = ITEMS.register("esporas_colgantes",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.ESPORAS_COLGANTES.get(), new Item.Properties()));

    /** Materiales de chatarra: se juntan o se desarman y se usan para fabricar. */
    public static final RegistryObject<Item> CHATARRA = ITEMS.register("chatarra", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PIEZAS_ARMA = ITEMS.register("piezas_arma",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> TELA = ITEMS.register("tela", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ALCOHOL = ITEMS.register("alcohol",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> CINTA = ITEMS.register("cinta",
            () -> new Item(new Item.Properties().stacksTo(32)));

    private ModItems() {}

    public static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(CUPON);
            event.accept(FILTRO);
            event.accept(CHATARRA);
            event.accept(PIEZAS_ARMA);
            event.accept(TELA);
            event.accept(ALCOHOL);
            event.accept(CINTA);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ESPORAS_SUELO);
            event.accept(ESPORAS_COLGANTES);
        }
    }
}
