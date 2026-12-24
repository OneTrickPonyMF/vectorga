package com.vectorga.city;

import com.vectorga.VectorgaConfig;
import com.vectorga.city.BarrelSpots.Cell;
import com.vectorga.city.Furnishing.Placement;
import com.vectorga.city.Furnishing.Room;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

/** Amuebla un piso en el mundo según {@link Furnishing}. */
public final class FurnishingPlacer {
    static final String[] BARRICADES = {"barricadeoak", "barricadespruce", "barricade_birch", "barricade_darkoak"};

    /** Busca el bloque por id en el registro; null si el mod no está. */
    public static final Function<String, BlockState> REGISTRY = id -> {
        Block b = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
        return b == null || b == Blocks.AIR ? null : b.defaultBlockState();
    };

    private FurnishingPlacer() {}

    /** Amuebla el piso cuyo suelo está en {@code floorY}. Devuelve cuántos muebles puso. */
    public static int furnish(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex, long seed,
                              Function<String, BlockState> resolver) {
        return furnish(level, chunkOrigin, floorY, floorIndex, seed, resolver, null);
    }

    /** Igual, pero con un ambiente fijo ({@code room}); null sortea uno (edificios de Lost Cities). */
    public static int furnish(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex, long seed,
                              Function<String, BlockState> resolver, Room fixedRoom) {
        Cell[][] grid = new Cell[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                grid[x][z] = CityEvents.classify(level, pos(chunkOrigin, x, floorY + 1, z));
            }
        }
        Random rnd = new Random(seed ^ 0x9E3779B97F4A7C15L);
        Room picked = Furnishing.pickRoom(rnd.nextDouble());
        Room room = fixedRoom != null ? fixedRoom : picked;
        List<Placement> plan = Furnishing.plan(grid, room, VectorgaConfig.FURNITURE_MAX.get(), seed);
        Set<Long> taken = new HashSet<>();
        int placed = 0;
        for (Placement p : plan) {
            String id = p.piece().id();
            if (id.endsWith("television") && Furnishing.brokenTv(seed ^ Furnishing.key(p.x(), p.z()))) {
                BlockState broken = resolver.apply(Furnishing.HE + "broken_tv");
                if (broken != null) {
                    id = Furnishing.HE + "broken_tv";
                }
            }
            BlockState state = resolver.apply(id);
            if (state == null) {
                continue;
            }
            Direction facing;
            if (p.wallSide() != null) {
                Direction away = Direction.fromDelta(-p.wallSide()[0], 0, -p.wallSide()[1]);
                facing = Furnishing.frontOppositeToFacing(id) ? away.getOpposite() : away;
            } else {
                facing = Direction.Plane.HORIZONTAL.getRandomDirection(RandomSource.create(seed + p.x() * 31L + p.z()));
            }
            BlockPos at = pos(chunkOrigin, p.x(), floorY + 1, p.z());
            level.setBlock(at, withFacing(state, facing), 2);
            if (p.piece().loot() != null) {
                setLoot(level, at, p.piece().loot(), seed);
            }
            if (p.piece().above() != null && level.getBlockState(at.above()).isAir()) {
                BlockState top = resolver.apply(p.piece().above());
                if (top != null) {
                    level.setBlock(at.above(), withFacing(top, facing), 2);
                    if (p.piece().loot() != null) {
                        setLoot(level, at.above(), p.piece().loot(), seed + 1);
                    }
                }
            }
            taken.add(Furnishing.key(p.x(), p.z()));
            placed++;
        }
        for (int[] d : Furnishing.decay(grid, taken, VectorgaConfig.DECAY_MAX.get(), seed)) {
            BlockState state = resolver.apply(Furnishing.decayId(d[2]));
            if (state != null) {
                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(RandomSource.create(seed ^ (d[0] * 17L + d[1])));
                level.setBlock(pos(chunkOrigin, d[0], floorY + 1, d[1]), withFacing(state, facing), 2);
            }
        }
        if (floorIndex == 0 || floorIndex == 1) {
            barricadeWindows(level, chunkOrigin, floorY, seed, resolver);
        }
        return placed;
    }

    /** En el borde del chunk, cambia algunas ventanas (vidrio o paneles) por barricadas. */
    static void barricadeWindows(WorldGenLevel level, BlockPos chunkOrigin, int floorY, long seed,
                                 Function<String, BlockState> resolver) {
        double chance = VectorgaConfig.BARRICADE_CHANCE.get();
        if (chance <= 0) {
            return;
        }
        Random rnd = new Random(seed ^ 0xB4BB1CADEL);
        String kind = Furnishing.HE + BARRICADES[rnd.nextInt(BARRICADES.length)];
        BlockState barricade = resolver.apply(kind);
        if (barricade == null) {
            return;
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                if (x != 0 && x != 15 && z != 0 && z != 15) {
                    continue;
                }
                for (int dy = 1; dy <= 2; dy++) {
                    BlockPos at = pos(chunkOrigin, x, floorY + dy, z);
                    BlockState s = level.getBlockState(at);
                    if ((s.is(Tags.Blocks.GLASS) || s.is(Tags.Blocks.GLASS_PANES)) && rnd.nextDouble() < chance) {
                        Direction out = x == 0 ? Direction.WEST : x == 15 ? Direction.EAST : z == 0 ? Direction.NORTH : Direction.SOUTH;
                        level.setBlock(at, withFacing(barricade, out), 2);
                    }
                }
            }
        }
    }

    static void setLoot(WorldGenLevel level, BlockPos at, String table, long seed) {
        BlockEntity be = level.getBlockEntity(at);
        if (be instanceof RandomizableContainerBlockEntity) {
            RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ at.asLong()), at,
                    new ResourceLocation(table));
        }
    }

    static BlockState withFacing(BlockState state, Direction facing) {
        Property<?> prop = state.getBlock().getStateDefinition().getProperty("facing");
        if (prop != null && prop.getValueClass() == Direction.class) {
            @SuppressWarnings("unchecked")
            Property<Direction> dir = (Property<Direction>) prop;
            if (dir.getPossibleValues().contains(facing)) {
                return state.setValue(dir, facing);
            }
        }
        return state;
    }

    static BlockPos pos(BlockPos origin, int x, int y, int z) {
        return new BlockPos(origin.getX() + x, y, origin.getZ() + z);
    }
}
