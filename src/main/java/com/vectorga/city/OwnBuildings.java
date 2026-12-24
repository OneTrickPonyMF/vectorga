package com.vectorga.city;

import java.util.List;
import java.util.Optional;

/** Los edificios propios de Vectorga (datos de Lost Cities en el namespace vectorga). Lógica pura. */
public final class OwnBuildings {
    /** Edificios de 1 chunk. */
    public static final List<String> SINGLE = List.of("almacen", "farmacia", "estacionamiento", "comisaria", "armeria");
    /** Edificios de 2x2 chunks (multiedificios): cada chunk es {@code <nombre><x><z>}. */
    public static final List<String> MULTI = List.of("supermercado", "hospital");
    public static final String NAMESPACE = "vectorga";

    private OwnBuildings() {
    }

    /** El ambiente de un piso de un edificio propio ({@code floorIndex} 0 = planta baja, negativos = sótanos). */
    public static Furnishing.Room room(String type, int floorIndex) {
        return switch (type) {
            case "hospital" -> floorIndex == 0 ? Furnishing.Room.HOSPITAL_GUARDIA : Furnishing.Room.HOSPITAL_SALA;
            case "farmacia" -> Furnishing.Room.FARMACIA;
            case "supermercado" -> Furnishing.Room.SUPERMERCADO;
            case "almacen" -> Furnishing.Room.ALMACEN;
            case "comisaria" -> Furnishing.Room.COMISARIA;
            case "armeria" -> Furnishing.Room.ARMERIA;
            default -> Furnishing.Room.ESTACIONAMIENTO;
        };
    }

    /** El tipo de edificio propio para un id de edificio de Lost Cities, o vacío si no es propio. */
    public static Optional<String> typeOf(String buildingId) {
        if (buildingId == null || !buildingId.startsWith(NAMESPACE + ":")) {
            return Optional.empty();
        }
        String name = buildingId.substring(NAMESPACE.length() + 1);
        if (SINGLE.contains(name)) {
            return Optional.of(name);
        }
        for (String m : MULTI) {
            if (name.length() == m.length() + 2 && name.startsWith(m) && name.substring(m.length()).matches("[01][01]")) {
                return Optional.of(m);
            }
        }
        return Optional.empty();
    }
}
