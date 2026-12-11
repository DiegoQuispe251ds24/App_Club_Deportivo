package com.club.deportivo.model;

/**
 * Fila de la tabla campeonato (diagrama "Campeonato").
 * Las fechas se guardan como texto ISO yyyy-MM-dd.
 */
public class Campeonato {
    public long id;
    public String denominacion;
    public String temporada;
    public int anio;
    public String fechaInicio;
    public String fechaFin;
    public int puntosVictoria = 3;
    public int puntosEmpate = 1;
    public EstadoCampeonato estado = EstadoCampeonato.PLANIFICADO;
}
