package com.club.deportivo.util;

import android.util.Patterns;

/**
 * Reglas de validación de los formularios.
 */
public final class Validaciones {

    public static final int CLAVE_MIN = 8;

    private Validaciones() { }

    public static boolean vacio(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** DNI peruano: exactamente 8 dígitos. */
    public static boolean dniValido(String dni) {
        return dni != null && dni.matches("\\d{8}");
    }

    public static boolean emailValido(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches();
    }

    /** Celular peruano (9 dígitos empezando en 9) o número con 7 a 15 dígitos y "+" opcional. */
    public static boolean telefonoValido(String tel) {
        if (tel == null) return false;
        String t = tel.replaceAll("[\\s-]", "");
        return t.matches("9\\d{8}") || t.matches("\\+?\\d{7,15}");
    }

    /** Mínimo 8 caracteres, con al menos una letra y un número. */
    public static boolean claveValida(String clave) {
        return clave != null
                && clave.length() >= CLAVE_MIN
                && clave.matches(".*[A-Za-z].*")
                && clave.matches(".*\\d.*");
    }
}
