package com.vectorga.jobs;

import com.vectorga.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Para qué equipo y qué día es el paquete. */
public class SupplyPackageBlockEntity extends BlockEntity {
    private String team = "";
    private long day = Long.MIN_VALUE;

    public SupplyPackageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.PAQUETE_BE.get(), pos, state);
    }

    public String team() {
        return team;
    }

    public long day() {
        return day;
    }

    public void set(String team, long day) {
        this.team = team;
        this.day = day;
        setChanged();
    }

    /** Cada 5 s: un paquete de otro día desaparece. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, SupplyPackageBlockEntity be) {
        if (level.getGameTime() % 100 == 0 && be.day != JobData.today()) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("Equipo", team);
        tag.putLong("Dia", day);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        team = tag.getString("Equipo");
        day = tag.getLong("Dia");
    }
}
