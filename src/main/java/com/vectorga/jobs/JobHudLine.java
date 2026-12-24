package com.vectorga.jobs;

/** Qué muestra cada encargo en la ventanita de encargos (sin Minecraft: se prueba en local). */
public final class JobHudLine {
    /** Marca de encargo cumplido sin cobrar. */
    public static final String DONE = "✔";

    private JobHudLine() {
    }

    /**
     * Avance a la derecha de la fila: "7/12", el tilde si está cumplido, o null si se muestra el rumbo.
     * En Conseguir, {@code held} es cuánto lleva encima y {@code needed} cuánto pide el pedido.
     */
    public static String progress(Job j, int held, int needed) {
        if (j.state() == Job.State.CUMPLIDO) {
            return DONE;
        }
        return switch (j.type()) {
            case CAZAR -> j.progress() + "/" + j.amount();
            case CONSEGUIR -> Math.min(Math.max(0, held), needed) + "/" + needed;
            case RECUPERAR, LIMPIAR -> null;
        };
    }

    /** Clave de traducción del nombre de la fila. */
    public static String labelKey(Job j) {
        return switch (j.type()) {
            case CAZAR -> "vectorga.hud.cazar_" + j.target();
            case CONSEGUIR -> "vectorga.hud.conseguir";
            case RECUPERAR -> inSpores(j) ? "vectorga.hud.recuperar_esporas" : "vectorga.hud.recuperar";
            case LIMPIAR -> "vectorga.hud.limpiar";
        };
    }

    /** El paquete de Recuperar está en una zona de esporas (destino "x,y,z,esporas"). */
    public static boolean inSpores(Job j) {
        return j.target() != null && j.target().endsWith(",esporas");
    }
}
