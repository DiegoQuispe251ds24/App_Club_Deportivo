package com.club.deportivo.model;

/**
 * Fila de la tabla usuario (acceso a la app). La contraseña nunca se guarda en texto plano.
 */
public class Usuario {
    public long id;
    public String email;
    public String passwordHash;
    public String passwordSalt;
    public String rol;
    public boolean activo = true;
    public boolean debeCambiarClave = true;
    /** Persona vinculada; null = cuenta técnica (solo permitido para ADMIN). */
    public Long personaId;
    public String fechaRegistro;

    /** Datos de la persona vinculada (se llenan con JOIN en los listados). */
    public String personaNombre;
    public boolean personaActiva = true;

    public boolean esAdmin() {
        return Rol.ADMIN.equals(rol);
    }
}
