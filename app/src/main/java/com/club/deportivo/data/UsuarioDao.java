package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import androidx.annotation.Nullable;

import com.club.deportivo.data.DbContract.UsuarioT;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.util.PasswordUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Acceso a datos de la tabla usuario. Las contraseñas se guardan como hash PBKDF2 + salt.
 * Todos los métodos son bloqueantes: llamarlos desde un hilo de fondo.
 */
public class UsuarioDao {

    /** Resultado del intento de ingreso. */
    public enum ResultadoLogin { OK, CREDENCIALES_INCORRECTAS, CUENTA_INACTIVA }

    public static class Autenticacion {
        public final ResultadoLogin resultado;
        @Nullable public final Usuario usuario;

        Autenticacion(ResultadoLogin resultado, @Nullable Usuario usuario) {
            this.resultado = resultado;
            this.usuario = usuario;
        }
    }

    private static final String SELECT_BASE =
            "SELECT u.*, (p.nombre || ' ' || p.apellidos) AS persona_nombre, p.activo AS persona_activa " +
            "FROM usuario u LEFT JOIN persona p ON p.id = u.persona_id ";

    private final DbHelper helper;

    public UsuarioDao(Context context) {
        this.helper = DbHelper.get(context);
    }

    // ------------------------------------------------------------------ autenticación

    public Autenticacion autenticar(String email, String clave) {
        Usuario u = obtenerPorEmail(email);
        if (u == null || !PasswordUtils.verificar(clave, u.passwordSalt, u.passwordHash)) {
            return new Autenticacion(ResultadoLogin.CREDENCIALES_INCORRECTAS, null);
        }
        if (!u.activo || !u.personaActiva) {
            return new Autenticacion(ResultadoLogin.CUENTA_INACTIVA, null);
        }
        return new Autenticacion(ResultadoLogin.OK, u);
    }

    /** Verifica la clave actual y guarda la nueva; quita la obligación de cambiarla. */
    public boolean cambiarClave(long usuarioId, String claveActual, String claveNueva) {
        Usuario u = obtener(usuarioId);
        if (u == null || !PasswordUtils.verificar(claveActual, u.passwordSalt, u.passwordHash)) {
            return false;
        }
        guardarClave(usuarioId, claveNueva, false);
        return true;
    }

    // ------------------------------------------------------------------ consultas

    public List<Usuario> listar() {
        String sql = SELECT_BASE + "ORDER BY u.rol, u.email COLLATE NOCASE";
        return leerLista(helper.getReadableDatabase().rawQuery(sql, null));
    }

    @Nullable
    public Usuario obtener(long id) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.id = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    @Nullable
    public Usuario obtenerPorEmail(String email) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.email = ? COLLATE NOCASE",
                new String[]{normalizar(email)}));
        return r.isEmpty() ? null : r.get(0);
    }

    @Nullable
    public Usuario obtenerPorPersona(long personaId) {
        List<Usuario> r = leerLista(helper.getReadableDatabase().rawQuery(
                SELECT_BASE + "WHERE u.persona_id = ?", new String[]{String.valueOf(personaId)}));
        return r.isEmpty() ? null : r.get(0);
    }

    public boolean existeEmail(String email, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM usuario WHERE email = ? COLLATE NOCASE AND id <> ? LIMIT 1",
                new String[]{normalizar(email), String.valueOf(excluirId)})) {
            return c.moveToFirst();
        }
    }

    // ------------------------------------------------------------------ escritura

    /** Crea el usuario con la contraseña inicial; deberá cambiarla en el primer ingreso. */
    public long insertar(Usuario u, String claveInicial) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = aValores(u);
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(claveInicial, salt));
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, 1);
        return helper.getWritableDatabase().insertOrThrow(UsuarioT.TABLA, null, v);
    }

    /**
     * Actualiza email, rol, estado y persona. Si nuevaClave no es null, la restablece
     * y obliga a cambiarla en el siguiente ingreso.
     */
    public void actualizar(Usuario u, @Nullable String nuevaClave) {
        helper.getWritableDatabase().update(UsuarioT.TABLA, aValores(u),
                UsuarioT.ID + " = ?", new String[]{String.valueOf(u.id)});
        if (nuevaClave != null) {
            guardarClave(u.id, nuevaClave, true);
        }
    }

    private void guardarClave(long usuarioId, String clave, boolean debeCambiar) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = new ContentValues();
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(clave, salt));
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, debeCambiar ? 1 : 0);
        helper.getWritableDatabase().update(UsuarioT.TABLA, v,
                UsuarioT.ID + " = ?", new String[]{String.valueOf(usuarioId)});
    }

    // ------------------------------------------------------------------ mapeo

    private static String normalizar(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private ContentValues aValores(Usuario u) {
        ContentValues v = new ContentValues();
        v.put(UsuarioT.EMAIL, normalizar(u.email));
        v.put(UsuarioT.ROL, u.rol);
        v.put(UsuarioT.ACTIVO, u.activo ? 1 : 0);
        if (u.personaId == null) {
            v.putNull(UsuarioT.PERSONA_ID);
        } else {
            v.put(UsuarioT.PERSONA_ID, u.personaId);
        }
        return v;
    }

    private List<Usuario> leerLista(Cursor c) {
        List<Usuario> lista = new ArrayList<>();
        try {
            int iId = c.getColumnIndexOrThrow(UsuarioT.ID);
            int iEmail = c.getColumnIndexOrThrow(UsuarioT.EMAIL);
            int iHash = c.getColumnIndexOrThrow(UsuarioT.PASSWORD_HASH);
            int iSalt = c.getColumnIndexOrThrow(UsuarioT.PASSWORD_SALT);
            int iRol = c.getColumnIndexOrThrow(UsuarioT.ROL);
            int iActivo = c.getColumnIndexOrThrow(UsuarioT.ACTIVO);
            int iDebeCambiar = c.getColumnIndexOrThrow(UsuarioT.DEBE_CAMBIAR_CLAVE);
            int iPersona = c.getColumnIndexOrThrow(UsuarioT.PERSONA_ID);
            int iReg = c.getColumnIndexOrThrow(UsuarioT.FECHA_REGISTRO);
            int iPersonaNombre = c.getColumnIndexOrThrow("persona_nombre");
            int iPersonaActiva = c.getColumnIndexOrThrow("persona_activa");

            while (c.moveToNext()) {
                Usuario u = new Usuario();
                u.id = c.getLong(iId);
                u.email = c.getString(iEmail);
                u.passwordHash = c.getString(iHash);
                u.passwordSalt = c.getString(iSalt);
                u.rol = c.getString(iRol);
                u.activo = c.getInt(iActivo) == 1;
                u.debeCambiarClave = c.getInt(iDebeCambiar) == 1;
                u.personaId = c.isNull(iPersona) ? null : c.getLong(iPersona);
                u.fechaRegistro = c.getString(iReg);
                u.personaNombre = c.getString(iPersonaNombre);
                u.personaActiva = c.isNull(iPersonaActiva) || c.getInt(iPersonaActiva) == 1;
                lista.add(u);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
