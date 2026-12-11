package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.content.res.Resources;
import android.content.pm.ApplicationInfo;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.SQLException;
import android.util.Log;

import com.club.deportivo.R;
import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.data.DbContract.InscripcionT;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.data.DbContract.UsuarioT;
import com.club.deportivo.model.Rol;
import com.club.deportivo.util.PasswordUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDate;

/**
 * Crea y versiona la base de datos SQLite.
 * Se usa como singleton para compartir una sola conexión en toda la app.
 */
public class DbHelper extends SQLiteOpenHelper {

    /** Cambiar a false para que la BD se cree solo con el administrador. */
    private static final boolean CARGAR_DATOS_DE_PRUEBA = true;

    public static final String ADMIN_EMAIL = "admin@club.pe";
    private static final String TAG = "ClubDeportivo";
    private static final SecureRandom RANDOM = new SecureRandom();
    /** Claves fijas SOLO para compilaciones de depuración (pruebas en el emulador). */
    private static final String CLAVE_ADMIN_PRUEBA = "Admin2026";
    private static final String CLAVE_DELEGADO_PRUEBA = "Delegado2026";
    private static final String CLAVE_JUGADOR_PRUEBA = "Jugador2026";

    private static volatile DbHelper instancia;

    public static DbHelper get(Context context) {
        if (instancia == null) {
            synchronized (DbHelper.class) {
                if (instancia == null) {
                    instancia = new DbHelper(context.getApplicationContext());
                }
            }
        }
        return instancia;
    }

    /** true solo en compilaciones de depuración: únicas en las que se muestran las claves iniciales. */
    private final boolean depuracion;

    private final Context contexto;

    private DbHelper(Context context) {
        super(context, DbContract.DB_NOMBRE, null, DbContract.DB_VERSION);
        contexto = context;
        depuracion = (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    /**
     * Clave inicial aleatoria de 10 caracteres (cumple Validaciones.claveValida).
     * Nunca se escribe en el código fuente: cada cuenta de prueba recibe la suya al crear la base de datos.
     */
    /** En depuración usa la clave de prueba fija; en otras compilaciones, una aleatoria. */
    private String claveInicial(String claveDePrueba) {
        return depuracion ? claveDePrueba : generarClaveInicial();
    }

    static String generarClaveInicial() {
        String letras = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";
        String digitos = "23456789";
        String todas = letras + digitos;
        StringBuilder sb = new StringBuilder(10);
        sb.append(letras.charAt(RANDOM.nextInt(letras.length())));
        sb.append(digitos.charAt(RANDOM.nextInt(digitos.length())));
        for (int i = 0; i < 8; i++) sb.append(todas.charAt(RANDOM.nextInt(todas.length())));
        return sb.toString();
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(DbContract.SQL_CREAR_PERSONA);
        db.execSQL(DbContract.SQL_CREAR_USUARIO);
        db.execSQL(DbContract.SQL_INDICE_PERSONA_NOMBRE);
        crearModuloCampeonato(db);

        StringBuilder cuentas = new StringBuilder();
        String claveAdmin = claveInicial(CLAVE_ADMIN_PRUEBA);
        insertarUsuario(db, ADMIN_EMAIL, claveAdmin, Rol.ADMIN, null, true);
        cuentas.append(ADMIN_EMAIL).append("  ").append(claveAdmin).append('\n');

        if (CARGAR_DATOS_DE_PRUEBA) {
            cargarDatosDePrueba(db, cuentas);
        }

        if (depuracion) {
            Log.w(TAG, "Cuentas iniciales (solo depuración). Deben cambiar la clave al ingresar:\n" + cuentas);
        }
    }

    /**
     * Migración NO destructiva: se conservan los datos existentes.
     * v1 -> v2: se agregan las tablas campeonato, equipo e inscripcion_equipo.
     * Para una versión futura, agregar aquí otro bloque "if (oldVersion < N)".
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            crearModuloCampeonato(db);          // incluye plantilla
        } else if (oldVersion < 3) {
            crearPlantilla(db);                 // v2 -> v3
        }
    }

    private void crearModuloCampeonato(SQLiteDatabase db) {
        db.execSQL(DbContract.SQL_CREAR_CAMPEONATO);
        db.execSQL(DbContract.SQL_CREAR_EQUIPO);
        db.execSQL(DbContract.SQL_CREAR_INSCRIPCION);
        db.execSQL(DbContract.SQL_INDICE_INSCRIPCION_EQUIPO);
        crearPlantilla(db);
    }

    private void crearPlantilla(SQLiteDatabase db) {
        db.execSQL(DbContract.SQL_CREAR_PLANTILLA);
        db.execSQL(DbContract.SQL_INDICE_PLANTILLA_PERSONA);
    }

    /**
     * Ejecuta res/raw/datos_prueba.sql, sentencia por sentencia. Un error en una sentencia
     * se registra en Logcat y no detiene el resto. Solo se usa al crear la base de datos.
     */
    private void ejecutarDatosDePrueba(SQLiteDatabase db) {
        StringBuilder sql = new StringBuilder();
        try (InputStream in = contexto.getResources().openRawResource(R.raw.datos_prueba);
             BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = r.readLine()) != null) {
                if (!linea.trim().startsWith("--")) sql.append(linea).append('\n');
            }
        } catch (IOException | Resources.NotFoundException e) {
            Log.e(TAG, "No se pudo leer datos_prueba.sql", e);
            return;
        }
        for (String sentencia : sql.toString().split(";")) {
            String s = sentencia.trim();
            if (s.isEmpty()) continue;
            try {
                db.execSQL(s);
            } catch (SQLException e) {
                Log.e(TAG, "Dato de prueba omitido: " + s, e);
            }
        }
    }

