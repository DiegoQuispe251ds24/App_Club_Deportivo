package com.club.deportivo.model;

/** Estado de un campeonato. Se guarda como texto en campeonato.estado. */
public enum EstadoCampeonato {
    PLANIFICADO, EN_CURSO, FINALIZADO;

    public static EstadoCampeonato desdeBd(String valor) {
        return valor == null ? PLANIFICADO : valueOf(valor);
    }
}
