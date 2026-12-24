package com.vectorga.registry;

import com.vectorga.VectorgaMod;
import com.vectorga.jobs.SupplyPackageBlock;
import com.vectorga.jobs.SupplyPackageBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, VectorgaMod.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, VectorgaMod.MOD_ID);

    /** Paquete de suministros de los encargos "Recuperar" (no se rompe: se toma con clic derecho). */
    public static final RegistryObject<Block> PAQUETE = BLOCKS.register("paquete",
            () -> new SupplyPackageBlock(BlockBehaviour.Properties.of().strength(-1F, 3600000F).sound(SoundType.WOOL)
                    .noOcclusion().noLootTable()));

    /** Hongo de esporas sobre el piso (decorativo, sin colisión, no dropea nada). */
    public static final RegistryObject<Block> ESPORAS_SUELO = BLOCKS.register("esporas_suelo",
            () -> new com.vectorga.spores.SporeGrowthBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion()
                    .instabreak().sound(SoundType.MOSS_CARPET).noLootTable().replaceable(), false));

    /** Hilos de esporas colgando del techo (decorativo). */
    public static final RegistryObject<Block> ESPORAS_COLGANTES = BLOCKS.register("esporas_colgantes",
            () -> new com.vectorga.spores.SporeGrowthBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion()
                    .instabreak().sound(SoundType.HANGING_ROOTS).noLootTable().replaceable(), true));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<SupplyPackageBlockEntity>> PAQUETE_BE = BLOCK_ENTITIES.register(
            "paquete", () -> BlockEntityType.Builder.of(SupplyPackageBlockEntity::new, PAQUETE.get()).build(null));

    private ModBlocks() {
    }
}
