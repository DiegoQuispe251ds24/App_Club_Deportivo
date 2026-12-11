package com.club.deportivo.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Conversión de fechas. En SQLite se guardan como texto ISO (yyyy-MM-dd) para poder
 * compararlas y ordenarlas directamente en SQL.
 */
public final class FechaUtils {

    private static final DateTimeFormatter VISTA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private FechaUtils() { }

    public static LocalDate parsear(String iso) {
        if (iso == null || iso.isEmpty()) return null;
        try {
            return LocalDate.parse(iso);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** yyyy-MM-dd → dd/MM/yyyy */
    public static String aVista(String iso) {
        LocalDate f = parsear(iso);
        return f == null ? "" : f.format(VISTA);
    }

    public static int edad(String iso) {
        LocalDate f = parsear(iso);
        return f == null ? 0 : Period.between(f, LocalDate.now()).getYears();
    }

    /** MaterialDatePicker trabaja en milisegundos UTC. */
    public static String desdeMillisUtc(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString();
    }

    public static long aMillisUtc(String iso) {
        LocalDate f = parsear(iso);
        if (f == null) return System.currentTimeMillis();
        return f.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }
}
