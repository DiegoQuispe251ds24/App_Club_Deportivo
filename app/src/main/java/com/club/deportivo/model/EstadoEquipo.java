package com.club.deportivo.model;

/** Estado de un equipo. Se guarda como texto en equipo.estado. */
public enum EstadoEquipo {
    ACTIVO, INACTIVO;

    public static EstadoEquipo desdeBd(String valor) {
        return valor == null ? ACTIVO : valueOf(valor);
    }
}
