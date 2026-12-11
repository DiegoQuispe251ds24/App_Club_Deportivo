package com.club.deportivo.model;

/**
 * Fila de la tabla inscripcion_equipo (diagrama "InscripcionEquipo").
 * Clave primaria compuesta: (idCampeonato, idEquipo).
 */
public class InscripcionEquipo {
    public long idCampeonato;
    public long idEquipo;
    public String fechaInscripcion;
    /** FK a usuario.id: quién hizo la inscripción. */
    public long registradoPor;

    public String equipoNombre;
    public String delegadoNombre;
}
