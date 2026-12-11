package com.club.deportivo.model;

/**
 * Roles de usuario. Se guardan como texto en la columna usuario.rol.
 */
public final class Rol {
    public static final String ADMIN = "ADMIN";
    public static final String DELEGADO = "DELEGADO";
    public static final String JUGADOR = "JUGADOR";

    private Rol() { }
}
