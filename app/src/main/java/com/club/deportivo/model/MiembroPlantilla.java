package com.club.deportivo.model;

/**
 * Un jugador dentro de la plantilla de un equipo en un campeonato (tabla plantilla).
 * Se usa tanto para la lista de un equipo como para el historial de un jugador.
 */
public class MiembroPlantilla {
    public long idCampeonato;
    public String campeonatoNombre;
    public int campeonatoAnio;
    public long idEquipo;
    public String equipoNombre;
    public long idPersona;
    public String dni;
    public String nombre;
    public String apellidos;
    /** Posición del jugador (texto guardado en persona.posicion); puede ser null. */
    public String posicion;
    /** Número de camiseta; null si no tiene asignado. */
    public Integer dorsal;

    public String nombreCompleto() {
        return nombre + " " + apellidos;
    }
}
