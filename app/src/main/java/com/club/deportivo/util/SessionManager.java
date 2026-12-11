package com.club.deportivo.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.club.deportivo.model.Rol;
import com.club.deportivo.model.Usuario;

/**
 * Guarda la sesión del usuario en SharedPreferences (solo id, email y rol, nunca la contraseña).
 */
public class SessionManager {

    private static final String PREFS = "sesion";
    private static final String K_ID = "usuario_id";
    private static final String K_EMAIL = "email";
    private static final String K_ROL = "rol";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void iniciar(Usuario u) {
        prefs.edit()
                .putLong(K_ID, u.id)
                .putString(K_EMAIL, u.email)
                .putString(K_ROL, u.rol)
                .apply();
    }

    public void cerrar() {
        prefs.edit().clear().apply();
    }

    public boolean haySesion() {
        return prefs.getLong(K_ID, 0) > 0;
    }

    public long getUsuarioId() {
        return prefs.getLong(K_ID, 0);
    }

    public String getEmail() {
        return prefs.getString(K_EMAIL, "");
    }

    public String getRol() {
        return prefs.getString(K_ROL, "");
    }

    public boolean esAdmin() {
        return Rol.ADMIN.equals(getRol());
    }

    public boolean esDelegado() {
        return Rol.DELEGADO.equals(getRol());
    }

    public boolean esJugador() {
        return Rol.JUGADOR.equals(getRol());
    }
}
