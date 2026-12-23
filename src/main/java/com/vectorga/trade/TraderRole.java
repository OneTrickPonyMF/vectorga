package com.vectorga.trade;

/** Roles de los comerciantes. El general está en todos los puestos; médico y armero solo en los grandes. */
public enum TraderRole {
    GENERAL("general"),
    MEDICO("medico"),
    ARMERO("armero");

    private final String id;

    TraderRole(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static TraderRole byId(String id) {
        for (TraderRole r : values()) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        return GENERAL;
    }
}
