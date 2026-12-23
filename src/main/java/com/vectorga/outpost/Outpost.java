package com.vectorga.outpost;

import com.vectorga.trade.TraderRole;
import java.util.Map;
import net.minecraft.core.BlockPos;

/**
 * Un puesto de comercio: centro (a la altura del piso), tipo, salida (afuera de la zona segura) y dónde va cada
 * comerciante (para volver a ponerlo si falta).
 */
public record Outpost(int id, BlockPos center, Variant variant, BlockPos exit, Map<TraderRole, BlockPos> traderSpots) {
}
