package com.club.deportivo.util;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash de contraseñas con PBKDF2-HMAC-SHA256 y una sal aleatoria por usuario.
 * Nunca se guarda la contraseña en texto plano; solo la sal y el hash (en Base64).
 */
public final class PasswordUtils {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256"; // disponible desde API 26
    private static final int ITERACIONES = 60_000;
    private static final int LONGITUD_BITS = 256;
    private static final int LONGITUD_SAL = 16;

    private PasswordUtils() { }

    public static String generarSalt() {
        byte[] sal = new byte[LONGITUD_SAL];
        new SecureRandom().nextBytes(sal);
        return Base64.encodeToString(sal, Base64.NO_WRAP);
    }

    public static String hash(String clave, String salBase64) {
        byte[] sal = Base64.decode(salBase64, Base64.NO_WRAP);
        PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), sal, ITERACIONES, LONGITUD_BITS);
        try {
            byte[] hash = SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).getEncoded();
            return Base64.encodeToString(hash, Base64.NO_WRAP);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new IllegalStateException("No se pudo calcular el hash de la contraseña", e);
        } finally {
            spec.clearPassword();
        }
    }

    /** Compara en tiempo constante para no filtrar información por tiempos de respuesta. */
    public static boolean verificar(String clave, String salBase64, String hashEsperado) {
        if (clave == null || salBase64 == null || hashEsperado == null) return false;
        byte[] calculado = Base64.decode(hash(clave, salBase64), Base64.NO_WRAP);
        byte[] esperado = Base64.decode(hashEsperado, Base64.NO_WRAP);
        return MessageDigest.isEqual(calculado, esperado);
    }

    /**
     * Puntaje de 0 a 4 para la barra de fuerza:
     * +1 por 8 o más caracteres, +1 mayúscula y minúscula, +1 número, +1 símbolo.
     */
    public static int fuerza(String clave) {
        if (clave == null || clave.isEmpty()) return 0;
        int puntos = 0;
        if (clave.length() >= 8) puntos++;
        if (!clave.equals(clave.toLowerCase()) && !clave.equals(clave.toUpperCase())) puntos++;
        if (clave.matches(".*\\d.*")) puntos++;
        if (clave.matches(".*[^A-Za-z0-9].*")) puntos++;
        return puntos;
    }
}
