package com.vectorga.spores;

import com.vectorga.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Decoración de una caja de esporas: hongos propios, musgo, sangre verde y cuerpos de Horror Element (si está
 * instalado; si no, eso se saltea).
 */
public final class SporeDecor {
    private static final int ATTEMPTS = 160;
    private static final String HORROR = "horror_element_mod";
    private static final List<String> BLOOD = List.of("green_blood_1", "green_blood_2", "acid_blood_1", "acid_blood_2");
    private static final List<String> BODIES = List.of("cordycepsfarmer", "scientist_body", "hazzmat_body",
            "rotten_body", "human_remains");
    private static final List<String> HANGING = List.of("hanging_corpse_1", "hanging_corpse_2");
    private static final Map<Block, Block> MOSSY = Map.of(
            Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS,
            Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE,
            Blocks.STONE_BRICK_STAIRS, Blocks.MOSSY_STONE_BRICK_STAIRS,
            Blocks.STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL, Blocks.MOSSY_STONE_BRICK_WALL,
            Blocks.COBBLESTONE_STAIRS, Blocks.MOSSY_COBBLESTONE_STAIRS,
            Blocks.COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_SLAB,
            Blocks.COBBLESTONE_WALL, Blocks.MOSSY_COBBLESTONE_WALL);

    private SporeDecor() {
    }

    /** Decora la caja y devuelve cuántos hongos de esporas puso. */
    public static int place(WorldGenLevel level, int cx, int cz, SporeBox box, long seed) {
        SporeDecorPlan plan = SporeDecorPlan.roll(seed);
        Random r = new Random(seed ^ 0x5B0E5L);
        int growths = 0;
        for (int i = 0; i < ATTEMPTS && growths < plan.growths(); i++) {
            BlockPos p = random(r, cx, cz, box);
            if (!level.getBlockState(p).isAir()) {
                continue;
            }
            if (sturdyBelow(level, p)) {
                level.setBlock(p, ModBlocks.ESPORAS_SUELO.get().defaultBlockState(), 2);
                growths++;
            } else if (p.getY() + 1 <= box.maxY() + 1 && sturdyAbove(level, p)) {
                level.setBlock(p, ModBlocks.ESPORAS_COLGANTES.get().defaultBlockState(), 2);
                growths++;
            }
        }
        int moss = 0;
        for (int i = 0; i < ATTEMPTS && moss < plan.moss(); i++) {
            BlockPos p = random(r, cx, cz, box);
            BlockState st = level.getBlockState(p);
            if (st.isAir()) {
                if (sturdyBelow(level, p)) {
                    level.setBlock(p, Blocks.MOSS_CARPET.defaultBlockState(), 2);
                    moss++;
                }
                continue;
            }
            Block mossy = MOSSY.get(st.getBlock());
            if (mossy != null && touchesAir(level, p)) {
                level.setBlock(p, mossy.withPropertiesOf(st), 2);
                moss++;
            }
        }
        List<Block> blood = horror(BLOOD);
        for (int i = 0, placed = 0; !blood.isEmpty() && i < ATTEMPTS && placed < plan.blood(); i++) {
            BlockPos p = random(r, cx, cz, box);
            if (level.getBlockState(p).isAir() && sturdyBelow(level, p)) {
                level.setBlock(p, facing(blood.get(r.nextInt(blood.size())).defaultBlockState(), r), 2);
                placed++;
            }
        }
        List<Block> bodies = horror(BODIES);
        if (plan.body() && !bodies.isEmpty()) {
            for (int i = 0; i < ATTEMPTS; i++) {
                BlockPos p = random(r, cx, cz, box);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && sturdyBelow(level, p)) {
                    level.setBlock(p, facing(bodies.get(r.nextInt(bodies.size())).defaultBlockState(), r), 2);
                    break;
                }
            }
        }
        List<Block> hanging = horror(HANGING);
        if (plan.hanging() && !hanging.isEmpty()) {
            for (int i = 0; i < ATTEMPTS; i++) {
                BlockPos p = random(r, cx, cz, box);
                if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isAir() && sturdyAbove(level, p)) {
                    level.setBlock(p, facing(hanging.get(r.nextInt(hanging.size())).defaultBlockState(), r), 2);
                    break;
                }
            }
        }
        return growths;
    }

    private static BlockPos random(Random r, int cx, int cz, SporeBox box) {
        return new BlockPos((cx << 4) + r.nextInt(16), box.minY() + r.nextInt(box.maxY() - box.minY() + 1),
                (cz << 4) + r.nextInt(16));
    }

    private static boolean sturdyBelow(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP);
    }

    private static boolean sturdyAbove(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p.above()).isFaceSturdy(level, p.above(), Direction.DOWN);
    }

    private static boolean touchesAir(WorldGenLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(p.relative(d)).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static BlockState facing(BlockState s, Random r) {
        if (s.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.from2DDataValue(r.nextInt(4)));
        }
        return s;
    }

    /** Bloques de Horror Element que existen (ninguno si el mod no está). */
    private static List<Block> horror(List<String> names) {
        List<Block> out = new ArrayList<>();
        for (String n : names) {
            ResourceLocation id = new ResourceLocation(HORROR, n);
            if (ForgeRegistries.BLOCKS.containsKey(id)) {
                out.add(ForgeRegistries.BLOCKS.getValue(id));
            }
        }
        return out;
    }
}
