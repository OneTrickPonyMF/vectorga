package com.vectorga.guns;

import java.util.List;
import java.util.Set;

/** Lógica pura para elegir el modo de disparo de un arma de TACZ que llegó sin uno válido. */
public final class FireModePick {
    private static final Set<String> VALID = Set.of("AUTO", "SEMI", "BURST");

    private FireModePick() {
    }

    /** Primer modo válido que admite el arma; SEMI si no admite ninguno conocido. */
    public static String pick(List<String> modes) {
        if (modes != null) {
            for (String m : modes) {
                if (VALID.contains(m)) {
                    return m;
                }
            }
        }
        return "SEMI";
    }

    /** Hay que arreglarla si es un arma (tiene GunId) y su GunFireMode falta o no es válido. */
    public static boolean needsFix(boolean hasGunId, String currentMode) {
        return hasGunId && (currentMode == null || !VALID.contains(currentMode));
    }
}