    // ---------------------------------------------------------------- datos iniciales

    private void cargarDatosDePrueba(SQLiteDatabase db, StringBuilder cuentas) {
        long p1 = insertarPersona(db, "45781236", "Carlos", "Ramírez Torres", "1998-03-14", true, false, "PORTERO", null, null, false);
        long p2 = insertarPersona(db, "47125896", "Luis", "Fernández Quispe", "2000-07-22", true, false, "DEFENSA", null, null, false);
        insertarPersona(db, "48963214", "Miguel", "Castillo Rojas", "1999-11-05", true, false, "MEDIOCAMPISTA", null, null, false);
        // Menor de edad: la fecha se calcula para que siempre tenga 15 años
        String fechaMenor = LocalDate.now().minusYears(15).minusMonths(2).toString();
        insertarPersona(db, "72365418", "Diego", "Huamán Flores", fechaMenor, true, false, "DELANTERO", null, null, true);
        insertarPersona(db, "46325871", "Jorge", "Salazar Vega", "1997-09-30", true, false, "DEFENSA", null, null, false);
        long p6 = insertarPersona(db, "41236987", "Rosa", "Mendoza Paredes", "1985-05-12", false, true, null, "987654321", "rosa.mendoza@correo.pe", false);
        insertarPersona(db, "40125478", "Pedro", "Gutiérrez Lara", "1982-01-25", true, true, "MEDIOCAMPISTA", "912345678", "pedro.gutierrez@correo.pe", false);

        // Inactivo, para probar los filtros
        long p8 = insertarPersona(db, "45896321", "Andrés", "Vargas Ríos", "1996-12-08", true, false, "DELANTERO", null, null, false);
        ContentValues inactivo = new ContentValues();
        inactivo.put(PersonaT.ACTIVO, 0);
        db.update(PersonaT.TABLA, inactivo, PersonaT.ID + " = ?", new String[]{String.valueOf(p8)});

        // Usuarios de prueba: clave aleatoria y cambio obligatorio al primer ingreso
        String claveDelegado = claveInicial(CLAVE_DELEGADO_PRUEBA);
        insertarUsuario(db, "delegado@club.pe", claveDelegado, Rol.DELEGADO, p6, true);
        cuentas.append("delegado@club.pe  ").append(claveDelegado).append('\n');
        String claveJugador = claveInicial(CLAVE_JUGADOR_PRUEBA);
        insertarUsuario(db, "jugador@club.pe", claveJugador, Rol.JUGADOR, p1, true);
        cuentas.append("jugador@club.pe  ").append(claveJugador).append('\n');
        // p2 queda sin acceso a propósito

        // Módulo Campeonato y Equipos
        long copa = insertarCampeonato(db, "Copa Apertura", "Apertura", 2026, "2026-03-01", "2026-06-30",
                3, 1, "EN_CURSO");
        insertarCampeonato(db, "Torneo Clausura 2025", "Clausura", 2025, "2025-08-01", "2025-11-30",
                3, 1, "FINALIZADO");
        long equipoA = insertarEquipo(db, "Unión Miraflores", "41236987", "ACTIVO");
        long equipoB = insertarEquipo(db, "Deportivo Los Andes", "40125478", "ACTIVO");
        long adminId = idUsuario(db, ADMIN_EMAIL);
        insertarInscripcion(db, copa, equipoA, adminId);
        insertarInscripcion(db, copa, equipoB, adminId);

        // Más campeonatos, equipos, jugadores y plantillas
        ejecutarDatosDePrueba(db);
    }

