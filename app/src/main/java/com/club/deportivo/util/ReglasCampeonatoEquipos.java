package com.club.deportivo.util;

import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.EstadoEquipo;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Reglas de negocio del módulo Campeonato y Equipos.
 * Es Java puro (sin Android) para poder probarlas con tests unitarios en el JVM.
 */
public final class ReglasCampeonatoEquipos {

    public static final int NOMBRE_MIN = 3;
    public static final int NOMBRE_MAX = 60;
    public static final int ANIO_MIN = 2000;
    public static final int ANIO_MAX = 2100;

    /** Motivo por el que no se puede agregar un jugador a una plantilla. NINGUNO = se puede. */
    public enum ErrorPlantilla {
        NINGUNO, NO_ENCONTRADO, EQUIPO_NO_INSCRITO, EQUIPO_INACTIVO, CAMPEONATO_FINALIZADO,
        JUGADOR_NO_VALIDO, YA_EN_OTRO_EQUIPO, DORSAL_NO_VALIDO, DORSAL_OCUPADO
    }

    /** Motivo por el que no se puede agregar un jugador a una plantilla. NINGUNO = se puede. */
    public enum ErrorInscripcion {
        NINGUNO, NO_ENCONTRADO, YA_INSCRITO, CAMPEONATO_FINALIZADO, EQUIPO_INACTIVO, DELEGADO_NO_VALIDO
    }

    private ReglasCampeonatoEquipos() { }

    public static boolean nombreEquipoValido(String nombre) {
        if (nombre == null) return false;
        int largo = nombre.trim().length();
        return largo >= NOMBRE_MIN && largo <= NOMBRE_MAX;
    }

    /** Devuelve la fecha ISO o null si el texto no es una fecha válida. */
    public static LocalDate parseFecha(String texto) {
        if (texto == null) return null;
        try {
            return LocalDate.parse(texto.trim());
        } catch (java.time.format.DateTimeParseException e) {
            return null;
        }
    }

    /** Ambas fechas válidas y la de fin no anterior a la de inicio. */
    public static boolean fechasValidas(String inicio, String fin) {
        LocalDate i = parseFecha(inicio);
        LocalDate f = parseFecha(fin);
        return i != null && f != null && !f.isBefore(i);
    }

    /**
     * Compara nombres sin distinguir mayúsculas, incluidas las tildes y la Ñ.
     * (SQLite COLLATE NOCASE solo cubre ASCII, por eso la comparación se hace aquí.)
     */
    public static boolean nombresIguales(String a, String b) {
        if (a == null || b == null) return false;
        return a.trim().toLowerCase(Locale.ROOT).equals(b.trim().toLowerCase(Locale.ROOT));
    }

    public static boolean anioValido(int anio) {
        return anio >= ANIO_MIN && anio <= ANIO_MAX;
    }

    /** Puntos no negativos y el empate no puede valer más que la victoria. */
    public static boolean puntosValidos(int victoria, int empate) {
        return victoria >= 0 && empate >= 0 && empate <= victoria;
    }

    /** Un campeonato finalizado ya no admite cambios en sus inscripciones. */
    public static boolean permiteCambiarInscripciones(EstadoCampeonato estado) {
        return estado != EstadoCampeonato.FINALIZADO;
    }

    /**
     * Decide si un equipo puede inscribirse en un campeonato.
     * @param delegadoValido true si el DNI del delegado corresponde a una persona activa con rol de delegado.
     * @param yaInscrito true si el equipo ya está inscrito en ese campeonato.
     */
    public static ErrorInscripcion validarInscripcion(EstadoCampeonato campeonato, EstadoEquipo equipo,
                                                      boolean delegadoValido, boolean yaInscrito) {
        if (yaInscrito) return ErrorInscripcion.YA_INSCRITO;
        if (campeonato == null || equipo == null) return ErrorInscripcion.NO_ENCONTRADO;
        if (!permiteCambiarInscripciones(campeonato)) return ErrorInscripcion.CAMPEONATO_FINALIZADO;
        if (equipo != EstadoEquipo.ACTIVO) return ErrorInscripcion.EQUIPO_INACTIVO;
        if (!delegadoValido) return ErrorInscripcion.DELEGADO_NO_VALIDO;
        return ErrorInscripcion.NINGUNO;
    }

    /** Dorsal opcional: vacío o entre 1 y 99. */
    public static boolean dorsalValido(Integer dorsal) {
        return dorsal == null || (dorsal >= 1 && dorsal <= 99);
    }

    /**
     * Decide si un jugador puede entrar a la plantilla de un equipo.
     * @param equipoInscrito true si el equipo está inscrito en el campeonato.
     * @param jugadorValido true si la persona es jugador activo.
     * @param yaEnCampeonato true si el jugador ya está en la plantilla de algún equipo de ese campeonato.
     * @param dorsalOcupado true si otro jugador del mismo equipo ya usa ese dorsal.
     */
    public static ErrorPlantilla validarPlantilla(EstadoCampeonato campeonato, EstadoEquipo equipo,
                                                  boolean equipoInscrito, boolean jugadorValido,
                                                  boolean yaEnCampeonato, Integer dorsal, boolean dorsalOcupado) {
        if (campeonato == null || equipo == null) return ErrorPlantilla.NO_ENCONTRADO;
        if (!permiteCambiarInscripciones(campeonato)) return ErrorPlantilla.CAMPEONATO_FINALIZADO;
        if (!equipoInscrito) return ErrorPlantilla.EQUIPO_NO_INSCRITO;
        if (equipo != EstadoEquipo.ACTIVO) return ErrorPlantilla.EQUIPO_INACTIVO;
        if (!jugadorValido) return ErrorPlantilla.JUGADOR_NO_VALIDO;
        if (yaEnCampeonato) return ErrorPlantilla.YA_EN_OTRO_EQUIPO;
        if (!dorsalValido(dorsal)) return ErrorPlantilla.DORSAL_NO_VALIDO;
        if (dorsalOcupado) return ErrorPlantilla.DORSAL_OCUPADO;
        return ErrorPlantilla.NINGUNO;
    }
}
