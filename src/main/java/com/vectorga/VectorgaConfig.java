package com.vectorga;

import net.minecraftforge.common.ForgeConfigSpec;

/** Configuración común: vectorga-common.toml. */
public final class VectorgaConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue BARREL_CHANCE;
    public static final ForgeConfigSpec.IntValue BARREL_MAX;
    public static final ForgeConfigSpec.IntValue COUPON_DROP_MIN;
    public static final ForgeConfigSpec.IntValue COUPON_DROP_MAX;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Loot de ciudades y cupones").push("loot");
        BARREL_CHANCE = b.comment("Chance de que un piso de un edificio de Lost Cities reciba barriles extra (0 a 1)")
                .defineInRange("barrilesChance", 0.35, 0.0, 1.0);
        BARREL_MAX = b.comment("Máximo de barriles extra por piso")
                .defineInRange("barrilesMax", 2, 0, 4);
        COUPON_DROP_MIN = b.comment("Cupones mínimos que suelta un saqueador al morir")
                .defineInRange("cuponesSaqueadorMin", 0, 0, 64);
        COUPON_DROP_MAX = b.comment("Cupones máximos que suelta un saqueador al morir")
                .defineInRange("cuponesSaqueadorMax", 3, 0, 64);
        b.pop();
        SPEC = b.build();
    }

    private VectorgaConfig() {
    }
}
