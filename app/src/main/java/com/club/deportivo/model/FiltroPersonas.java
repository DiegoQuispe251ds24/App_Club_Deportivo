package com.club.deportivo.model;

/**
 * Criterios de búsqueda de la lista de personas.
 */
public class FiltroPersonas {
    public static final int TIPO_TODOS = 0;
    public static final int TIPO_JUGADORES = 1;
    public static final int TIPO_DELEGADOS = 2;

    public String texto = "";
    public int tipo = TIPO_TODOS;
    /** Si ambos son true o ambos false se muestran todos los estados. */
    public boolean activos = true;
    public boolean inactivos = false;
    /** null = todas las posiciones. */
    public Posicion posicion;
}
