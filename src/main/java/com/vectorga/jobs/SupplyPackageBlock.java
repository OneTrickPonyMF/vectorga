package com.vectorga.jobs;

import com.vectorga.registry.ModBlocks;
import com.vectorga.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.items.ItemHandlerHelper;

/** Paquete de suministros: solo lo toma el equipo al que le tocó, y solo el mismo día. */
public class SupplyPackageBlock extends BaseEntityBlock {
    public SupplyPackageBlock(Properties props) {
        super(props);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SupplyPackageBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.PAQUETE_BE.get(), SupplyPackageBlockEntity::serverTick);
    }

    /** Coloca un paquete para {@code team} y {@code day}. */
    public static void place(ServerLevel level, BlockPos pos, String team, long day) {
        level.setBlock(pos, ModBlocks.PAQUETE.get().defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof SupplyPackageBlockEntity be) {
            be.set(team, day);
        }
    }

    /** El jugador intenta tomarlo. Devuelve true si se lo llevó (y cumple su Recuperar y el de compañeros cerca). */
    public static boolean take(ServerLevel level, BlockPos pos, ServerPlayer p) {
        if (!(level.getBlockEntity(pos) instanceof SupplyPackageBlockEntity be)) {
            return false;
        }
        if (be.day() != JobData.today()) {
            level.removeBlock(pos, false);
            p.displayClientMessage(Component.translatable("vectorga.encargos.paquete_viejo"), true);
            return false;
        }
        if (!be.team().equals(Teams.teamKey(p))) {
            p.displayClientMessage(Component.translatable("vectorga.encargos.paquete_ajeno"), true);
            return false;
        }
        level.removeBlock(pos, false);
        ItemStack item = new ItemStack(ModItems.PAQUETE.get());
        item.getOrCreateTag().putString("Equipo", be.team());
        item.getOrCreateTag().putLong("Dia", be.day());
        ItemHandlerHelper.giveItemToPlayer(p, item);
        JobEvents.completeTarget(level, p, JobType.RECUPERAR, pos);
        return true;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            take(sl, pos, sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
