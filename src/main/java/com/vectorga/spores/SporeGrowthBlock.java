package com.vectorga.spores;

import com.vectorga.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hongo de esporas decorativo: capa en el piso o hilos colgando del techo. Larga partículas de espora. */
public class SporeGrowthBlock extends Block {
    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape HANGING = Block.box(3, 4, 3, 13, 16, 13);
    private final boolean hanging;

    public SporeGrowthBlock(Properties props, boolean hanging) {
        super(props);
        this.hanging = hanging;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return hanging ? HANGING : FLOOR;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos support = hanging ? pos.above() : pos.below();
        return level.getBlockState(support).isFaceSturdy(level, support, hanging ? Direction.DOWN : Direction.UP);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos,
                                  BlockPos otherPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(3) != 0) {
            return;
        }
        double x = pos.getX() + r.nextDouble();
        double z = pos.getZ() + r.nextDouble();
        if (hanging) {
            level.addParticle(ModParticles.ESPORA.get(), x, pos.getY() + 0.3, z, 0, -0.004, 0);
        } else {
            level.addParticle(ModParticles.ESPORA.get(), x, pos.getY() + 0.15, z, 0, 0.006, 0);
        }
    }
}
