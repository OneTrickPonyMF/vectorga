package com.vectorga.jobs;

import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/** El "día" de los encargos: empieza a la hora de renovación local (por defecto 06:00 de Argentina). */
public final class DailyCycle {
    private DailyCycle() {
    }

    /** Días desde 1970 contando que cada día empieza a {@code renewAt} hora local. */
    public static long dayKey(Instant now, ZoneId zone, LocalTime renewAt) {
        ZonedDateTime local = now.atZone(zone);
        long day = local.toLocalDate().toEpochDay();
        return local.toLocalTime().isBefore(renewAt) ? day - 1 : day;
    }
}
