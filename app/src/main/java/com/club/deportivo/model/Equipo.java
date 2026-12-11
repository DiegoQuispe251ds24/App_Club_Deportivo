package com.club.deportivo.model;

/**
 * Fila de la tabla equipo (diagrama "Equipo").
 * dniDelegado es FK a persona.dni y es único: cada delegado representa como máximo un equipo.
 */
public class Equipo {
    public long id;
    public String dniDelegado;
    public String nombre;
    public String logotipoUrl;
    public EstadoEquipo estado = EstadoEquipo.ACTIVO;

    /** Nombre del delegado (se llena con JOIN en los listados). */
    public String delegadoNombre;
}
