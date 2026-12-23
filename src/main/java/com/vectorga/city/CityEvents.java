package com.vectorga.city;

import com.vectorga.VectorgaConfig;
import com.vectorga.VectorgaMod;
import com.vectorga.city.BarrelSpots.Cell;
import java.util.List;
import mcjty.lostcities.api.ILostChunkInfo;
import mcjty.lostcities.api.ILostCityInformation;
import mcjty.lostcities.api.LostCityEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Barriles extra con loot en los pisos de los edificios de Lost Cities, al generarse cada chunk de ciudad. */
public final class CityEvents {
    private static volatile boolean warned;

    private CityEvents() {}

    @SubscribeEvent
    public static void onPostGen(LostCityEvent.PostGenCityChunkEvent event) {
        try {
            WorldGenLevel level = event.getWorld();
            ILostCityInformation info = event.getLostCities().getLostInfo(level.getLevel());
            if (info == null) {
                return;
            }
            int cx = event.getChunkX();
            int cz = event.getChunkZ();
            ILostChunkInfo chunk = info.getChunkInfo(cx, cz);
            if (chunk == null || !chunk.isCity() || chunk.getBuildingType() == null) {
                return;
            }
            int groundY = info.getRealHeight(chunk.getCityLevel());
            List<Integer> ys = ExtraBarrels.floorYs(groundY, chunk.getNumFloors(), chunk.getNumCellars());
            BlockPos origin = new BlockPos(cx << 4, 0, cz << 4);
            double chance = VectorgaConfig.BARREL_CHANCE.get();
            int max = VectorgaConfig.BARREL_MAX.get();
            int first = -Math.max(0, chunk.getNumCellars());
            for (int i = 0; i < ys.size(); i++) {
                int floorIndex = first + i;
                fillFloor(level, origin, ys.get(i), floorIndex, chance, max,
                        ExtraBarrels.seed(level.getSeed(), cx, cz, floorIndex));
            }
        } catch (RuntimeException e) {
            if (!warned) {
                warned = true;
                VectorgaMod.LOGGER.warn("Vectorga: no se pudieron poner barriles en un chunk de Lost Cities", e);
            }
        }
    }

    /**
     * Pone barriles en un piso de 16x16 cuyo suelo está en {@code floorY} (los barriles quedan en floorY + 1),
     * contra una pared y mirando hacia afuera de ella, con la tabla de loot del piso.
     */
    public static void fillFloor(WorldGenLevel level, BlockPos chunkOrigin, int floorY, int floorIndex,
                                 double chance, int max, long seed) {
        Cell[][] grid = new Cell[16][16];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                grid[x][z] = classify(level, new BlockPos(chunkOrigin.getX() + x, floorY + 1, chunkOrigin.getZ() + z));
            }
        }
        ResourceLocation table = new ResourceLocation(ExtraBarrels.tableFor(floorIndex));
        for (int[] spot : BarrelSpots.pick(grid, max, chance, seed)) {
            int[] wall = BarrelSpots.wallSide(grid, spot[0], spot[1]);
            Direction facing = wall == null ? Direction.NORTH : Direction.fromDelta(-wall[0], 0, -wall[1]);
            BlockPos pos = new BlockPos(chunkOrigin.getX() + spot[0], floorY + 1, chunkOrigin.getZ() + spot[1]);
            BlockState state = Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,
                    facing == null ? Direction.NORTH : facing);
            level.setBlock(pos, state, 2);
            RandomizableContainerBlockEntity.setLootTable(level, RandomSource.create(seed ^ pos.asLong()), pos, table);
        }
    }

    static Cell classify(WorldGenLevel level, BlockPos feet) {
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
