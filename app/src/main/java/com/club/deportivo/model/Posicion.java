package com.club.deportivo.model;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.club.deportivo.R;

/**
 * Posición habitual del jugador. El nombre del enum es el valor guardado en SQLite.
 */
public enum Posicion {
    PORTERO(R.string.pos_portero),
    DEFENSA(R.string.pos_defensa),
    MEDIOCAMPISTA(R.string.pos_medio),
    DELANTERO(R.string.pos_delantero);

    @StringRes
    public final int etiqueta;

    Posicion(@StringRes int etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Convierte el texto guardado en la BD a enum (null si está vacío o no coincide). */
    @Nullable
    public static Posicion desdeBd(@Nullable String valor) {
        if (valor == null) return null;
        for (Posicion p : values()) {
            if (p.name().equals(valor)) return p;
        }
        return null;
    }
}
