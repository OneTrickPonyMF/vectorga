package com.vectorga.gametest;

import com.vectorga.VectorgaMod;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import com.vectorga.command.VectorgaCommand;
import com.vectorga.guns.GunFireModeFix;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.vectorga.registry.ModItems;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class VectorgaGameTests {
    static final String T = "gametest/plataforma";

    @GameTest(template = T, batch = "base")
    public static void modLoaded(GameTestHelper h) {
        h.assertTrue(ModList.get().isLoaded("lostcities"), "falta Lost Cities");
        h.assertTrue(ModList.get().isLoaded("saqueadores"), "falta Saqueadores");
        h.succeed();
    }

    @GameTest(template = T, batch = "cupones")
    public static void couponStacksTo64(GameTestHelper h) {
        h.assertTrue(new ItemStack(ModItems.CUPON.get()).getMaxStackSize() == 64, "el cupón no se apila de a 64");
        h.succeed();
    }

    @GameTest(template = T, batch = "cupones")
    public static void couponCommandGivesAmount(GameTestHelper h) {
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        int given = VectorgaCommand.giveCoupons(p, 100);
        int count = p.getInventory().countItem(ModItems.CUPON.get());
        p.getInventory().clearContent();
        h.assertTrue(given == 100, "entregó " + given);
        h.assertTrue(count == 100, "en el inventario hay " + count);
        h.succeed();
    }

    @GameTest(template = T, batch = "cupones")
    public static void couponCommandDropsWhatDoesNotFit(GameTestHelper h) {
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            p.getInventory().setItem(i, new ItemStack(net.minecraft.world.item.Items.DIRT, 64));
        }
        p.getInventory().setItem(0, new ItemStack(ModItems.CUPON.get(), 60));
        Vec3 at = h.absoluteVec(new Vec3(8, 3, 8));
        p.moveTo(at.x, at.y, at.z);
        VectorgaCommand.giveCoupons(p, 10);
        int inInventory = p.getInventory().countItem(ModItems.CUPON.get());
        var box = new net.minecraft.world.phys.AABB(p.blockPosition()).inflate(4);
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, box,
                it -> it.getItem().is(ModItems.CUPON.get()));
        int dropped = drops.stream().mapToInt(it -> it.getItem().getCount()).sum();
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        p.getInventory().clearContent();
        h.assertTrue(inInventory == 64, "en el inventario: " + inInventory);
        h.assertTrue(dropped == 6, "en el piso: " + dropped);
        h.succeed();
    }

    // ---------- loot de ciudad ----------

    static final ResourceLocation COMUN = new ResourceLocation("vectorga", "chests/ciudad_comun");
    static final ResourceLocation RARO = new ResourceLocation("vectorga", "chests/ciudad_raro");
    static final Set<String> TREASURE = Set.of("minecraft:diamond", "minecraft:diamond_sword", "minecraft:emerald",
            "minecraft:gold_ingot", "minecraft:enchanted_golden_apple");

    /** Lo que da la tabla, sin las notas y casetes que agrega el loot modifier (eso se prueba aparte). */
    static List<ItemStack> roll(GameTestHelper h, ResourceLocation id) {
        return rollRaw(h, id).stream().filter(s -> !com.vectorga.notes.NoteStacks.isLore(s)).toList();
    }

    static List<ItemStack> rollRaw(GameTestHelper h, ResourceLocation id) {
        ServerLevel level = h.getLevel();
        LootTable table = level.getServer().getLootData().getLootTable(id);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(h.absolutePos(net.minecraft.core.BlockPos.ZERO)))
                .create(LootContextParamSets.CHEST);
        return table.getRandomItems(params);
    }

    static int coupons(List<ItemStack> items) {
        return items.stream().filter(s -> s.is(ModItems.CUPON.get())).mapToInt(ItemStack::getCount).sum();
    }

    static String id(Item item) {
        return String.valueOf(ForgeRegistries.ITEMS.getKey(item));
    }

    @GameTest(template = T, batch = "loot")
    public static void cityLootHasNoTreasure(GameTestHelper h) {
        for (ResourceLocation t : List.of(COMUN, RARO)) {
            for (int i = 0; i < 200; i++) {
                for (ItemStack s : roll(h, t)) {
                    h.assertTrue(!TREASURE.contains(id(s.getItem())), t + " dio " + id(s.getItem()));
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "loot")
    public static void commonLootGivesCouponsSometimes(GameTestHelper h) {
        int withCoupons = 0;
        for (int i = 0; i < 200; i++) {
            List<ItemStack> items = roll(h, COMUN);
            int c = coupons(items);
            long others = items.stream().filter(s -> !s.is(ModItems.CUPON.get())).count();
            h.assertTrue(c <= 2, "más de 2 cupones: " + c);
            h.assertTrue(others >= 3 && others <= 6, "objetos fuera de rango: " + others);
            if (c > 0) {
                withCoupons++;
            }
        }
        // 15 % de 200 = 30, desvío ~5: rango de ±3 desvíos
        h.assertTrue(withCoupons >= 15 && withCoupons <= 45, "tiradas con cupones: " + withCoupons + " de 200");
        h.succeed();
    }

    @GameTest(template = T, batch = "loot")
    public static void rareLootGivesCouponsHalfTheTime(GameTestHelper h) {
        boolean tacz = false;
        int withCoupons = 0;
        for (int i = 0; i < 200; i++) {
            List<ItemStack> items = roll(h, RARO);
            int c = coupons(items);
            h.assertTrue(c <= 4, "más de 4 cupones: " + c);
            if (c > 0) {
                withCoupons++;
            }
            tacz |= items.stream().anyMatch(s -> id(s.getItem()).startsWith("tacz:"));
        }
        // 50 % de 200 = 100, desvío ~7: rango de ±4 desvíos
        h.assertTrue(withCoupons >= 72 && withCoupons <= 128, "tiradas con cupones: " + withCoupons + " de 200");
        h.assertTrue(tacz, "ninguna tirada dio algo de TACZ");
        h.succeed();
    }

    @GameTest(template = T, batch = "loot")
    public static void chestlootOverrideWins(GameTestHelper h) {
        var res = h.getLevel().getServer().getResourceManager()
                .getResource(new ResourceLocation("lostcities", "lostcities/conditions/chestloot.json"));
        h.assertTrue(res.isPresent(), "no hay chestloot.json");
        String text;
        try (var in = res.get().open()) {
            text = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        h.assertTrue(text.contains("vectorga:chests/ciudad_comun"), "ganó el chestloot.json de Lost Cities");
        h.assertTrue(!text.contains("minecraft:chests/end_city_treasure"), "quedó un tesoro vanilla");
        h.succeed();
    }

    // ---------- cupones de saqueador ----------

    @GameTest(template = T, batch = "drops")
    public static void saqueadorDropsCoupons(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation("saqueadores", "saqueador"));
        h.assertTrue(type != null, "no está el saqueador");
        List<net.minecraft.world.entity.Entity> mobs = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            var e = type.create(level);
            Vec3 pos = h.absoluteVec(new Vec3(1.5 + 3 * (i % 5), 2, 1.5 + 3 * (i / 5)));
            e.moveTo(pos.x, pos.y, pos.z, 0F, 0F);
            level.addFreshEntity(e);
            mobs.add(e);
        }
        mobs.forEach(net.minecraft.world.entity.Entity::kill);
        var box = new net.minecraft.world.phys.AABB(h.absolutePos(net.minecraft.core.BlockPos.ZERO)).inflate(20);
        List<net.minecraft.world.entity.item.ItemEntity> drops = level.getEntitiesOfClass(
                net.minecraft.world.entity.item.ItemEntity.class, box, it -> it.getItem().is(ModItems.CUPON.get()));
        int total = drops.stream().mapToInt(it -> it.getItem().getCount()).sum();
        drops.forEach(net.minecraft.world.entity.Entity::discard);
        h.assertTrue(total > 0, "ningún saqueador soltó cupones");
        h.assertTrue(drops.stream().allMatch(it -> it.getItem().getCount() <= 3), "un saqueador soltó más de 3");
        h.assertTrue(total <= 60, "demasiados cupones: " + total);
        h.succeed();
    }

    // ---------- barriles extra ----------

    @GameTest(template = T, batch = "barriles")
    public static void fillFloorPutsBarrelsAgainstWalls(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        // habitación de 10x10 (x y z de 2 a 11) con paredes de 3 de alto sobre el piso de la plantilla (y=1)
        for (int i = 2; i <= 11; i++) {
            for (int y = 2; y <= 4; y++) {
                h.setBlock(new net.minecraft.core.BlockPos(i, y, 2), stone);
                h.setBlock(new net.minecraft.core.BlockPos(i, y, 11), stone);
                h.setBlock(new net.minecraft.core.BlockPos(2, y, i), stone);
                h.setBlock(new net.minecraft.core.BlockPos(11, y, i), stone);
            }
        }
        var door = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState();
        h.setBlock(new net.minecraft.core.BlockPos(6, 2, 2), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        h.setBlock(new net.minecraft.core.BlockPos(6, 3, 2), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        net.minecraft.core.BlockPos origin = h.absolutePos(net.minecraft.core.BlockPos.ZERO);
        int floorY = h.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0)).getY();
        com.vectorga.city.CityEvents.fillFloor(level, origin, floorY, 0, 1.0, 2, 42L);

        int barrels = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                net.minecraft.core.BlockPos rel = new net.minecraft.core.BlockPos(x, 2, z);
                if (!level.getBlockState(h.absolutePos(rel)).is(net.minecraft.world.level.block.Blocks.BARREL)) {
                    continue;
                }
                barrels++;
                boolean wall = false;
                for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    var n = level.getBlockState(h.absolutePos(rel.relative(d)));
                    wall |= n.is(net.minecraft.world.level.block.Blocks.STONE);
                    h.assertTrue(!n.is(net.minecraft.tags.BlockTags.DOORS), "barril al lado de la puerta en " + rel);
                }
                h.assertTrue(wall, "barril sin pared al lado en " + rel);
                var be = level.getBlockEntity(h.absolutePos(rel));
                h.assertTrue(be != null, "barril sin contenido en " + rel);
                String table = be.saveWithoutMetadata().getString("LootTable");
                h.assertTrue("vectorga:chests/ciudad_comun".equals(table), "tabla del barril: " + table);
            }
        }
        h.assertTrue(barrels >= 1 && barrels <= 2, "barriles: " + barrels);
        h.succeed();
    }

    // ---------- loot de muebles ----------

    @GameTest(template = T, batch = "loot")
    public static void furnitureLootIsSmall(GameTestHelper h) {
        for (String t : List.of("cocina", "oficina", "botiquin")) {
            ResourceLocation id = new ResourceLocation("vectorga", "chests/" + t);
            for (int i = 0; i < 200; i++) {
                List<ItemStack> items = roll(h, id);
                h.assertTrue(items.size() >= 1 && items.size() <= 4, t + " dio " + items.size() + " stacks");
                h.assertTrue(items.stream().noneMatch(s -> id(s.getItem()).startsWith("tacz:")), t + " dio algo de TACZ");
            }
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "loot")
    public static void officeCouponsAreRare(GameTestHelper h) {
        int with = 0;
        for (int i = 0; i < 200; i++) {
            if (coupons(roll(h, new ResourceLocation("vectorga", "chests/oficina"))) > 0) {
                with++;
            }
        }
        // 10 % de 200 = 20, desvío ~4
        h.assertTrue(with >= 8 && with <= 36, "tiradas con cupones: " + with);
        h.succeed();
    }

    @GameTest(template = T, batch = "loot")
    public static void medicineCabinetHasHealing(GameTestHelper h) {
        for (int i = 0; i < 200; i++) {
            List<ItemStack> items = roll(h, new ResourceLocation("vectorga", "chests/botiquin"));
            h.assertTrue(items.stream().allMatch(s -> id(s.getItem()).startsWith("firstaid:")
                    || s.is(net.minecraft.world.item.Items.PAPER) || s.is(net.minecraft.world.item.Items.HONEY_BOTTLE)
                    || s.is(ModItems.ALCOHOL.get()) || s.is(ModItems.TELA.get())),
                    "el botiquín dio otra cosa");
        }
        h.succeed();
    }

    // ---------- amueblado ----------

    /** Bloques vanilla en lugar de los de Refurbished y Horror Element, que no están en las pruebas. */
    static net.minecraft.world.level.block.state.BlockState vanilla(String id) {
        if (id.startsWith("horror_element_mod:")) {
            return net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState();
        }
        if (id.matches(".*(fridge|freezer|storage_cabinet|drawer)$")) {
            return net.minecraft.world.level.block.Blocks.BARREL.defaultBlockState();
        }
        if (id.matches(".*(table|chair)$")) {
            return net.minecraft.world.level.block.Blocks.CRAFTING_TABLE.defaultBlockState();
        }
        return net.minecraft.world.level.block.Blocks.FURNACE.defaultBlockState();
    }

    /** Habitación de 10x10 (x y z de 2 a 11) con paredes de piedra de 3 de alto y una puerta en (6, 2, 2). */
    static void buildRoom(GameTestHelper h) {
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        for (int i = 2; i <= 11; i++) {
            for (int y = 2; y <= 4; y++) {
                h.setBlock(new net.minecraft.core.BlockPos(i, y, 2), stone);
                h.setBlock(new net.minecraft.core.BlockPos(i, y, 11), stone);
                h.setBlock(new net.minecraft.core.BlockPos(2, y, i), stone);
                h.setBlock(new net.minecraft.core.BlockPos(11, y, i), stone);
            }
        }
        var door = net.minecraft.world.level.block.Blocks.OAK_DOOR.defaultBlockState();
        h.setBlock(new net.minecraft.core.BlockPos(6, 2, 2), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER));
        h.setBlock(new net.minecraft.core.BlockPos(6, 3, 2), door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /** Amuebla probando semillas hasta que salga un ambiente con muebles; devuelve cuántos puso. */
    static int furnishSomething(GameTestHelper h,
                                java.util.function.Function<String, net.minecraft.world.level.block.state.BlockState> resolver) {
        net.minecraft.core.BlockPos origin = h.absolutePos(net.minecraft.core.BlockPos.ZERO);
        int floorY = h.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0)).getY();
        int placed = 0;
        for (long seed = 1; seed <= 40 && placed == 0; seed++) {
            placed = com.vectorga.city.FurnishingPlacer.furnish(h.getLevel(), origin, floorY, 3, seed, resolver);
        }
        return placed;
    }

    @GameTest(template = T, batch = "amueblado")
    public static void furnishPlacesAgainstWalls(GameTestHelper h) {
        buildRoom(h);
        int placed = furnishSomething(h, VectorgaGameTests::vanilla);
        h.assertTrue(placed >= 3 && placed <= 6, "muebles: " + placed);
        ServerLevel level = h.getLevel();
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                net.minecraft.core.BlockPos rel = new net.minecraft.core.BlockPos(x, 2, z);
                var state = level.getBlockState(h.absolutePos(rel));
                boolean furnace = state.is(net.minecraft.world.level.block.Blocks.FURNACE);
                boolean barrel = state.is(net.minecraft.world.level.block.Blocks.BARREL);
                if (!furnace && !barrel && !state.is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE)) {
                    continue;
                }
                for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    h.assertTrue(!level.getBlockState(h.absolutePos(rel.relative(d))).is(net.minecraft.tags.BlockTags.DOORS),
                            "mueble al lado de la puerta en " + rel);
                }
                if (furnace) {
                    var facing = state.getValue(net.minecraft.world.level.block.FurnaceBlock.FACING);
                    // El horno hace de mueble de Refurbished: su "facing" apunta a la pared porque el frente de
                    // esos muebles es el lado contrario (Furnishing.frontOppositeToFacing).
                    h.assertTrue(level.getBlockState(h.absolutePos(rel.relative(facing)))
                            .is(net.minecraft.world.level.block.Blocks.STONE), "mueble de espaldas a la habitación en " + rel);
                }
                if (barrel) {
                    String table = level.getBlockEntity(h.absolutePos(rel)).saveWithoutMetadata().getString("LootTable");
                    h.assertTrue(table.startsWith("vectorga:chests/") && !table.contains("ciudad"), "tabla del mueble: " + table);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "amueblado")
    public static void missingBlocksAreSkipped(GameTestHelper h) {
        buildRoom(h);
        h.assertTrue(furnishSomething(h, id -> null) == 0, "puso muebles sin bloques");
        h.succeed();
    }

    @GameTest(template = T, batch = "amueblado")
    public static void barrelsNeverReplaceFurniture(GameTestHelper h) {
        buildRoom(h);
        furnishSomething(h, VectorgaGameTests::vanilla);
        ServerLevel level = h.getLevel();
        java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> before = new java.util.HashMap<>();
        for (int x = 3; x <= 10; x++) {
            for (int z = 3; z <= 10; z++) {
                var p = h.absolutePos(new net.minecraft.core.BlockPos(x, 2, z));
                if (!level.getBlockState(p).isAir()) {
                    before.put(p, level.getBlockState(p));
                }
            }
        }
        net.minecraft.core.BlockPos origin = h.absolutePos(net.minecraft.core.BlockPos.ZERO);
        int floorY = h.absolutePos(new net.minecraft.core.BlockPos(0, 1, 0)).getY();
        com.vectorga.city.CityEvents.fillFloor(level, origin, floorY, 3, 1.0, 2, 7L);
        before.forEach((p, s) -> h.assertTrue(level.getBlockState(p).equals(s), "un barril pisó un mueble en " + p));
        h.succeed();
    }

    private static ItemStack gunWithTag(String snbt) {
        ItemStack gun = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun")));
        try {
            gun.setTag(net.minecraft.nbt.TagParser.parseTag(snbt));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        return gun;
    }

    @GameTest(template = T, batch = "armas")
    public static void gunWithoutModeGetsOne(GameTestHelper h) {
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        p.getInventory().setItem(5, gunWithTag("{GunId:\"tacz:glock_17\"}"));
        p.getInventory().setItem(6, gunWithTag("{GunId:\"tacz:glock_17\",GunFireMode:\"UNKNOWN\"}"));
        int fixed = GunFireModeFix.fixInventory(p.getInventory());
        ItemStack a = p.getInventory().getItem(5);
        ItemStack b = p.getInventory().getItem(6);
        FireMode ma = IGun.getIGunOrNull(a).getFireMode(a);
        FireMode mb = IGun.getIGunOrNull(b).getFireMode(b);
        p.getInventory().clearContent();
        h.assertTrue(fixed == 2, "arregló " + fixed);
        h.assertTrue(ma != FireMode.UNKNOWN, "sin etiqueta quedó en " + ma);
        h.assertTrue(mb != FireMode.UNKNOWN, "con UNKNOWN quedó en " + mb);
        h.succeed();
    }

    @GameTest(template = T, batch = "armas")
    public static void gunWithModeIsLeftAlone(GameTestHelper h) {
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        p.getInventory().clearContent();
        p.getInventory().setItem(0, gunWithTag("{GunId:\"tacz:glock_17\",GunFireMode:\"AUTO\"}"));
        p.getInventory().setItem(1, new ItemStack(net.minecraft.world.item.Items.DIRT, 5));
        int fixed = GunFireModeFix.fixInventory(p.getInventory());
        String mode = p.getInventory().getItem(0).getTag().getString("GunFireMode");
        boolean dirtClean = p.getInventory().getItem(1).getTag() == null;
        p.getInventory().clearContent();
        h.assertTrue(fixed == 0, "arregló " + fixed);
        h.assertTrue("AUTO".equals(mode), "el modo cambió a " + mode);
        h.assertTrue(dirtClean, "le puso etiqueta a la tierra");
        h.succeed();
    }

    // ---------- Parte 3a: comercio ----------

    @GameTest(template = T, batch = "comercio_datos")
    public static void tradeDataLoads(GameTestHelper h) {
        com.vectorga.trade.TradeData general = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.GENERAL);
        h.assertTrue(!general.sells().isEmpty(), "el general no vende nada");
        h.assertTrue(!general.buys().isEmpty(), "el general no compra nada");
        for (com.vectorga.trade.TradeData.Offer o : general.sells()) {
            if (o.kind().equals("item") && o.id().startsWith("minecraft:")) {
                h.assertTrue(!com.vectorga.trade.OfferStacks.stack(o).isEmpty(), "oferta vacía " + o.id());
            }
        }
        com.vectorga.trade.TradeData armero = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.ARMERO);
        ItemStack gun = ItemStack.EMPTY;
        ItemStack ammo = ItemStack.EMPTY;
        for (com.vectorga.trade.TradeData.Offer o : armero.sells()) {
            if (o.kind().equals("arma") && gun.isEmpty()) {
                gun = com.vectorga.trade.OfferStacks.stack(o);
            }
            if (o.kind().equals("municion_de") && ammo.isEmpty()) {
                ammo = com.vectorga.trade.OfferStacks.stack(o);
            }
        }
        h.assertTrue(!gun.isEmpty(), "el armero no vende armas");
        h.assertTrue(IGun.getIGunOrNull(gun).getFireMode(gun) != FireMode.UNKNOWN, "arma sin modo de disparo");
        h.assertTrue(!ammo.isEmpty() && ammo.getTag() != null && ammo.getTag().contains("AmmoId"), "munición sin calibre");
        // La munición que vende coincide con la que compra del mismo calibre.
        h.assertTrue(com.vectorga.trade.OfferStacks.matches(armero.sells().stream()
                .filter(o -> o.kind().equals("municion_de")).findFirst().get(), ammo), "la munición no coincide");
        h.succeed();
    }

    @GameTest(template = T, batch = "comerciante")
    public static void traderIgnoresDamage(GameTestHelper h) {
        com.vectorga.entity.TraderEntity t = h.spawn(com.vectorga.registry.ModEntities.COMERCIANTE.get(),
                new BlockPos(4, 2, 4));
        t.setRole(com.vectorga.trade.TraderRole.MEDICO);
        FakePlayer p = FakePlayerFactory.getMinecraft(h.getLevel());
        t.hurt(h.getLevel().damageSources().playerAttack(p), 50F);
        t.hurt(h.getLevel().damageSources().generic(), 1000F);
        h.assertTrue(t.isAlive(), "el comerciante murió");
        h.assertTrue(t.getHealth() == t.getMaxHealth(), "perdió vida: " + t.getHealth());
        h.assertTrue(t.role() == com.vectorga.trade.TraderRole.MEDICO, "rol " + t.role());
        t.kill();
        h.assertTrue(!t.isAlive(), "/kill no lo saca");
        h.succeed();
    }

    @GameTest(template = T, batch = "comerciante", timeoutTicks = 80)
    public static void traderDoesNotMove(GameTestHelper h) {
        com.vectorga.entity.TraderEntity t = h.spawn(com.vectorga.registry.ModEntities.COMERCIANTE.get(),
                new BlockPos(4, 2, 4));
        net.minecraft.world.phys.Vec3 start = t.position();
        net.minecraft.world.entity.monster.Zombie z = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE,
                new BlockPos(4, 2, 4));
        h.runAfterDelay(40, () -> {
            double moved = t.position().distanceTo(start);
            z.discard();
            t.discard();
            h.assertTrue(moved < 0.1, "se movió " + moved);
            h.succeed();
        });
    }

    /** Centro para un puesto de prueba: 48 bloques al este de la plataforma, en una tanda que corre sola. */
    static BlockPos outpostSpot(GameTestHelper h) {
        BlockPos spot = h.absolutePos(new BlockPos(8, 1, 8)).offset(48, 0, 0);
        // En el servidor de pruebas nadie está cerca: sin cargar los chunks, las entidades del puesto no se ven ni
        // se mueven (en el juego los cargan los jugadores que están cerca).
        forceChunks(h, spot, true);
        return spot;
    }

    /**
     * Fuerza los chunks del puesto de prueba y corre {@code body} recién cuando sus entidades son accesibles: en un
     * chunk recién forzado, lo que se agrega el mismo tick no se ve hasta que el chunk pasa a "entity ticking".
     */
    static void outpostReady(GameTestHelper h, Runnable body) {
        BlockPos spot = h.absolutePos(new BlockPos(8, 1, 8)).offset(48, 0, 0);
        forceChunks(h, spot, true);
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                h.getLevel().getChunk((spot.getX() >> 4) + dx, (spot.getZ() >> 4) + dz);
            }
        }
        waitEntityTicking(h, spot, 0, body);
    }

    private static void waitEntityTicking(GameTestHelper h, BlockPos spot, int waited, Runnable body) {
        boolean ready = true;
        for (int dx = -3; dx <= 3 && ready; dx++) {
            for (int dz = -3; dz <= 3 && ready; dz++) {
                ready = h.getLevel().isPositionEntityTicking(spot.offset(dx * 16, 0, dz * 16));
            }
        }
        if (ready || waited >= 150) {
            if (!ready) {
                VectorgaMod.LOGGER.warn("Prueba {}: los chunks del puesto no terminaron de cargar en {} ticks",
                        h.getTestInfo().getTestName(), waited);
            }
            body.run();
        } else {
            h.runAfterDelay(1, () -> waitEntityTicking(h, spot, waited + 1, body));
        }
    }

    static void forceChunks(GameTestHelper h, BlockPos spot, boolean force) {
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                h.getLevel().setChunkForced((spot.getX() >> 4) + dx, (spot.getZ() >> 4) + dz, force);
            }
        }
    }

    /** Borra el puesto de la prueba: sus comerciantes, el registro y los bloques. */
    static void removeOutpost(GameTestHelper h, com.vectorga.outpost.Outpost o) {
        net.minecraft.server.level.ServerLevel level = h.getLevel();
        for (com.vectorga.entity.TraderEntity t : level.getEntitiesOfClass(com.vectorga.entity.TraderEntity.class,
                new net.minecraft.world.phys.AABB(o.center()).inflate(40))) {
            t.discard();
        }
        com.vectorga.outpost.OutpostData.get(level).remove(o.id());
        BlockPos c = o.center();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-17, -9, -17), c.offset(17, 12, 17))) {
            level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        forceChunks(h, c, false);
    }

    static java.util.Set<com.vectorga.trade.TraderRole> roles(GameTestHelper h, com.vectorga.outpost.Outpost o) {
        java.util.Set<com.vectorga.trade.TraderRole> out = java.util.EnumSet.noneOf(com.vectorga.trade.TraderRole.class);
        for (com.vectorga.entity.TraderEntity t : h.getLevel().getEntitiesOfClass(com.vectorga.entity.TraderEntity.class,
                new net.minecraft.world.phys.AABB(o.center()).inflate(40))) {
            if (t.outpostId() == o.id()) {
                out.add(t.role());
            }
        }
        return out;
    }

    @GameTest(template = T, batch = "puesto_fedra", timeoutTicks = 250)
    public static void placeFedraSpawnsThreeTraders(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.FEDRA);
            java.util.Set<com.vectorga.trade.TraderRole> r = roles(h, o);
            boolean registered = com.vectorga.outpost.OutpostData.get(h.getLevel()).all().stream()
                    .anyMatch(x -> x.id() == o.id());
            boolean exitOutside = !com.vectorga.outpost.SafeZone.inside(o.center().getX(), o.center().getZ(),
                    o.exit().getX(), o.exit().getZ(), 24);
            boolean noMarkers = BlockPos.betweenClosedStream(o.center().offset(-16, -1, -16), o.center().offset(16, 3, 16))
                    .noneMatch(p -> h.getLevel().getBlockState(p).is(net.minecraft.world.level.block.Blocks.STRUCTURE_BLOCK));
            removeOutpost(h, o);
            h.assertTrue(registered, "el puesto no quedó registrado");
            h.assertTrue(r.equals(java.util.EnumSet.allOf(com.vectorga.trade.TraderRole.class)), "roles " + r);
            h.assertTrue(exitOutside, "la salida queda adentro de la zona: " + o.exit());
            h.assertTrue(noMarkers, "quedaron marcadores");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "puesto_luciernagas", timeoutTicks = 250)
    public static void placeLuciernagasSpawnsGeneral(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            java.util.Set<com.vectorga.trade.TraderRole> r = roles(h, o);
            removeOutpost(h, o);
            h.assertTrue(r.equals(java.util.EnumSet.of(com.vectorga.trade.TraderRole.GENERAL)), "roles " + r);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "puesto_reponer", timeoutTicks = 250)
    public static void restockRespawnsMissingTraders(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.FEDRA);
            h.getLevel().getEntitiesOfClass(com.vectorga.entity.TraderEntity.class,
                    new net.minecraft.world.phys.AABB(o.center()).inflate(40)).get(0).discard();
            int back = com.vectorga.outpost.OutpostPlacer.respawnMissingTraders(h.getLevel(), o);
            int now = roles(h, o).size();
            removeOutpost(h, o);
            h.assertTrue(back == 1, "volvió a poner " + back);
            h.assertTrue(now == 3, "hay " + now + " roles");
            h.succeed();
        });
    }

    private static final java.util.concurrent.atomic.AtomicInteger PLAYERS = new java.util.concurrent.atomic.AtomicInteger();

    /** Jugador real (en la lista de jugadores) en la posición absoluta dada. */
    static net.minecraft.server.level.ServerPlayer realPlayer(GameTestHelper h, net.minecraft.world.phys.Vec3 abs,
                                                              boolean creative) {
        net.minecraft.server.level.ServerLevel level = h.getLevel();
        net.minecraft.server.level.ServerPlayer p = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "prueba" + PLAYERS.incrementAndGet()));
        net.minecraft.network.Connection connection = new net.minecraft.network.Connection(
                net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        io.netty.channel.embedded.EmbeddedChannel channel = new io.netty.channel.embedded.EmbeddedChannel(connection);
        channel.attr(net.minecraft.network.Connection.ATTRIBUTE_PROTOCOL).set(net.minecraft.network.ConnectionProtocol.PLAY);
        level.getServer().getPlayerList().placeNewPlayer(connection, p);
        p.setGameMode(creative ? net.minecraft.world.level.GameType.CREATIVE : net.minecraft.world.level.GameType.SURVIVAL);
        p.teleportTo(level, abs.x, abs.y, abs.z, 0F, 0F);
        return p;
    }

    static void removePlayer(GameTestHelper h, net.minecraft.server.level.ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    static net.minecraft.world.phys.Vec3 inZone(com.vectorga.outpost.Outpost o, double dx, double dz) {
        return new net.minecraft.world.phys.Vec3(o.center().getX() + 0.5 + dx, o.center().getY(), o.center().getZ() + 0.5 + dz);
    }

    @GameTest(template = T, batch = "zona_dano", timeoutTicks = 250)
    public static void damageBlockedInZone(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.world.entity.animal.Pig inside = net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());
            net.minecraft.world.phys.Vec3 a = inZone(o, 6, 0);
            inside.moveTo(a.x, a.y, a.z);
            h.getLevel().addFreshEntity(inside);
            net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
            net.minecraft.world.phys.Vec3 b = inZone(o, 40, 0);
            z.moveTo(b.x, b.y, b.z);
            h.getLevel().addFreshEntity(z);
            net.minecraft.server.level.ServerPlayer p = realPlayer(h, inZone(o, 3, 0), false);
            net.minecraft.world.entity.animal.Pig outside = net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());
            net.minecraft.world.phys.Vec3 c = inZone(o, 30, 0);
            outside.moveTo(c.x, c.y, c.z);
            h.getLevel().addFreshEntity(outside);
            float before = inside.getHealth();
            inside.hurt(h.getLevel().damageSources().mobAttack(z), 4F);
            p.hurt(h.getLevel().damageSources().mobAttack(z), 4F);
            outside.hurt(h.getLevel().damageSources().playerAttack(p), 4F);
            boolean insideSafe = inside.getHealth() == before;
            boolean playerSafe = p.getHealth() == p.getMaxHealth();
            boolean outsideSafe = outside.getHealth() == outside.getMaxHealth();
            removePlayer(h, p);
            inside.discard();
            outside.discard();
            z.discard();
            removeOutpost(h, o);
            h.assertTrue(insideSafe, "el animal de adentro recibió daño");
            h.assertTrue(playerSafe, "el jugador de adentro recibió daño");
            h.assertTrue(outsideSafe, "el jugador de adentro hizo daño afuera");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "zona_bloques", timeoutTicks = 250)
    public static void breakBlockedInZone(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            BlockPos wall = o.center().offset(-7, 1, -9);
            net.minecraft.server.level.ServerPlayer survival = realPlayer(h, inZone(o, 2, 2), false);
            net.minecraft.server.level.ServerPlayer admin = realPlayer(h, inZone(o, 2, 3), true);
            net.minecraftforge.event.level.BlockEvent.BreakEvent e1 = new net.minecraftforge.event.level.BlockEvent.BreakEvent(
                    h.getLevel(), wall, h.getLevel().getBlockState(wall), survival);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e1);
            net.minecraftforge.event.level.BlockEvent.BreakEvent e2 = new net.minecraftforge.event.level.BlockEvent.BreakEvent(
                    h.getLevel(), wall, h.getLevel().getBlockState(wall), admin);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(e2);
            removePlayer(h, survival);
            removePlayer(h, admin);
            removeOutpost(h, o);
            h.assertTrue(e1.isCanceled(), "un jugador común rompió el puesto");
            h.assertTrue(!e2.isCanceled(), "el administrador en creativo no pudo romper");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "zona_monstruos", timeoutTicks = 250)
    public static void monsterPushedOut(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
            net.minecraft.world.phys.Vec3 a = inZone(o, 0, 14);
            z.moveTo(a.x, a.y, a.z);
            z.setNoAi(true);
            h.getLevel().addFreshEntity(z);
            h.runAfterDelay(45, () -> {
                double d = Math.sqrt(Math.pow(z.getX() - o.center().getX() - 0.5, 2) + Math.pow(z.getZ() - o.center().getZ() - 0.5, 2));
                z.discard();
                removeOutpost(h, o);
                h.assertTrue(d > 24, "el zombi sigue adentro, a " + d);
                h.succeed();
            });
        });
    }

    @GameTest(template = T, batch = "zona_cierre", timeoutTicks = 250)
    public static void closedOutpostMovesPlayersOut(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            long time = h.getLevel().getDayTime();
            net.minecraft.server.level.ServerPlayer p = realPlayer(h, inZone(o, 1, 1), false);
            h.getLevel().setDayTime(16500);
            h.runAfterDelay(45, () -> {
                double d = p.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(o.exit()));
                removePlayer(h, p);
                h.getLevel().setDayTime(time);
                removeOutpost(h, o);
                h.assertTrue(d < 2, "el jugador no salió: está a " + d + " de la salida");
                h.succeed();
            });
        });
    }

    @GameTest(template = T, batch = "zona_saqueadores", timeoutTicks = 250)
    public static void saqueadoresIgnorePlayersInZone(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            long time = h.getLevel().getDayTime();
            h.getLevel().setDayTime(6000);
            net.minecraft.server.level.ServerPlayer p = realPlayer(h, inZone(o, 0, 20), false);
            com.saqueadores.entity.SaqueadorEntity s = com.saqueadores.registry.ModEntities.SAQUEADOR.get().create(h.getLevel());
            net.minecraft.world.phys.Vec3 a = inZone(o, 0, 28);
            s.moveTo(a.x, p.getY(), a.z, 180F, 0F);
            s.setFrozenForTest(true);
            s.setYHeadRot(180F);
            s.setYBodyRot(180F);
            h.getLevel().addFreshEntity(s);
            h.runAfterDelay(100, () -> {
                boolean targeted = s.state() != com.saqueadores.awareness.AwarenessState.TRANQUILO;
                removePlayer(h, p);
                s.discard();
                h.getLevel().setDayTime(time);
                removeOutpost(h, o);
                h.assertTrue(!targeted, "el saqueador apuntó al jugador de la zona");
                h.succeed();
            });
        });
    }

    // ---------- Comercio ----------

    static net.minecraft.server.level.ServerPlayer shopper(GameTestHelper h, com.vectorga.outpost.Outpost o,
                                                           com.vectorga.trade.TraderRole role, int coupons) {
        BlockPos spot = o.traderSpots().get(role);
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, net.minecraft.world.phys.Vec3.atBottomCenterOf(spot)
                .add(0, 0, 2), false);
        p.getInventory().clearContent();
        if (coupons > 0) {
            p.getInventory().add(new ItemStack(ModItems.CUPON.get(), coupons));
        }
        return p;
    }

    static int count(net.minecraft.server.level.ServerPlayer p, Item item) {
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (st.is(item)) {
                n += st.getCount();
            }
        }
        return n;
    }

    static com.vectorga.outpost.Outpost openOutpost(GameTestHelper h, com.vectorga.outpost.Variant v) {
        h.getLevel().setDayTime(1000);
        return com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h), v);
    }

    @GameTest(template = T, batch = "comercio_comprar", timeoutTicks = 250)
    public static void buyRemovesCouponsAndStock(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            int before = com.vectorga.trade.TradeService.stockLeft(h.getLevel(), o, com.vectorga.trade.TraderRole.GENERAL, true, 0);
            com.vectorga.trade.TradeMath.Result r = com.vectorga.trade.TradeService.buy(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            int after = com.vectorga.trade.TradeService.stockLeft(h.getLevel(), o, com.vectorga.trade.TraderRole.GENERAL, true, 0);
            int coupons = count(p, ModItems.CUPON.get());
            int bread = count(p, net.minecraft.world.item.Items.BREAD);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(r == com.vectorga.trade.TradeMath.Result.OK, "resultado " + r);
            h.assertTrue(coupons == 8, "cupones " + coupons);
            h.assertTrue(bread == 2, "pan " + bread);
            h.assertTrue(before == 16 && after == 15, "stock " + before + " -> " + after);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_sin_cupones", timeoutTicks = 250)
    public static void buyWithoutCouponsFails(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 1);
            com.vectorga.trade.TradeMath.Result r = com.vectorga.trade.TradeService.buy(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            int coupons = count(p, ModItems.CUPON.get());
            int bread = count(p, net.minecraft.world.item.Items.BREAD);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(r == com.vectorga.trade.TradeMath.Result.SIN_CUPONES, "resultado " + r);
            h.assertTrue(coupons == 1 && bread == 0, "cambió el inventario: " + coupons + " cupones, " + bread + " pan");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_lleno", timeoutTicks = 250)
    public static void buyWithFullInventoryDrops(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            for (int i = 0; i < 36; i++) {
                if (p.getInventory().getItem(i).isEmpty()) {
                    p.getInventory().setItem(i, new ItemStack(net.minecraft.world.item.Items.DIRT, 64));
                }
            }
            com.vectorga.trade.TradeMath.Result r = com.vectorga.trade.TradeService.buy(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            boolean dropped = !h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    p.getBoundingBox().inflate(4), e -> e.getItem().is(net.minecraft.world.item.Items.BREAD)).isEmpty();
            h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(4))
                    .forEach(net.minecraft.world.entity.Entity::discard);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(r == com.vectorga.trade.TradeMath.Result.OK, "resultado " + r);
            h.assertTrue(dropped, "el pan no cayó al piso");
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_ultimo", timeoutTicks = 250)
    public static void lastLotSellsOnce(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            com.vectorga.outpost.OutpostData.get(h.getLevel()).stock(o.id()).take("general/vende/0", 15,
                    com.vectorga.outpost.OutpostSchedule.day(h.getLevel().getDayTime()));
            net.minecraft.server.level.ServerPlayer a = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            net.minecraft.server.level.ServerPlayer b = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            com.vectorga.trade.TradeMath.Result ra = com.vectorga.trade.TradeService.buy(a, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            com.vectorga.trade.TradeMath.Result rb = com.vectorga.trade.TradeService.buy(b, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            int paid = 20 - count(a, ModItems.CUPON.get()) - count(b, ModItems.CUPON.get());
            removePlayer(h, a);
            removePlayer(h, b);
            removeOutpost(h, o);
            h.assertTrue(ra == com.vectorga.trade.TradeMath.Result.OK, "primero " + ra);
            h.assertTrue(rb == com.vectorga.trade.TradeMath.Result.SIN_STOCK, "segundo " + rb);
            h.assertTrue(paid == 2, "se cobraron " + paid);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_tope", timeoutTicks = 250)
    public static void sellRespectsCap(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            for (int i = 0; i < 3; i++) {
                p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.ROTTEN_FLESH, 64));
            }
            int ok = 0;
            com.vectorga.trade.TradeMath.Result last = null;
            for (int i = 0; i < 9; i++) {
                last = com.vectorga.trade.TradeService.sell(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
                if (last == com.vectorga.trade.TradeMath.Result.OK) {
                    ok++;
                }
            }
            int coupons = count(p, ModItems.CUPON.get());
            int flesh = count(p, net.minecraft.world.item.Items.ROTTEN_FLESH);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(ok == 8, "vendió " + ok + " lotes");
            h.assertTrue(last == com.vectorga.trade.TradeMath.Result.TOPE, "la novena dio " + last);
            h.assertTrue(coupons == 8, "cupones " + coupons);
            h.assertTrue(flesh == 192 - 128, "carne " + flesh);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_calibre", timeoutTicks = 250)
    public static void sellAmmoMatchesCaliber(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.FEDRA);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.ARMERO, 0);
            com.vectorga.trade.TradeData armero = com.vectorga.trade.TradeDataLoader.get(com.vectorga.trade.TraderRole.ARMERO);
            com.vectorga.trade.TradeData.Offer glock = armero.buys().get(0);
            com.vectorga.trade.TradeData.Offer other = armero.buys().stream()
                    .filter(x -> x.kind().equals("municion_de") && !com.vectorga.trade.OfferStacks.matches(glock,
                            com.vectorga.trade.OfferStacks.stack(x))).findFirst().get();
            p.getInventory().add(com.vectorga.trade.OfferStacks.stack(other));
            com.vectorga.trade.TradeMath.Result wrong = com.vectorga.trade.TradeService.sell(p, o, com.vectorga.trade.TraderRole.ARMERO, 0);
            p.getInventory().add(com.vectorga.trade.OfferStacks.stack(glock));
            com.vectorga.trade.TradeMath.Result right = com.vectorga.trade.TradeService.sell(p, o, com.vectorga.trade.TraderRole.ARMERO, 0);
            String why = "abierto=" + com.vectorga.trade.TradeService.isOpen(h.getLevel()) + " hora=" + h.getLevel().getDayTime()
                    + " comerciantes=" + h.getLevel().getEntitiesOfClass(com.vectorga.entity.TraderEntity.class,
                            p.getBoundingBox().inflate(40)).stream().map(t -> t.role() + "#" + t.outpostId() + "@"
                            + (int) Math.sqrt(t.distanceToSqr(p))).toList() + " puesto=" + o.id();
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(wrong == com.vectorga.trade.TradeMath.Result.SIN_OBJETOS, "otro calibre dio " + wrong + " (" + why + ")");
            h.assertTrue(right == com.vectorga.trade.TradeMath.Result.OK, "el calibre correcto dio " + right);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_cerrado", timeoutTicks = 250)
    public static void tradeFailsWhenClosed(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            long time = h.getLevel().getDayTime();
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            h.getLevel().setDayTime(17000);
            com.vectorga.trade.TradeMath.Result r = com.vectorga.trade.TradeService.buy(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            h.getLevel().setDayTime(time);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(r == com.vectorga.trade.TradeMath.Result.CERRADO, "resultado " + r);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "comercio_reponer", timeoutTicks = 250)
    public static void restockAfterThreeDays(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            long time = h.getLevel().getDayTime();
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 10);
            com.vectorga.trade.TradeService.buy(p, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            int mid = com.vectorga.trade.TradeService.stockLeft(h.getLevel(), o, com.vectorga.trade.TraderRole.GENERAL, true, 0);
            h.getLevel().setDayTime(time + 3 * 24000L);
            int later = com.vectorga.trade.TradeService.stockLeft(h.getLevel(), o, com.vectorga.trade.TraderRole.GENERAL, true, 0);
            h.getLevel().setDayTime(time);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(mid == 15, "después de comprar " + mid);
            h.assertTrue(later == 16, "3 días después " + later);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "zona_kill", timeoutTicks = 250)
    public static void killWorksInZone(GameTestHelper h) {
        outpostReady(h, () -> {
            // La zona segura frena el daño, pero /kill y caer al vacío tienen que seguir funcionando (para administrar).
            com.vectorga.outpost.Outpost o = com.vectorga.outpost.OutpostPlacer.place(h.getLevel(), outpostSpot(h),
                    com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.world.entity.animal.Pig pig = net.minecraft.world.entity.EntityType.PIG.create(h.getLevel());
            net.minecraft.world.phys.Vec3 a = inZone(o, 5, 0);
            pig.moveTo(a.x, a.y, a.z);
            h.getLevel().addFreshEntity(pig);
            pig.kill();
            boolean dead = !pig.isAlive();
            pig.discard();
            removeOutpost(h, o);
            h.assertTrue(dead, "/kill no funciona dentro de la zona");
            h.succeed();
        });
    }

    // ---------- Edificios propios: loot temático ----------

    static final String[] OWN = {"almacen", "farmacia", "estacionamiento", "comisaria", "armeria", "supermercado", "hospital"};

    @GameTest(template = T, batch = "edificios_loot")
    public static void ownBuildingLootTablesLoad(GameTestHelper h) {
        for (String b : OWN) {
            ResourceLocation id = new ResourceLocation(VectorgaMod.MOD_ID, "chests/" + b);
            h.assertTrue(h.getLevel().getServer().getLootData().getLootTable(id) != LootTable.EMPTY, "falta la tabla " + b);
            int items = 0;
            for (int i = 0; i < 20; i++) {
                items += roll(h, id).size();
            }
            h.assertTrue(items > 0, b + " no dio nada en 20 tiradas");
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "edificios_loot")
    public static void pharmacyGivesHealing(GameTestHelper h) {
        boolean healing = false;
        for (int i = 0; i < 50 && !healing; i++) {
            for (ItemStack s : roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/farmacia"))) {
                String id = ForgeRegistries.ITEMS.getKey(s.getItem()).toString();
                healing |= id.startsWith("firstaid:") || id.equals("minecraft:paper") || id.equals("minecraft:honey_bottle");
            }
        }
        h.assertTrue(healing, "la farmacia no dio curaciones en 50 tiradas");
        h.succeed();
    }

    @GameTest(template = T, batch = "edificios_loot")
    public static void armoryGivesAmmo(GameTestHelper h) {
        boolean ammo = false;
        for (int i = 0; i < 50 && !ammo; i++) {
            for (ItemStack s : roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/armeria"))) {
                ammo |= ForgeRegistries.ITEMS.getKey(s.getItem()).toString().equals("tacz:ammo");
            }
        }
        h.assertTrue(ammo, "la armería no dio munición en 50 tiradas");
        h.succeed();
    }

    @GameTest(template = T, batch = "edificios_loot")
    public static void noTreasureInOwnBuildings(GameTestHelper h) {
        Set<Item> treasure = Set.of(net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.EMERALD,
                net.minecraft.world.item.Items.GOLD_INGOT, net.minecraft.world.item.Items.ENCHANTED_BOOK,
                net.minecraft.world.item.Items.DIAMOND_SWORD);
        for (String b : OWN) {
            for (int i = 0; i < 200; i++) {
                for (ItemStack s : roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/" + b))) {
                    h.assertTrue(!treasure.contains(s.getItem()), b + " dio " + s);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "edificios_comando")
    public static void ownBuildingCommandRuns(GameTestHelper h) {
        net.minecraft.commands.CommandSourceStack src = h.getLevel().getServer().createCommandSourceStack()
                .withPosition(Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2)))).withLevel(h.getLevel())
                .withPermission(2).withSuppressedOutput();
        int r = h.getLevel().getServer().getCommands().performPrefixedCommand(src, "vectorga edificios 4");
        h.assertTrue(r >= 0, "el comando falló");
        h.succeed();
    }

    @GameTest(template = T, batch = "edificios_ambientes")
    public static void ownRoomsSkipMissingMods(GameTestHelper h) {
        // En CI no están Refurbished, Supplementaries ni Farmer's Delight: el ambiente no pone nada inexistente
        // y no falla.
        BlockPos origin = h.absolutePos(new BlockPos(0, 0, 0));
        int placed = com.vectorga.city.FurnishingPlacer.furnish(h.getLevel(), origin, origin.getY(), 0, 42L,
                com.vectorga.city.FurnishingPlacer.REGISTRY, com.vectorga.city.Furnishing.Room.FARMACIA);
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(0, 1, 0), origin.offset(15, 2, 15))) {
            String id = ForgeRegistries.BLOCKS.getKey(h.getLevel().getBlockState(p).getBlock()).toString();
            h.assertTrue(!id.startsWith("supplementaries:") || ModList.get().isLoaded("supplementaries"), "puso " + id);
        }
        h.assertTrue(placed >= 0, "falló");
        h.succeed();
    }

    // ---------- Encargos ----------

    @GameTest(template = T, batch = "encargos_datos")
    public static void infectedTagLoads(GameTestHelper h) {
        net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> tag = net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ENTITY_TYPE, new ResourceLocation(VectorgaMod.MOD_ID, "infectados"));
        h.assertTrue(net.minecraft.world.entity.EntityType.ZOMBIE.is(tag), "el zombi no está en vectorga:infectados");
        h.assertTrue(!net.minecraft.world.entity.EntityType.PIG.is(tag), "el chancho está en vectorga:infectados");
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_datos")
    public static void conseguirDataLoads(GameTestHelper h) {
        java.util.List<com.vectorga.trade.TradeData.Offer> pedidos = com.vectorga.jobs.JobRequests.get();
        long valid = pedidos.stream().filter(o -> !com.vectorga.trade.OfferStacks.stack(o).isEmpty()).count();
        h.assertTrue(valid >= 4, "pedidos válidos: " + valid + " de " + pedidos.size());
        h.succeed();
    }

    static com.vectorga.jobs.Job job(com.vectorga.jobs.JobType type, String target, int amount, int reward,
                                     com.vectorga.jobs.Job.State state) {
        return new com.vectorga.jobs.Job(0, type, target, amount, reward, null, state, 0);
    }

    @GameTest(template = T, batch = "encargos_dia")
    public static void jobsRenewOnNewDay(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
        long today = com.vectorga.jobs.JobData.today();
        int first = data.jobsFor(p).jobs.size();
        data.setDay(p.getUUID(), today - 1);
        com.vectorga.jobs.JobData.PlayerJobs pj = data.jobsFor(p);
        removePlayer(h, p);
        h.assertTrue(first == 3, "encargos " + first);
        h.assertTrue(pj.day == today, "no se renovó: día " + pj.day);
        h.assertTrue(pj.jobs.stream().allMatch(j -> j.state() == com.vectorga.jobs.Job.State.OFRECIDO), "quedaron viejos");
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_comando")
    public static void renewCommandWorks(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        net.minecraft.commands.CommandSourceStack src = h.getLevel().getServer().createCommandSourceStack()
                .withPermission(2).withSuppressedOutput();
        int r = h.getLevel().getServer().getCommands().performPrefixedCommand(src,
                "vectorga encargos renovar " + p.getGameProfile().getName());
        int n = com.vectorga.jobs.JobData.get(h.getLevel()).jobsFor(p).jobs.size();
        removePlayer(h, p);
        h.assertTrue(r == 1, "el comando dio " + r);
        h.assertTrue(n == 3, "encargos " + n);
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_cazar", timeoutTicks = 60)
    public static void huntCountsOnlyWithDamage(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
        data.jobsFor(p);
        data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.CAZAR, "infectados", 2, 5,
                com.vectorga.jobs.Job.State.ACEPTADO)));
        net.minecraft.world.entity.monster.Zombie a = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        a.hurt(h.getLevel().damageSources().playerAttack(p), 1000F);
        net.minecraft.world.entity.monster.Zombie b = h.spawn(net.minecraft.world.entity.EntityType.ZOMBIE, new BlockPos(6, 2, 4));
        b.hurt(h.getLevel().damageSources().generic(), 1000F);
        int progress = data.jobsFor(p).jobs.get(0).progress();
        removePlayer(h, p);
        h.assertTrue(progress == 1, "avance " + progress);
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_paquete")
    public static void packageOnlyForItsTeam(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
        data.jobsFor(p);
        BlockPos at = h.absolutePos(new BlockPos(4, 2, 4));
        String target = at.getX() + "," + at.getY() + "," + at.getZ();
        data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.RECUPERAR, target, 1, 10,
                com.vectorga.jobs.Job.State.ACEPTADO)));
        long today = com.vectorga.jobs.JobData.today();
        com.vectorga.jobs.SupplyPackageBlock.place(h.getLevel(), at, "otro-equipo", today);
        boolean tookOther = com.vectorga.jobs.SupplyPackageBlock.take(h.getLevel(), at, p);
        boolean stillThere = h.getLevel().getBlockState(at).is(com.vectorga.registry.ModBlocks.PAQUETE.get());
        com.vectorga.jobs.SupplyPackageBlock.place(h.getLevel(), at, com.vectorga.jobs.Teams.teamKey(p), today);
        boolean tookMine = com.vectorga.jobs.SupplyPackageBlock.take(h.getLevel(), at, p);
        boolean hasItem = count(p, com.vectorga.registry.ModItems.PAQUETE.get()) == 1;
        com.vectorga.jobs.Job.State st = data.jobsFor(p).jobs.get(0).state();
        removePlayer(h, p);
        h.assertTrue(!tookOther && stillThere, "tomó el paquete de otro equipo");
        h.assertTrue(tookMine && hasItem, "no pudo tomar su paquete");
        h.assertTrue(st == com.vectorga.jobs.Job.State.CUMPLIDO, "encargo " + st);
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_paquete_viejo")
    public static void oldPackageVanishes(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        BlockPos at = h.absolutePos(new BlockPos(4, 2, 4));
        com.vectorga.jobs.SupplyPackageBlock.place(h.getLevel(), at, com.vectorga.jobs.Teams.teamKey(p),
                com.vectorga.jobs.JobData.today() - 1);
        boolean took = com.vectorga.jobs.SupplyPackageBlock.take(h.getLevel(), at, p);
        boolean gone = h.getLevel().getBlockState(at).isAir();
        removePlayer(h, p);
        h.assertTrue(!took, "tomó un paquete viejo");
        h.assertTrue(gone, "el paquete viejo no desapareció");
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_limpiar")
    public static void campClearedCompletesClean(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
        data.jobsFor(p);
        BlockPos core = h.absolutePos(new BlockPos(10, 1, 10));
        data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.LIMPIAR,
                core.getX() + "," + core.getY() + "," + core.getZ(), 1, 15, com.vectorga.jobs.Job.State.ACEPTADO)));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new com.saqueadores.api.CampClearedEvent(h.getLevel(), core,
                java.util.Set.of(p.getUUID())));
        com.vectorga.jobs.Job.State st = data.jobsFor(p).jobs.get(0).state();
        removePlayer(h, p);
        h.assertTrue(st == com.vectorga.jobs.Job.State.CUMPLIDO, "encargo " + st);
        h.succeed();
    }

    @GameTest(template = T, batch = "encargos_entregar", timeoutTicks = 250)
    public static void deliverConseguirPays(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
            data.jobsFor(p);
            data.setStreak(p.getUUID(), 0, -100);
            int bread = -1;
            java.util.List<com.vectorga.trade.TradeData.Offer> req = com.vectorga.jobs.JobRequests.get();
            for (int i = 0; i < req.size(); i++) {
                if (req.get(i).id().equals("minecraft:bread")) {
                    bread = i;
                }
            }
            data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.CONSEGUIR, "pedido:" + bread, 1, 5,
                    com.vectorga.jobs.Job.State.ACEPTADO)));
            p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.BREAD, req.get(bread).count()));
            com.vectorga.jobs.JobService.Result d = com.vectorga.jobs.JobService.deliver(p, o, 0);
            com.vectorga.jobs.JobService.Result c = com.vectorga.jobs.JobService.claim(p, o, 0);
            int coupons = count(p, ModItems.CUPON.get());
            int left = count(p, net.minecraft.world.item.Items.BREAD);
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(d == com.vectorga.jobs.JobService.Result.OK, "entregar dio " + d);
            h.assertTrue(c == com.vectorga.jobs.JobService.Result.OK, "cobrar dio " + c);
            h.assertTrue(left == 0, "quedó pan: " + left);
            h.assertTrue(coupons == 5, "cupones " + coupons);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "encargos_cobrar", timeoutTicks = 250)
    public static void claimOnlyOnce(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
            data.jobsFor(p);
            data.setStreak(p.getUUID(), 0, -100);
            data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.CAZAR, "infectados", 1, 6,
                    com.vectorga.jobs.Job.State.CUMPLIDO)));
            com.vectorga.jobs.JobService.Result a = com.vectorga.jobs.JobService.claim(p, o, 0);
            com.vectorga.jobs.JobService.Result b = com.vectorga.jobs.JobService.claim(p, o, 0);
            int coupons = count(p, ModItems.CUPON.get());
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(a == com.vectorga.jobs.JobService.Result.OK && b != com.vectorga.jobs.JobService.Result.OK,
                    "cobró " + a + " y " + b);
            h.assertTrue(coupons == 6, "cupones " + coupons);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "encargos_racha", timeoutTicks = 250)
    public static void streakAddsTenPercent(GameTestHelper h) {
        outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
            data.jobsFor(p);
            data.setStreak(p.getUUID(), 1, com.vectorga.jobs.JobData.today() - 1);
            data.setJobs(p.getUUID(), java.util.List.of(job(com.vectorga.jobs.JobType.CAZAR, "infectados", 1, 10,
                    com.vectorga.jobs.Job.State.CUMPLIDO)));
            com.vectorga.jobs.JobService.claim(p, o, 0);
            int coupons = count(p, ModItems.CUPON.get());
            int streak = data.jobsFor(p).streak;
            removePlayer(h, p);
            removeOutpost(h, o);
            h.assertTrue(coupons == 11, "cupones " + coupons);
            h.assertTrue(streak == 2, "racha " + streak);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "encargos_permisos")
    public static void adminCommandsNeedPermission(GameTestHelper h) {
        net.minecraft.commands.CommandSourceStack src = h.getLevel().getServer().createCommandSourceStack()
                .withPermission(0).withSuppressedOutput();
        int r = h.getLevel().getServer().getCommands().performPrefixedCommand(src, "vectorga puesto colocar fedra");
        h.assertTrue(r <= 0, "un jugador común pudo colocar un puesto");
        h.succeed();
    }

    @GameTest(template = T, batch = "hud_encargos")
    public static void hudRowsShowHuntAndGatherProgress(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, h.absoluteVec(new net.minecraft.world.phys.Vec3(1, 2, 1)), false);
        com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
        data.jobsFor(p);
        int bread = -1;
        java.util.List<com.vectorga.trade.TradeData.Offer> req = com.vectorga.jobs.JobRequests.get();
        for (int i = 0; i < req.size(); i++) {
            if (req.get(i).id().equals("minecraft:bread")) {
                bread = i;
            }
        }
        int need = req.get(bread).count();
        com.vectorga.jobs.Job hunt = new com.vectorga.jobs.Job(0, com.vectorga.jobs.JobType.CAZAR, "infectados", 12, 6,
                null, com.vectorga.jobs.Job.State.ACEPTADO, 7);
        com.vectorga.jobs.Job gather = new com.vectorga.jobs.Job(1, com.vectorga.jobs.JobType.CONSEGUIR, "pedido:" + bread,
                1, 5, null, com.vectorga.jobs.Job.State.ACEPTADO, 0);
        com.vectorga.jobs.Job offered = new com.vectorga.jobs.Job(2, com.vectorga.jobs.JobType.CAZAR, "saqueadores", 4, 6,
                null, com.vectorga.jobs.Job.State.OFRECIDO, 0);
        data.setJobs(p.getUUID(), java.util.List.of(hunt, gather, offered));
        p.getInventory().add(new ItemStack(net.minecraft.world.item.Items.BREAD, 4));
        java.util.List<com.vectorga.network.JobHudPacket.Row> rows =
                com.vectorga.jobs.JobGuide.rows(p, data.peek(p.getUUID()));
        removePlayer(h, p);
        h.assertTrue(rows.size() == 2, "filas: " + rows.size());
        h.assertTrue("7/12".equals(rows.get(0).progress()), "cazar: " + rows.get(0).progress());
        h.assertTrue(("4/" + need).equals(rows.get(1).progress()), "conseguir: " + rows.get(1).progress());
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_loot")
    public static void scrapMaterialsInCityLoot(GameTestHelper h) {
        int scrap = 0;
        for (int i = 0; i < 30; i++) {
            List<ItemStack> items = roll(h, COMUN);
            long others = items.stream().filter(s -> !s.is(ModItems.CUPON.get())).count();
            h.assertTrue(others >= 3 && others <= 6, "objetos fuera de rango: " + others);
            scrap += (int) items.stream().filter(s -> s.is(ModItems.CHATARRA.get())).count();
        }
        h.assertTrue(scrap > 0, "el cofre común no dio chatarra en 30 tiradas");
        h.succeed();
    }

    @GameTest(template = T, batch = "chatarra_loot")
    public static void armoryGivesParts(GameTestHelper h) {
        boolean parts = false;
        for (int i = 0; i < 20 && !parts; i++) {
            parts = roll(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/armeria")).stream()
                    .anyMatch(s -> s.is(ModItems.PIEZAS_ARMA.get()));
        }
        h.assertTrue(parts, "la armería no dio piezas de arma en 20 tiradas");
        h.succeed();
    }

    // ---------- notas, papelitos y casetes ----------

    @GameTest(template = T, batch = "notas")
    public static void noteLootComesFromThatPlace(GameTestHelper h) {
        for (int i = 0; i < 30; i++) {
            List<ItemStack> extra = com.vectorga.notes.NoteLoot.extras("comisaria", null,
                    net.minecraft.util.RandomSource.create(i), 1.0, 0.0, 0.0);
            h.assertTrue(extra.size() == 1, "dio " + extra.size() + " notas");
            ItemStack s = extra.get(0);
            h.assertTrue(s.is(ModItems.NOTA.get()), "no es una nota: " + s);
            com.vectorga.notes.Note n = com.vectorga.notes.NoteData.find(com.vectorga.notes.NoteStacks.id(s));
            h.assertTrue(n != null && com.vectorga.notes.NoteBook.fits(n, "comisaria"), "nota fuera de lugar: " + n);
        }
        h.succeed();
    }

    @GameTest(template = T, batch = "notas")
    public static void tapesComeFromAnyCityChest(GameTestHelper h) {
        List<ItemStack> extra = com.vectorga.notes.NoteLoot.extras("cocina", null,
                net.minecraft.util.RandomSource.create(3), 0.0, 0.0, 1.0);
        h.assertTrue(extra.size() == 1 && extra.get(0).is(ModItems.CASETE.get()), "no dio casete: " + extra);
        h.assertTrue(com.vectorga.notes.TapeData.find(com.vectorga.notes.NoteStacks.id(extra.get(0))) != null,
                "casete sin audio");
        h.succeed();
    }

    @GameTest(template = T, batch = "notas")
    public static void cityChestsGetNotesThroughTheModifier(GameTestHelper h) {
        double before = com.vectorga.VectorgaConfig.NOTE_CHANCE.get();
        com.vectorga.VectorgaConfig.NOTE_CHANCE.set(1.0);
        boolean city;
        boolean vanilla;
        try {
            city = rollRaw(h, new ResourceLocation(VectorgaMod.MOD_ID, "chests/cocina")).stream()
                    .anyMatch(s -> s.is(ModItems.NOTA.get()));
            vanilla = rollRaw(h, new ResourceLocation("minecraft", "chests/simple_dungeon")).stream()
                    .anyMatch(com.vectorga.notes.NoteStacks::isLore);
        } finally {
            com.vectorga.VectorgaConfig.NOTE_CHANCE.set(before);
        }
        h.assertTrue(city, "la cocina no dio nota con chance 1");
        h.assertTrue(!vanilla, "un cofre vanilla dio una nota");
        h.succeed();
    }

    @GameTest(template = T, batch = "notas")
    public static void readingANoteCountsItOnce(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.notes.Note n = com.vectorga.notes.NoteData.all().get(0);
        ItemStack s = com.vectorga.notes.NoteStacks.note(n);
        int first = com.vectorga.notes.NoteItem.read(p, s);
        int second = com.vectorga.notes.NoteItem.read(p, s);
        boolean kept = com.vectorga.notes.Reading.get(p, com.vectorga.notes.Reading.NOTES).contains(n.id());
        removePlayer(h, p);
        h.assertTrue(first == 1 && second == 1, "contó " + first + " y " + second);
        h.assertTrue(kept, "no quedó guardada como leída");
        h.succeed();
    }

    @GameTest(template = T, batch = "notas")
    public static void tapePlaysAndWaitsUntilItEnds(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = realPlayer(h, Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 2, 2))), false);
        com.vectorga.notes.Tape t = com.vectorga.notes.TapeData.all().get(0);
        p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, com.vectorga.notes.NoteStacks.tape(t));
        var r = p.getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND)
                .use(h.getLevel(), p, net.minecraft.world.InteractionHand.MAIN_HAND);
        boolean waiting = p.getCooldowns().isOnCooldown(ModItems.CASETE.get());
        boolean heard = com.vectorga.notes.Reading.get(p, com.vectorga.notes.Reading.TAPES).contains(t.id());
        removePlayer(h, p);
        h.assertTrue(r.getResult().consumesAction(), "el casete no hizo nada");
        h.assertTrue(waiting, "el casete no quedó en espera");
        h.assertTrue(heard, "no quedó como escuchado");
        h.succeed();
    }
}
