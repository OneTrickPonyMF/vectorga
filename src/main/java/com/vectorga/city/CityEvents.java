package com.vectorga.city;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.city.BarrelSpots.Cell;
import com.vectorga.spores.SporeBox;
import com.vectorga.spores.SporeData;
import com.vectorga.spores.SporeDecor;
import com.vectorga.spores.SporeGen;
import java.util.List;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCityInformation;
import mcjty.lostcities.api.ILostCities;
import mcjty.lostcities.LostCities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Barriles extra con loot en los pisos de los edificios de Lost Cities. Lost Cities sigue escribiendo el chunk
 * (ruinas, escombros) después de su evento de generación, así que los chunks nuevos se anotan al cargarse y los
 * barriles se ponen unos ticks después, con el chunk ya terminado.
 */
public final class CityEvents {
    private static volatile boolean warned;

    private CityEvents() {}

    /** Chunks por tick que reciben barriles. */
    static final int PER_TICK = 4;
    static final ChunkQueue QUEUE = new ChunkQueue();
    public static final ResourceLocation SPORE_TABLE = new ResourceLocation("vectorga", "chests/esporas");
    static final ResourceLocation LOOTR_BARREL = new ResourceLocation("lootr", "lootr_barrel");

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel level && level.dimension() == Level.OVERWORLD) {
            QUEUE.add(level.dimension().location().toString(), event.getChunk().getPos().x, event.getChunk().getPos().z);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.size() == 0) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (ChunkQueue.Entry e : QUEUE.poll(PER_TICK)) {
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(e.dimension())));
            if (level != null && level.hasChunk(e.x(), e.z())) {
                processChunk(level, e.x(), e.z());
            }
        }
    }

    static void processChunk(ServerLevel level, int cx, int cz) {
        try {
            ILostCities api = LostCities.lostCitiesImp;
            ILostCityInformation info = api == null ? null : api.getLostInfo(level);
            if (info == null) {
                return;
            }
            processLostChunk(level, info, info.getChunkInfo(cx, cz), cx, cz);
        } catch (RuntimeException e) {
            if (!warned) {
                warned = true;
                VectorgaMod.LOGGER.warn("Vectorga: no se pudieron poner barriles en un chunk de Lost Cities", e);
            }
        }
    }

    /** Esporas (en cualquier chunk, haya edificio o no), después barriles y muebles de los edificios. */
    public static void processLostChunk(ServerLevel level, ILostCityInformation info, ILostChunkInfo chunk, int cx, int cz) {
        if (chunk == null) {
            return;
        }
        long worldSeed = level.getSeed();
        BlockPos origin = new BlockPos(cx << 4, 0, cz << 4);
        List<SporeBox> spores = SporeGen.zonesFor(info, chunk, worldSeed, cx, cz);
        boolean cellarSpores = false;
        if (!spores.isEmpty()) {
            SporeData data = SporeData.get(level);
            SporeBox cellar = chunk.getNumCellars() > 0
                    ? SporeBox.cellar(info.getRealHeight(chunk.getCityLevel()), chunk.getNumCellars()) : null;
            for (SporeBox b : spores) {
                data.add(cx, cz, b);
                SporeDecor.place(level, cx, cz, b, ExtraBarrels.seed(worldSeed, cx, cz, b.minY()));
                if (b.equals(cellar)) {
                    cellarSpores = true;
                } else if (chunk.getRailType() != null && chunk.getRailType().isStation()) {
                    fillFloor(level, origin, b.minY(), 0, 1.0, 2, ExtraBarrels.seed(worldSeed, cx, cz, -99), SPORE_TABLE);
                }
            }
        }
        if (!chunk.isCity() || chunk.getBuildingType() == null) {
            return;
        }
        int groundY = info.getRealHeight(chunk.getCityLevel());
        List<Integer> ys = ExtraBarrels.floorYs(groundY, chunk.getNumFloors(), chunk.getNumCellars());
        double chance = VectorgaConfig.BARREL_CHANCE.get();
        int max = VectorgaConfig.BARREL_MAX.get();
        int first = -Math.max(0, chunk.getNumCellars());
        java.util.Optional<String> own = OwnBuildings.typeOf(
                chunk.getBuildingId() == null ? null : chunk.getBuildingId().toString());
        for (int i = 0; i < ys.size(); i++) {
            int floorIndex = first + i;
            long seed = ExtraBarrels.seed(worldSeed, cx, cz, floorIndex);
            if (own.isPresent()) {
                // Edificio propio: siempre se ambienta con lo suyo y no lleva barriles extra (ya trae su loot).
                if (VectorgaConfig.FURNISH_ON.get()) {
                    FurnishingPlacer.furnish(level, origin, ys.get(i), floorIndex, seed, FurnishingPlacer.REGISTRY,
                            OwnBuildings.room(own.get(), floorIndex));
                }
                continue;
            }
            if (VectorgaConfig.FURNISH_ON.get()
                    && new java.util.Random(seed ^ 0xF00DL).nextDouble() < VectorgaConfig.FURNISH_CHANCE.get()) {
                FurnishingPlacer.furnish(level, origin, ys.get(i), floorIndex, seed, FurnishingPlacer.REGISTRY);
            }
            ResourceLocation table = cellarSpores && floorIndex < 0 ? SPORE_TABLE
                    : new ResourceLocation(ExtraBarrels.tableFor(floorIndex));
            fillFloor(level, origin, ys.get(i), floorIndex, chance, max, seed, table);
        }
    }

    /** El barril de Lootr (loot propio por jugador) si Lootr está instalado; si no, el de vanilla. */
    static BlockState barrel(Direction facing) {
        BlockState vanilla = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, facing);
        if (!ModList.get().isLoaded("lootr")) {
            return vanilla;
        }
        Block lootr = ForgeRegistries.BLOCKS.getValue(LOOTR_BARREL);
        if (lootr == null || lootr == Blocks.AIR) {
            return vanilla;
        }
        BlockState state = lootr.defaultBlockState();
        Property<?> prop = state.getBlock().getStateDefinition().getProperty("facing");
        if (prop != null && prop.getValueClass() == Direction.class) {
            @SuppressWarnings("unchecked")
            Property<Direction> dir = (Property<Direction>) prop;
            if (dir.getPossibleValues().contains(facing)) {
                state = state.setValue(dir, facing);
            }
        }
        return state;
    }

    /**
     * Pone barriles en un piso de 16x16 cuyo suelo está en {@code floorY} (los barriles quedan en floorY + 1),
     * contra una pared y mirando hacia afuera de ella, con la tabla de loot del piso.
     */
    public static void fillFloor(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex,
                                 double chance, int max, long seed) {
        fillFloor(level, chunkOrigin, floorY, floorIndex, chance, max, seed,
                new ResourceLocation(ExtraBarrels.tableFor(floorIndex)));
    }

    /** Igual, con una tabla de loot elegida a mano. */
    public static void fillFloor(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex,
                                 double chance, int max, long seed, ResourceLocation table) {
        Cell[][] grid = new Cell[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                grid[x][z] = classify(level, new BlockPos(chunkOrigin.getX() + x, floorY + 1, chunkOrigin.getZ() + z));
            }
        }
        for (int[] spot : BarrelSpots.pick(grid, max, chance, seed)) {
            int[] wall = BarrelSpots.wallSide(grid, spot[0], spot[1]);
            Direction facing = wall == null ? Direction.NORTH : Direction.fromDelta(-wall[0], 0, -wall[1]);
            BlockPos pos = new BlockPos(chunkOrigin.getX() + spot[0], floorY + 1, chunkOrigin.getZ() + spot[1]);
            level.setBlock(pos, barrel(facing == null ? Direction.NORTH : facing), 2);
            RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ pos.asLong()), pos, table);
        }
    }

    public static Cell classify(WorldGenLevel level, BlockPos feet) {
        BlockState at = level.getBlockState(feet);
        BlockState head = level.getBlockState(feet.above());
        if (isPassage(at) || isPassage(head)) {
            return Cell.PASSAGE;
        }
        if (at.isAir()) {
            BlockPos below = feet.below();
            boolean floor = level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
            return floor && head.isAir() ? Cell.FLOOR_AIR : Cell.NO_FLOOR;
        }
        return at.isCollisionShapeFullBlock(level, feet) ? Cell.WALL : Cell.NO_FLOOR;
    }

    static boolean isPassage(BlockState s) {
        return s.is(BlockTags.DOORS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.TRAPDOORS) || s.is(BlockTags.CLIMBABLE)
                || s.is(BlockTags.FENCE_GATES) || s.is(Tags.Blocks.GLASS) || s.is(Tags.Blocks.GLASS_PANES);
    }
}
