package com.vectorga.gametest;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.city.CityEvents;
import com.vectorga.registry.ModItems;
import com.vectorga.spores.SporeBox;
import com.vectorga.spores.SporeData;
import com.vectorga.spores.SporeGen;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCityInformation;
import mcjty.lostcities.api.RailChunkType;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pruebas de las zonas de esporas. */
@GameTestHolder(VectorgaMod.MOD_ID)
@PrefixGameTestTemplate(false)
public class SporeGameTests {
    static final String T = VectorgaGameTests.T;

    /** Implementación de mentira de una interfaz de Lost Cities: lo que no está en {@code values} da 0/false/null. */
    @SuppressWarnings("unchecked")
    static <I> I fake(Class<I> type, Map<String, Object> values, java.util.function.IntUnaryOperator realHeight) {
        return (I) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, m, args) -> {
            if (m.getName().equals("getRealHeight")) {
                return realHeight.applyAsInt((Integer) args[0]);
            }
            if (values.containsKey(m.getName())) {
                return values.get(m.getName());
            }
            Class<?> r = m.getReturnType();
            if (r == int.class) {
                return 0;
            }
            if (r == boolean.class) {
                return false;
            }
            if (r == float.class) {
                return 0F;
            }
            return null;
        });
    }

    @GameTest(template = T, batch = "esporas_datos")
    public static void sporeDataRoundTrips(GameTestHelper h) {
        SporeData d = new SporeData();
        d.add(1, 2, new SporeBox(40, 50));
        h.assertTrue(d.contains(new BlockPos(20, 45, 40)), "no contiene el centro");
        h.assertTrue(d.contains(new BlockPos(20, 40, 40)), "no contiene el borde de abajo");
        h.assertFalse(d.contains(new BlockPos(20, 51, 40)), "contiene arriba de la caja");
        h.assertFalse(d.contains(new BlockPos(40, 45, 40)), "contiene otro chunk");
        SporeData back = SporeData.load(d.save(new CompoundTag()));
        h.assertTrue(back.count() == 1, "leídas " + back.count());
        h.assertTrue(back.at(1, 2).equals(List.of(new SporeBox(40, 50))), "leídas distinto: " + back.at(1, 2));
        h.assertTrue(back.near(new BlockPos(24, 45, 40), 32).size() == 1, "near no la encuentra");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_datos")
    public static void sporeLootTableLoads(GameTestHelper h) {
        boolean filter = false;
        boolean coupons = false;
        for (int i = 0; i < 20; i++) {
            for (ItemStack s : VectorgaGameTests.roll(h, CityEvents.SPORE_TABLE)) {
                filter |= s.is(ModItems.FILTRO.get());
                coupons |= s.is(ModItems.CUPON.get());
            }
        }
        h.assertTrue(coupons, "la tabla de esporas no dio cupones en 20 tiradas");
        h.assertTrue(filter, "la tabla de esporas no dio filtros en 20 tiradas");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_datos")
    public static void sporeCommandsCreateAndDelete(GameTestHelper h) {
        SporeData data = SporeData.get(h.getLevel());
        BlockPos a = h.absolutePos(new BlockPos(0, 1, 0));
        BlockPos b = a.offset(16, 3, 0);
        int before = data.count();
        net.minecraft.commands.CommandSourceStack src = h.getLevel().getServer().createCommandSourceStack()
                .withPermission(4).withSuppressedOutput().withLevel(h.getLevel())
                .withPosition(net.minecraft.world.phys.Vec3.atCenterOf(a));
        h.getLevel().getServer().getCommands().performPrefixedCommand(src,
                "vectorga esporas crear " + a.getX() + " " + a.getY() + " " + a.getZ() + " "
                        + b.getX() + " " + b.getY() + " " + b.getZ());
        int afterCreate = data.count();
        boolean inside = data.contains(a.above());
        h.getLevel().getServer().getCommands().performPrefixedCommand(src, "vectorga esporas borrar");
        int afterDelete = data.count();
        data.removeChunk(b.getX() >> 4, b.getZ() >> 4);
        h.assertTrue(afterCreate == before + 2, "crear sumó " + (afterCreate - before));
        h.assertTrue(inside, "la zona creada no contiene la posición");
        h.assertTrue(afterDelete == before + 1, "borrar dejó " + (afterDelete - before));
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_datos")
    public static void tunnelChunkWithoutBuildingGetsZone(GameTestHelper h) {
        ILostCityInformation info = fake(ILostCityInformation.class, Map.of(), l -> 64 + 6 * l);
        ILostChunkInfo chunk = fake(ILostChunkInfo.class, Map.of("isCity", true, "getRailType", RailChunkType.HORIZONTAL,
                "getRailLevel", -3, "getCityLevel", 0), l -> 0);
        List<SporeBox> zones = SporeGen.zonesFor(info, chunk, 1L, 5, 5, 1.0, 1.0, 1.0);
        h.assertTrue(zones.equals(List.of(new SporeBox(46, 53))), "zonas " + zones);
        // Por el camino de generación (sin edificio): tiene que registrar la zona igual.
        BlockPos at = h.absolutePos(new BlockPos(8, 1, 8));
        int cx = at.getX() >> 4;
        int cz = at.getZ() >> 4;
        double old = VectorgaConfig.SPORE_TUNNEL.get();
        VectorgaConfig.SPORE_TUNNEL.set(1.0);
        try {
            CityEvents.processLostChunk(h.getLevel(), info, chunk, cx, cz);
        } finally {
            VectorgaConfig.SPORE_TUNNEL.set(old);
        }
        SporeData data = SporeData.get(h.getLevel());
        boolean registered = data.at(cx, cz).contains(new SporeBox(46, 53));
        data.removeChunk(cx, cz);
        h.assertTrue(registered, "el túnel bajo un chunk sin edificio no quedó registrado");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_datos")
    public static void cellarBoxSkipsOwnBuildings(GameTestHelper h) {
        ILostCityInformation info = fake(ILostCityInformation.class, Map.of(), l -> 64 + 6 * l);
        ILostChunkInfo own = fake(ILostChunkInfo.class, Map.of("isCity", true, "getBuildingType", "x",
                "getBuildingId", new ResourceLocation("vectorga", "farmacia"), "getNumCellars", 2), l -> 0);
        ILostChunkInfo other = fake(ILostChunkInfo.class, Map.of("isCity", true, "getBuildingType", "x",
                "getBuildingId", new ResourceLocation("lostcities", "building1"), "getNumCellars", 2), l -> 0);
        h.assertTrue(SporeGen.cellarBox(info, own, 1L, 0, 0, 1.0) == null, "un edificio propio tuvo esporas");
        SporeBox b = SporeGen.cellarBox(info, other, 1L, 0, 0, 1.0);
        h.assertTrue(new SporeBox(52, 63).equals(b), "sótano " + b);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_decor")
    public static void decorPlacesGrowthInsideBox(GameTestHelper h) {
        BlockPos lo = h.absolutePos(new BlockPos(8, 1, 8));
        SporeBox box = new SporeBox(lo.getY(), lo.getY() + 2);
        int cx = lo.getX() >> 4;
        int cz = lo.getZ() >> 4;
        // Sala en todo el chunk: piso, tres de aire y techo.
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                BlockPos q = new BlockPos((cx << 4) + x, lo.getY() - 1, (cz << 4) + z);
                h.getLevel().setBlock(q, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                h.getLevel().setBlock(q.above(4), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 1; dy <= 3; dy++) {
                    h.getLevel().setBlock(q.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        int placed = com.vectorga.spores.SporeDecor.place(h.getLevel(), cx, cz, box, 7L);
        int outside = 0;
        int found = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = box.minY() - 3; y <= box.maxY() + 3; y++) {
                    BlockPos p = new BlockPos((cx << 4) + x, y, (cz << 4) + z);
                    net.minecraft.world.level.block.Block b = h.getLevel().getBlockState(p).getBlock();
                    if (b == com.vectorga.registry.ModBlocks.ESPORAS_SUELO.get()
                            || b == com.vectorga.registry.ModBlocks.ESPORAS_COLGANTES.get()) {
                        found++;
                        if (!box.contains(y)) {
                            outside++;
                        }
                    }
                }
            }
        }
        int moss = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    if (h.getLevel().getBlockState(new BlockPos((cx << 4) + x, y, (cz << 4) + z))
                            .is(net.minecraft.world.level.block.Blocks.MOSS_CARPET)) {
                        moss++;
                    }
                }
            }
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int dy = 0; dy <= 3; dy++) {
                    h.getLevel().setBlock(new BlockPos((cx << 4) + x, lo.getY() + dy, (cz << 4) + z),
                            net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
                }
            }
        }
        h.assertTrue(placed >= 10, "puso " + placed);
        h.assertTrue(moss >= 1, "no puso musgo");
        h.assertTrue(found >= placed, "encontrados " + found + " de " + placed);
        h.assertTrue(outside == 0, "fuera de la caja: " + outside);
        h.succeed();
    }

    /** Jugador parado en (8,1,8) con una zona de esporas en su chunk que va de {@code dyMin} a {@code dyMax} de sus pies. */
    static net.minecraft.server.level.ServerPlayer inSpores(GameTestHelper h, int dyMin, int dyMax, boolean creative) {
        net.minecraft.server.level.ServerPlayer p = VectorgaGameTests.realPlayer(h,
                h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 1, 8.5)), creative);
        BlockPos feet = p.blockPosition();
        SporeData.get(h.getLevel()).add(feet.getX() >> 4, feet.getZ() >> 4,
                new SporeBox(feet.getY() + dyMin, feet.getY() + dyMax));
        return p;
    }

    static void done(GameTestHelper h, net.minecraft.server.level.ServerPlayer p) {
        BlockPos feet = p.blockPosition();
        SporeData.get(h.getLevel()).removeChunk(feet.getX() >> 4, feet.getZ() >> 4);
        VectorgaGameTests.removePlayer(h, p);
    }

    static ItemStack testMask(int filterSeconds) {
        ItemStack m = new ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET);
        m.getOrCreateTag().putBoolean(com.vectorga.spores.Masks.TEST_KEY, true);
        com.vectorga.spores.Masks.setFilterSeconds(m, filterSeconds);
        return m;
    }

    static void seconds(net.minecraft.server.level.ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) {
            com.vectorga.spores.SporeEvents.tickPlayer(p);
        }
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void unmaskedTakesDamageAfterWarning(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, false);
        seconds(p, 5);
        float afterWarn = p.getHealth();
        int secondsIn = com.vectorga.spores.SporeEvents.exposure(p).secondsIn;
        seconds(p, 1);
        float afterHit = p.getHealth();
        done(h, p);
        h.assertTrue(afterWarn == 20F, "daño durante el aviso: vida " + afterWarn);
        h.assertTrue(secondsIn == 5, "segundos de exposición " + secondsIn);
        h.assertTrue(afterHit == 18F, "después del aviso la vida es " + afterHit);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void maskedWithFilterIsSafe(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, false);
        ItemStack mask = testMask(120);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, mask);
        seconds(p, 10);
        float health = p.getHealth();
        int left = com.vectorga.spores.Masks.filterSeconds(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        done(h, p);
        h.assertTrue(health == 20F, "con máscara y filtro recibió daño: " + health);
        h.assertTrue(left == 110, "al filtro le quedan " + left);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void spareFilterLoadsItself(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, false);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, testMask(0));
        p.getInventory().add(new ItemStack(ModItems.FILTRO.get()));
        seconds(p, 1);
        int spares = com.vectorga.spores.Masks.spares(p);
        int left = com.vectorga.spores.Masks.filterSeconds(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        float health = p.getHealth();
        done(h, p);
        h.assertTrue(spares == 0, "quedaron " + spares + " filtros en el inventario");
        h.assertTrue(left == VectorgaConfig.SPORE_FILTER.get() - 1, "filtro cargado con " + left);
        h.assertTrue(health == 20F, "recibió daño: " + health);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void emptyMaskWithoutSparesIsUnprotected(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, false);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, testMask(0));
        seconds(p, 6);
        float health = p.getHealth();
        done(h, p);
        h.assertTrue(health == 18F, "con la máscara vacía la vida es " + health);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void newMaskComesWithAFilter(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, false);
        ItemStack mask = new ItemStack(net.minecraft.world.item.Items.LEATHER_HELMET);
        mask.getOrCreateTag().putBoolean(com.vectorga.spores.Masks.TEST_KEY, true);
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, mask);
        seconds(p, 10);
        float health = p.getHealth();
        int left = com.vectorga.spores.Masks.filterSeconds(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        done(h, p);
        h.assertTrue(health == 20F, "con una máscara nueva recibió daño: " + health);
        h.assertTrue(left == VectorgaConfig.SPORE_FILTER.get() - 10, "a la máscara nueva le quedan " + left);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void streetAboveCellarIsSafe(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -7, -1, false);
        seconds(p, 10);
        float health = p.getHealth();
        int secondsIn = com.vectorga.spores.SporeEvents.exposure(p).secondsIn;
        done(h, p);
        h.assertTrue(health == 20F, "arriba del sótano recibió daño: " + health);
        h.assertTrue(secondsIn == 0, "arriba del sótano contó exposición: " + secondsIn);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void creativeIsImmune(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = inSpores(h, -1, 3, true);
        seconds(p, 10);
        float health = p.getHealth();
        int secondsIn = com.vectorga.spores.SporeEvents.exposure(p).secondsIn;
        done(h, p);
        h.assertTrue(health == 20F, "en creativo recibió daño: " + health);
        h.assertTrue(secondsIn == 0, "en creativo contó exposición: " + secondsIn);
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_jugador")
    public static void filterRecipeLoads(GameTestHelper h) {
        boolean recipe = h.getLevel().getRecipeManager().byKey(new ResourceLocation("vectorga", "filtro")).isPresent();
        h.assertTrue(recipe, "no está la receta del filtro");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_criaturas")
    public static void creaturesSkipMissingMods(GameTestHelper h) {
        List<com.vectorga.spores.WeightedPick.Entry<net.minecraft.world.entity.EntityType<?>>> list =
                com.vectorga.spores.SporeCreatures.get(Long.MAX_VALUE);
        boolean zombie = false;
        for (var e : list) {
            h.assertTrue(e.value() != null, "criatura nula");
            h.assertTrue(e.value() != net.minecraft.world.entity.EntityType.PIG, "un id faltante se convirtió en chancho");
            zombie |= e.value() == net.minecraft.world.entity.EntityType.ZOMBIE;
            String ns = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(e.value()).getNamespace();
            h.assertTrue(net.minecraftforge.fml.ModList.get().isLoaded(ns) || ns.equals("minecraft"),
                    "criatura de un mod ausente: " + ns);
        }
        h.assertTrue(zombie, "falta el zombi en la lista de criaturas");
        h.succeed();
    }

    /** Sala oscura en todo el chunk del jugador: piso en y0, techo en y0+4, caja y0..y0+3. Devuelve el jugador. */
    static net.minecraft.server.level.ServerPlayer darkRoom(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(1, 1, 1));
        int cx = base.getX() >> 4;
        int cz = base.getZ() >> 4;
        int y0 = base.getY() - 1;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                BlockPos p = new BlockPos((cx << 4) + x, y0, (cz << 4) + z);
                h.getLevel().setBlock(p, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                h.getLevel().setBlock(p.above(4), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 1; dy <= 3; dy++) {
                    h.getLevel().setBlock(p.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        SporeData.get(h.getLevel()).add(cx, cz, new SporeBox(y0, y0 + 3));
        // El jugador en una esquina del chunk, así hay lugares a más de 12 bloques.
        return VectorgaGameTests.realPlayer(h, new net.minecraft.world.phys.Vec3((cx << 4) + 0.5, y0 + 1, (cz << 4) + 0.5),
                false);
    }

    static void clearRoom(GameTestHelper h, net.minecraft.server.level.ServerPlayer p) {
        BlockPos base = h.absolutePos(new BlockPos(1, 1, 1));
        int cx = base.getX() >> 4;
        int cz = base.getZ() >> 4;
        int y0 = base.getY() - 1;
        SporeData.get(h.getLevel()).removeChunk(cx, cz);
        VectorgaGameTests.removePlayer(h, p);
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                BlockPos q = new BlockPos((cx << 4) + x, y0 + 4, (cz << 4) + z);
                h.getLevel().setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    @GameTest(template = T, batch = "esporas_spawn1")
    public static void spawnerSpawnsInsideBox(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = darkRoom(h);
        net.minecraft.world.entity.Entity e = null;
        for (int i = 0; i < 5 && e == null; i++) {
            e = com.vectorga.spores.SporeSpawner.trySpawn(h.getLevel(), p, new java.util.Random(31 + i));
        }
        boolean inside = e != null && SporeData.get(h.getLevel()).contains(e.blockPosition());
        double dist = e == null ? 0 : Math.sqrt(e.distanceToSqr(p));
        if (e != null) {
            e.discard();
        }
        clearRoom(h, p);
        h.assertTrue(inside, "no apareció nada dentro de la zona");
        h.assertTrue(dist >= 12, "apareció a " + dist + " del jugador");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_spawn2")
    public static void spawnerRespectsCap(GameTestHelper h) {
        net.minecraft.server.level.ServerPlayer p = darkRoom(h);
        BlockPos feet = p.blockPosition();
        List<net.minecraft.world.entity.monster.Zombie> zs = new java.util.ArrayList<>();
        for (int i = 0; i < VectorgaConfig.MUTANTS_CAP.get(); i++) {
            net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
            z.moveTo(feet.getX() + 3 + i + 0.5, feet.getY(), feet.getZ() + 3.5);
            h.getLevel().addFreshEntity(z);
            zs.add(z);
        }
        net.minecraft.world.entity.Entity e = null;
        for (int i = 0; i < 5 && e == null; i++) {
            e = com.vectorga.spores.SporeSpawner.trySpawn(h.getLevel(), p, new java.util.Random(31 + i));
        }
        boolean none = e == null;
        if (e != null) {
            e.discard();
        }
        zs.forEach(net.minecraft.world.entity.Entity::discard);
        clearRoom(h, p);
        h.assertTrue(none, "apareció un infectado con el tope lleno");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_recuperar", timeoutTicks = 200)
    public static void recoverInSporesPaysMore(GameTestHelper h) {
        VectorgaGameTests.outpostReady(h, () -> {
            com.vectorga.outpost.Outpost o = VectorgaGameTests.openOutpost(h, com.vectorga.outpost.Variant.LUCIERNAGAS);
            net.minecraft.server.level.ServerPlayer p = VectorgaGameTests.shopper(h, o, com.vectorga.trade.TraderRole.GENERAL, 0);
            // Sala con piso a ~200 bloques del puesto, en el aire, y su zona de esporas.
            BlockPos c = o.center().offset(200, 20, 0);
            int cx = c.getX() >> 4;
            int cz = c.getZ() >> 4;
            int y0 = c.getY();
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockPos q = new BlockPos((cx << 4) + x, y0, (cz << 4) + z);
                    h.getLevel().setBlock(q, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                    for (int dy = 1; dy <= 3; dy++) {
                        h.getLevel().setBlock(q.above(dy), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            SporeData spores = SporeData.get(h.getLevel());
            SporeBox box = new SporeBox(y0, y0 + 3);
            spores.add(cx, cz, box);
            com.vectorga.jobs.JobData data = com.vectorga.jobs.JobData.get(h.getLevel());
            data.jobsFor(p);
            data.setJobs(p.getUUID(), List.of(new com.vectorga.jobs.Job(0, com.vectorga.jobs.JobType.RECUPERAR, "", 1, 10,
                    null, com.vectorga.jobs.Job.State.OFRECIDO, 0)));
            double old = VectorgaConfig.SPORE_RECOVER.get();
            VectorgaConfig.SPORE_RECOVER.set(1.0);
            com.vectorga.jobs.JobService.Result r;
            try {
                r = com.vectorga.jobs.JobService.accept(p, o, 0);
            } finally {
                VectorgaConfig.SPORE_RECOVER.set(old);
            }
            com.vectorga.jobs.Job j = data.peek(p.getUUID()).jobs.get(0);
            int[] t = com.vectorga.jobs.JobGuide.parseTarget(j.target());
            BlockPos pkg = t == null ? null : new BlockPos(t[0], t[1], t[2]);
            boolean inBox = pkg != null && (pkg.getX() >> 4) == cx && (pkg.getZ() >> 4) == cz && box.contains(pkg.getY());
            boolean isPackage = pkg != null && h.getLevel().getBlockState(pkg).is(com.vectorga.registry.ModBlocks.PAQUETE.get());
            if (pkg != null) {
                com.vectorga.jobs.JobEvents.completeTarget(h.getLevel(), p, com.vectorga.jobs.JobType.RECUPERAR, pkg);
                h.getLevel().setBlock(pkg, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
            com.vectorga.jobs.Job.State after = data.peek(p.getUUID()).jobs.get(0).state();
            spores.removeChunk(cx, cz);
            VectorgaGameTests.removePlayer(h, p);
            VectorgaGameTests.removeOutpost(h, o);
            h.assertTrue(r == com.vectorga.jobs.JobService.Result.OK, "aceptar dio " + r);
            h.assertTrue(j.target().endsWith(",esporas"), "destino " + j.target());
            h.assertTrue(j.rewardBase() == 15, "premio " + j.rewardBase());
            h.assertTrue(inBox, "el paquete no quedó en la zona: " + pkg);
            h.assertTrue(isPackage, "no hay paquete en " + pkg);
            h.assertTrue(after == com.vectorga.jobs.Job.State.CUMPLIDO, "tomar el paquete dejó el encargo en " + after);
            h.succeed();
        });
    }

    @GameTest(template = T, batch = "esporas_mutantes")
    public static void sporeCreaturesWaitForTheirDay(GameTestHelper h) {
        com.google.gson.JsonObject json = com.google.gson.JsonParser.parseString(
                "{\"criaturas\":[{\"id\":\"minecraft:zombie\",\"peso\":5},"
                + "{\"id\":\"minecraft:husk\",\"peso\":3,\"desdeDia\":5}]}").getAsJsonObject();
        var list = com.vectorga.spores.SporeCreatures.parse(json);
        h.assertTrue(com.vectorga.spores.SporeCreatures.available(list, 4).size() == 1, "el día 4 no debería haber husk");
        h.assertTrue(com.vectorga.spores.SporeCreatures.available(list, 5).size() == 2, "el día 5 ya debería haber husk");
        h.succeed();
    }

    @GameTest(template = T, batch = "esporas_mutantes")
    public static void sporeMutantsAreNotDeniedByOtherMods(GameTestHelper h) {
        net.minecraft.world.entity.monster.Zombie ours = new net.minecraft.world.entity.monster.Zombie(h.getLevel());
        ours.addTag(com.vectorga.spores.SporeSpawner.TAG);
        net.minecraft.world.entity.monster.Zombie other = new net.minecraft.world.entity.monster.Zombie(h.getLevel());
        var e1 = new net.minecraftforge.event.entity.EntityJoinLevelEvent(ours, h.getLevel(), false);
        var e2 = new net.minecraftforge.event.entity.EntityJoinLevelEvent(other, h.getLevel(), false);
        e1.setCanceled(true);
        e2.setCanceled(true);
        com.vectorga.spores.SporeSpawner.onJoin(e1);
        com.vectorga.spores.SporeSpawner.onJoin(e2);
        h.assertFalse(e1.isCanceled(), "un infectado de esporas no debería quedar bloqueado");
        h.assertTrue(e2.isCanceled(), "a los demás no hay que tocarlos");
        h.succeed();
    }
}
