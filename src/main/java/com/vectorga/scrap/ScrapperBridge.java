package com.vectorga.scrap;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.vectorga.VectorgaMod;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/** Acceso por reflexión a la mesa de desguace (Item Scrapper); todo responde "no" si el mod no está. */
public final class ScrapperBridge {
    private static final String PKG = "com.keerdm.item_scrapper.";

    private ScrapperBridge() {
    }

    public static boolean loaded() {
        return ModList.get() != null && ModList.get().isLoaded("item_scrapper");
    }

    /** La mesa tiene una configuración para este objeto (con su NBT). */
    public static boolean scrappable(ItemStack stack) {
        if (stack.isEmpty() || !loaded()) {
            return false;
        }
        try {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            Method m = Class.forName(PKG + "data.ScrapperDataManager")
                    .getMethod("getConfigForItem", String.class, CompoundTag.class);
            return m.invoke(null, String.valueOf(id), stack.getTag()) != null;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    public static boolean isHammer(ItemStack stack) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.toString().equals("item_scrapper:scrapping_hammer");
    }

    /** La posición principal de la mesa (ocupa dos bloques), o null si ahí no hay una mesa. */
    public static BlockPos mainPos(BlockState state, BlockPos pos) {
        if (!loaded()) {
            return null;
        }
        try {
            Class<?> block = Class.forName(PKG + "blocks.ScrapperBlock");
            if (!block.isInstance(state.getBlock())) {
                return null;
            }
            BooleanProperty main = (BooleanProperty) block.getField("IS_MAIN").get(null);
            DirectionProperty facing = (DirectionProperty) block.getField("FACING").get(null);
            if (state.getValue(main)) {
                return pos;
            }
            Direction d = state.getValue(facing);
            return pos.relative(d.getClockWise());
        } catch (ReflectiveOperationException | LinkageError | IllegalArgumentException e) {
            return null;
        }
    }

    /** Pone un objeto de la mano en la mesa, como la tecla del mod. */
    public static boolean insert(Level level, BlockPos main, ServerPlayer player, ItemStack held) {
        try {
            BlockEntity be = level.getBlockEntity(main);
            if (be == null || !be.getClass().getName().equals(PKG + "blocks.ScrapperBlockEntity")) {
                return false;
            }
            ItemStackHandler input = (ItemStackHandler) be.getClass().getMethod("getInputItemHandler").invoke(be);
            ItemStack one = held.copy();
            one.setCount(1);
            if (!input.insertItem(0, one, false).isEmpty()) {
                return false;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            be.setChanged();
            Class.forName(PKG + "blocks.ScrapperEffects")
                    .getMethod("playItemPlaceSound", Level.class, BlockPos.class, BlockState.class)
                    .invoke(null, level, main, level.getBlockState(main));
            return true;
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude poner el objeto en la mesa de desguace", e);
            return false;
        }
    }

    /** Un golpe entero de martillo sobre la mesa (lo mismo que hace el mod cuando el golpe está cargado). */
    public static boolean hit(Level level, BlockPos main, net.minecraft.world.entity.player.Player player) {
        try {
            BlockEntity be = level.getBlockEntity(main);
            if (be == null || !be.getClass().getName().equals(PKG + "blocks.ScrapperBlockEntity")) {
                return false;
            }
            be.getClass().getMethod("addHit", float.class, net.minecraft.world.entity.player.Player.class)
                    .invoke(be, 1.0f, player);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude golpear la mesa de desguace", e);
            return false;
        }
    }

    /** Lo que hay puesto en la mesa (vacío si nada). */
    public static ItemStack input(Level level, BlockPos main) {
        try {
            BlockEntity be = level.getBlockEntity(main);
            if (be == null || !be.getClass().getName().equals(PKG + "blocks.ScrapperBlockEntity")) {
                return ItemStack.EMPTY;
            }
            ItemStackHandler input = (ItemStackHandler) be.getClass().getMethod("getInputItemHandler").invoke(be);
            return input.getStackInSlot(0);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
            return ItemStack.EMPTY;
        }
    }

    /**
     * Pone nuestras entradas de armas al principio de la lista de armas (la mesa usa la primera que coincide) y saca
     * las que hubiéramos puesto antes. Devuelve cuántas quedaron.
     */
    public static int putFirst(String itemId, List<JsonObject> entries) {
        if (!loaded() || entries.isEmpty()) {
            return 0;
        }
        try {
            Class<?> dm = Class.forName(PKG + "data.ScrapperDataManager");
            Field g = dm.getDeclaredField("GSON");
            g.setAccessible(true);
            Gson gson = (Gson) g.get(null);
            Class<?> cfg = Class.forName(PKG + "configs.json.Scrapper_conversionsConfig$ScrapConfig");
            Map<String, List<Object>> map = configs();
            List<Object> list = new ArrayList<>(map.getOrDefault(itemId, List.of()));
            list.removeIf(c -> ScrapperGuns.isOurs(lootTableOf(c)));
            List<Object> ours = new ArrayList<>();
            for (JsonObject e : entries) {
                ours.add(gson.fromJson(e, cfg));
            }
            ours.addAll(list);
            map.put(itemId, ours);
            return entries.size();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude agregar armas a la mesa de desguace", e);
            return 0;
        }
    }

    private static String lootTableOf(Object config) {
        try {
            Field l = config.getClass().getField("lootable");
            Object lootable = l.get(config);
            if (lootable == null) {
                return null;
            }
            Field t = lootable.getClass().getDeclaredField("lootTable");
            t.setAccessible(true);
            return (String) t.get(lootable);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    /** La lista vale para todos solo en un servidor dedicado; ahí hay que mandársela a los jugadores. */
    public static boolean sharedList() {
        return !net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient();
    }

    public static void sync(ServerPlayer player) {
        try {
            Class.forName(PKG + "data.ScrapperDataManager").getMethod("syncToPlayer", ServerPlayer.class)
                    .invoke(null, player);
        } catch (ReflectiveOperationException | LinkageError e) {
            VectorgaMod.LOGGER.warn("Vectorga: no pude mandar la mesa de desguace al jugador", e);
        }
    }

    /** Para el registro: qué ve la mesa sobre este objeto, del lado del servidor y del cliente. */
    @SuppressWarnings("unchecked")
    public static String diagnose(ItemStack stack) {
        try {
            Class<?> dm = Class.forName(PKG + "data.ScrapperDataManager");
            Field cf = dm.getDeclaredField("CLIENT_CONFIGS");
            Field sy = dm.getDeclaredField("CLIENT_SYNCED");
            cf.setAccessible(true);
            sy.setAccessible(true);
            Map<String, List<Object>> client = (Map<String, List<Object>>) cf.get(null);
            String id = String.valueOf(ForgeRegistries.ITEMS.getKey(stack.getItem()));
            return "objeto=" + id + " nbt=" + stack.getTag() + " lista=" + configs().size() + "/"
                    + configs().getOrDefault(id, List.of()).size() + " cliente=" + client.size() + "/"
                    + client.getOrDefault(id, List.of()).size() + " sincronizado=" + sy.get(null)
                    + " encontrada=" + scrappable(stack);
        } catch (ReflectiveOperationException | LinkageError e) {
            return "sin datos: " + e;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, List<Object>> configs() {
        if (!loaded()) {
            return Map.of();
        }
        try {
            // La mesa lee CLIENT_CONFIGS en todo programa con pantalla (también el servidor de una partida local).
            Field f = Class.forName(PKG + "data.ScrapperDataManager")
                    .getDeclaredField(sharedList() ? "SERVER_CONFIGS" : "CLIENT_CONFIGS");
            f.setAccessible(true);
            return (Map<String, List<Object>>) f.get(null);
        } catch (ReflectiveOperationException | LinkageError e) {
            return Map.of();
        }
    }
}