    private long insertarCampeonato(SQLiteDatabase db, String denominacion, String temporada, int anio,
                                    String inicio, String fin, int victoria, int empate, String estado) {
        ContentValues v = new ContentValues();
        v.put(CampeonatoT.DENOMINACION, denominacion);
        v.put(CampeonatoT.TEMPORADA, temporada);
        v.put(CampeonatoT.ANIO, anio);
        v.put(CampeonatoT.FECHA_INICIO, inicio);
        v.put(CampeonatoT.FECHA_FIN, fin);
        v.put(CampeonatoT.PUNTOS_VICTORIA, victoria);
        v.put(CampeonatoT.PUNTOS_EMPATE, empate);
        v.put(CampeonatoT.ESTADO, estado);
        return db.insertOrThrow(CampeonatoT.TABLA, null, v);
    }

    private long insertarEquipo(SQLiteDatabase db, String nombre, String dniDelegado, String estado) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.NOMBRE, nombre);
        v.put(EquipoT.DNI_DELEGADO, dniDelegado);
        v.put(EquipoT.ESTADO, estado);
        return db.insertOrThrow(EquipoT.TABLA, null, v);
    }

    private void insertarInscripcion(SQLiteDatabase db, long campeonatoId, long equipoId, long usuarioId) {
        ContentValues v = new ContentValues();
        v.put(InscripcionT.ID_CAMPEONATO, campeonatoId);
        v.put(InscripcionT.ID_EQUIPO, equipoId);
        v.put(InscripcionT.REGISTRADO_POR, usuarioId);
        db.insertOrThrow(InscripcionT.TABLA, null, v);
    }

    private long idUsuario(SQLiteDatabase db, String email) {
        try (android.database.Cursor c = db.rawQuery(
                "SELECT " + UsuarioT.ID + " FROM " + UsuarioT.TABLA + " WHERE " + UsuarioT.EMAIL + " = ?",
                new String[]{email})) {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        }
    }

    /**
     * Inserta una persona y devuelve su id.
     */
    private long insertarPersona(SQLiteDatabase db, String dni, String nombre, String apellidos,
                                 String fechaNac, boolean jugador, boolean delegado, String posicion,
                                 String telefono, String correo, boolean consentimiento) {
        ContentValues v = new ContentValues();
        v.put(PersonaT.DNI, dni);
        v.put(PersonaT.NOMBRE, nombre);
        v.put(PersonaT.APELLIDOS, apellidos);
        v.put(PersonaT.FECHA_NACIMIENTO, fechaNac);
        v.put(PersonaT.ES_JUGADOR, jugador ? 1 : 0);
        v.put(PersonaT.ES_DELEGADO, delegado ? 1 : 0);
        v.put(PersonaT.POSICION, posicion);
        v.put(PersonaT.TELEFONO, telefono);
        v.put(PersonaT.CORREO, correo);
        v.put(PersonaT.CONSENTIMIENTO, consentimiento ? 1 : 0);
        return db.insertOrThrow(PersonaT.TABLA, null, v);
    }

    private void insertarUsuario(SQLiteDatabase db, String email, String clave, String rol,
                                 Long personaId, boolean debeCambiar) {
        String salt = PasswordUtils.generarSalt();
        ContentValues v = new ContentValues();
        v.put(UsuarioT.EMAIL, email);
        v.put(UsuarioT.PASSWORD_SALT, salt);
        v.put(UsuarioT.PASSWORD_HASH, PasswordUtils.hash(clave, salt));
        v.put(UsuarioT.ROL, rol);
        v.put(UsuarioT.DEBE_CAMBIAR_CLAVE, debeCambiar ? 1 : 0);
        if (personaId == null) {
            v.putNull(UsuarioT.PERSONA_ID);
        } else {
            v.put(UsuarioT.PERSONA_ID, personaId);
        }
        db.insertOrThrow(UsuarioT.TABLA, null, v);
    }
}
