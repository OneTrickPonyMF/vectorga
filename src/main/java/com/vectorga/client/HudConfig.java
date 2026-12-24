package com.vectorga.client;

import net.minecraftforge.common.ForgeConfigSpec;

/** Dónde va la ventanita de encargos y esporas (vectorga-client.toml, cada jugador la ajusta en su PC). */
public final class HudConfig {
    public enum Side { IZQUIERDA, DERECHA }

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.EnumValue<Side> SIDE;
    public static final ForgeConfigSpec.DoubleValue HEIGHT;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.comment("Ventanita de encargos y estado de esporas").push("hud");
        SIDE = b.comment("Lado de la pantalla: IZQUIERDA o DERECHA").defineEnum("lado", Side.IZQUIERDA);
        HEIGHT = b.comment("Altura donde empieza, de 0 (arriba) a 1 (abajo)").defineInRange("altura", 0.30, 0.0, 0.9);
        b.pop();
        SPEC = b.build();
    }

    private HudConfig() {
    }

    static boolean left() {
        try {
            return SIDE.get() == Side.IZQUIERDA;
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    static int top(int screenHeight) {
        double h;
        try {
            h = HEIGHT.get();
        } catch (IllegalStateException notLoaded) {
            h = 0.30;
        }
        return Math.max(6, (int) (screenHeight * h));
    }
}
