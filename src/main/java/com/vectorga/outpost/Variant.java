package com.vectorga.outpost;

/** Tipos de puesto. Los grandes tienen médico y armero además del comerciante general. */
public enum Variant {
    FEDRA("fedra", true),
    LUCIERNAGAS("luciernagas", false);

    private final String id;
    private final boolean large;

    Variant(String id, boolean large) {
        this.id = id;
        this.large = large;
    }

    public String id() {
        return id;
    }

    public boolean large() {
        return large;
    }

    public static Variant byId(String id) {
        for (Variant v : values()) {
            if (v.id.equals(id)) {
                return v;
            }
        }
        throw new IllegalArgumentException("puesto desconocido: " + id);
    }
}
