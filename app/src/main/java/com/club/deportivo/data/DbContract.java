package com.club.deportivo.data;

/**
 * Nombres de tablas y columnas, y sentencias SQL de creación.
 * Centralizarlos aquí evita errores de tipeo en las consultas.
 */
public final class DbContract {

    public static final String DB_NOMBRE = "club.db";
    /** Subir este número cuando cambie el esquema. v2: Campeonato y Equipos. v3: plantilla de jugadores. */
    public static final int DB_VERSION = 3;

    private DbContract() { }

    public static final class PersonaT {
        public static final String TABLA = "persona";
        public static final String ID = "id";
        public static final String DNI = "dni";
        public static final String NOMBRE = "nombre";
        public static final String APELLIDOS = "apellidos";
        public static final String FECHA_NACIMIENTO = "fecha_nacimiento";
        public static final String ACTIVO = "activo";
        public static final String ES_JUGADOR = "es_jugador";
        public static final String ES_DELEGADO = "es_delegado";
        public static final String POSICION = "posicion";
        public static final String FOTO = "foto";
        public static final String TELEFONO = "telefono";
        public static final String CORREO = "correo";
        public static final String CONSENTIMIENTO = "consentimiento_adulto";
        public static final String FECHA_REGISTRO = "fecha_registro";

        private PersonaT() { }
    }

    public static final class UsuarioT {
        public static final String TABLA = "usuario";
        public static final String ID = "id";
        public static final String EMAIL = "email";
        public static final String PASSWORD_HASH = "password_hash";
        public static final String PASSWORD_SALT = "password_salt";
        public static final String ROL = "rol";
        public static final String ACTIVO = "activo";
        public static final String DEBE_CAMBIAR_CLAVE = "debe_cambiar_clave";
        public static final String PERSONA_ID = "persona_id";
        public static final String FECHA_REGISTRO = "fecha_registro";

        private UsuarioT() { }
    }

    // Sentencia CREATE TABLE de la tabla persona.
    static final String SQL_CREAR_PERSONA =
            "CREATE TABLE " + PersonaT.TABLA + " (" +
            PersonaT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            PersonaT.DNI + " TEXT NOT NULL UNIQUE CHECK (length(" + PersonaT.DNI + ") = 8), " +
            PersonaT.NOMBRE + " TEXT NOT NULL, " +
            PersonaT.APELLIDOS + " TEXT NOT NULL, " +
            PersonaT.FECHA_NACIMIENTO + " TEXT NOT NULL, " +
            PersonaT.ACTIVO + " INTEGER NOT NULL DEFAULT 1 CHECK (" + PersonaT.ACTIVO + " IN (0,1)), " +
            PersonaT.ES_JUGADOR + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.ES_JUGADOR + " IN (0,1)), " +
            PersonaT.ES_DELEGADO + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.ES_DELEGADO + " IN (0,1)), " +
            PersonaT.POSICION + " TEXT CHECK (" + PersonaT.POSICION + " IS NULL OR " + PersonaT.POSICION + " IN ('PORTERO','DEFENSA','MEDIOCAMPISTA','DELANTERO')), " +
            PersonaT.FOTO + " TEXT, " +
            PersonaT.TELEFONO + " TEXT, " +
            PersonaT.CORREO + " TEXT, " +
            PersonaT.CONSENTIMIENTO + " INTEGER NOT NULL DEFAULT 0 CHECK (" + PersonaT.CONSENTIMIENTO + " IN (0,1)), " +
            PersonaT.FECHA_REGISTRO + " TEXT NOT NULL DEFAULT (datetime('now','localtime')), " +
            "CHECK (" + PersonaT.ES_JUGADOR + " = 1 OR " + PersonaT.ES_DELEGADO + " = 1)" +
            ");";

    // Sentencia CREATE TABLE de la tabla usuario.
    static final String SQL_CREAR_USUARIO =
            "CREATE TABLE " + UsuarioT.TABLA + " (" +
            UsuarioT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            UsuarioT.EMAIL + " TEXT NOT NULL UNIQUE COLLATE NOCASE, " +
            UsuarioT.PASSWORD_HASH + " TEXT NOT NULL, " +
            UsuarioT.PASSWORD_SALT + " TEXT NOT NULL, " +
            UsuarioT.ROL + " TEXT NOT NULL CHECK (" + UsuarioT.ROL + " IN ('ADMIN','DELEGADO','JUGADOR')), " +
            UsuarioT.ACTIVO + " INTEGER NOT NULL DEFAULT 1 CHECK (" + UsuarioT.ACTIVO + " IN (0,1)), " +
            UsuarioT.DEBE_CAMBIAR_CLAVE + " INTEGER NOT NULL DEFAULT 1 CHECK (" + UsuarioT.DEBE_CAMBIAR_CLAVE + " IN (0,1)), " +
            UsuarioT.PERSONA_ID + " INTEGER UNIQUE REFERENCES " + PersonaT.TABLA + "(" + PersonaT.ID + ") ON DELETE SET NULL, " +
            UsuarioT.FECHA_REGISTRO + " TEXT NOT NULL DEFAULT (datetime('now','localtime'))" +
            ");";

    static final String SQL_INDICE_PERSONA_NOMBRE =
            "CREATE INDEX idx_persona_apellidos ON persona (apellidos, nombre)";

    public static final class CampeonatoT {
        public static final String TABLA = "campeonato";
        public static final String ID = "id_campeonato";
        public static final String DENOMINACION = "denominacion";
        public static final String TEMPORADA = "temporada";
        public static final String ANIO = "anio";
        public static final String FECHA_INICIO = "fecha_inicio";
        public static final String FECHA_FIN = "fecha_fin";
        public static final String PUNTOS_VICTORIA = "puntos_victoria";
        public static final String PUNTOS_EMPATE = "puntos_empate";
        public static final String ESTADO = "estado";

        private CampeonatoT() { }
    }

    public static final class EquipoT {
        public static final String TABLA = "equipo";
        public static final String ID = "id_equipo";
        public static final String DNI_DELEGADO = "dni_delegado";
        public static final String NOMBRE = "nombre";
        public static final String LOGOTIPO_URL = "logotipo_url";
        public static final String ESTADO = "estado";

        private EquipoT() { }
    }

    public static final class InscripcionT {
        public static final String TABLA = "inscripcion_equipo";
        public static final String ID_CAMPEONATO = "id_campeonato";
        public static final String ID_EQUIPO = "id_equipo";
        public static final String FECHA = "fecha_inscripcion";
        public static final String REGISTRADO_POR = "registrado_por";

        private InscripcionT() { }
    }

    // Módulo Campeonato y Equipos (diagrama "CAMPEONATO Y EQUIPOS").
    static final String SQL_CREAR_CAMPEONATO =
            "CREATE TABLE " + CampeonatoT.TABLA + " (" +
            CampeonatoT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            CampeonatoT.DENOMINACION + " TEXT NOT NULL, " +
            CampeonatoT.TEMPORADA + " TEXT NOT NULL, " +
            CampeonatoT.ANIO + " INTEGER NOT NULL CHECK (" + CampeonatoT.ANIO + " BETWEEN 2000 AND 2100), " +
            CampeonatoT.FECHA_INICIO + " TEXT NOT NULL, " +
            CampeonatoT.FECHA_FIN + " TEXT NOT NULL, " +
            CampeonatoT.PUNTOS_VICTORIA + " INTEGER NOT NULL DEFAULT 3 CHECK (" + CampeonatoT.PUNTOS_VICTORIA + " >= 0), " +
            CampeonatoT.PUNTOS_EMPATE + " INTEGER NOT NULL DEFAULT 1 CHECK (" + CampeonatoT.PUNTOS_EMPATE + " >= 0 AND " +
            CampeonatoT.PUNTOS_EMPATE + " <= " + CampeonatoT.PUNTOS_VICTORIA + "), " +
            CampeonatoT.ESTADO + " TEXT NOT NULL DEFAULT 'PLANIFICADO' CHECK (" + CampeonatoT.ESTADO +
            " IN ('PLANIFICADO','EN_CURSO','FINALIZADO')), " +
            "CHECK (" + CampeonatoT.FECHA_FIN + " >= " + CampeonatoT.FECHA_INICIO + ")" +
            ");";

    // dni_delegado: FK a persona.dni, único (un delegado representa como máximo un equipo).
    static final String SQL_CREAR_EQUIPO =
            "CREATE TABLE " + EquipoT.TABLA + " (" +
            EquipoT.ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
            EquipoT.DNI_DELEGADO + " TEXT NOT NULL UNIQUE REFERENCES " + PersonaT.TABLA + "(" + PersonaT.DNI + ") " +
            "ON UPDATE CASCADE ON DELETE RESTRICT, " +
            EquipoT.NOMBRE + " TEXT NOT NULL UNIQUE COLLATE NOCASE CHECK (length(trim(" + EquipoT.NOMBRE + ")) >= 3), " +
            EquipoT.LOGOTIPO_URL + " TEXT, " +
            EquipoT.ESTADO + " TEXT NOT NULL DEFAULT 'ACTIVO' CHECK (" + EquipoT.ESTADO + " IN ('ACTIVO','INACTIVO'))" +
            ");";

    // Clave primaria compuesta (idCampeonato, idEquipo); registrado_por es FK a usuario.
    static final String SQL_CREAR_INSCRIPCION =
            "CREATE TABLE " + InscripcionT.TABLA + " (" +
            InscripcionT.ID_CAMPEONATO + " INTEGER NOT NULL REFERENCES " + CampeonatoT.TABLA + "(" + CampeonatoT.ID + ") ON DELETE CASCADE, " +
            InscripcionT.ID_EQUIPO + " INTEGER NOT NULL REFERENCES " + EquipoT.TABLA + "(" + EquipoT.ID + ") ON DELETE CASCADE, " +
            InscripcionT.FECHA + " TEXT NOT NULL DEFAULT (date('now','localtime')), " +
            InscripcionT.REGISTRADO_POR + " INTEGER NOT NULL REFERENCES " + UsuarioT.TABLA + "(" + UsuarioT.ID + ") ON DELETE RESTRICT, " +
            "PRIMARY KEY (" + InscripcionT.ID_CAMPEONATO + ", " + InscripcionT.ID_EQUIPO + ")" +
            ");";

    static final String SQL_INDICE_INSCRIPCION_EQUIPO =
            "CREATE INDEX idx_inscripcion_equipo ON " + InscripcionT.TABLA + " (" + InscripcionT.ID_EQUIPO + ")";

    public static final class PlantillaT {
        public static final String TABLA = "plantilla";
        public static final String ID_CAMPEONATO = "id_campeonato";
        public static final String ID_EQUIPO = "id_equipo";
        public static final String ID_PERSONA = "id_persona";
        public static final String DORSAL = "dorsal";
        public static final String FECHA_ALTA = "fecha_alta";

        private PlantillaT() { }
    }

    /**
     * Jugadores de cada equipo en cada campeonato.
     * - PK (campeonato, persona): un jugador solo puede estar en un equipo por campeonato.
     * - FK compuesta a inscripcion_equipo: solo se arma plantilla de equipos inscritos.
     * - UNIQUE (campeonato, equipo, dorsal): dorsal no repetido dentro del equipo (NULL = sin dorsal).
     */
    static final String SQL_CREAR_PLANTILLA =
            "CREATE TABLE " + PlantillaT.TABLA + " (" +
            PlantillaT.ID_CAMPEONATO + " INTEGER NOT NULL, " +
            PlantillaT.ID_EQUIPO + " INTEGER NOT NULL, " +
            PlantillaT.ID_PERSONA + " INTEGER NOT NULL REFERENCES " + PersonaT.TABLA + "(" + PersonaT.ID + ") ON DELETE RESTRICT, " +
            PlantillaT.DORSAL + " INTEGER CHECK (" + PlantillaT.DORSAL + " IS NULL OR " + PlantillaT.DORSAL + " BETWEEN 1 AND 99), " +
            PlantillaT.FECHA_ALTA + " TEXT NOT NULL DEFAULT (date('now','localtime')), " +
            "PRIMARY KEY (" + PlantillaT.ID_CAMPEONATO + ", " + PlantillaT.ID_PERSONA + "), " +
            "UNIQUE (" + PlantillaT.ID_CAMPEONATO + ", " + PlantillaT.ID_EQUIPO + ", " + PlantillaT.DORSAL + "), " +
            "FOREIGN KEY (" + PlantillaT.ID_CAMPEONATO + ", " + PlantillaT.ID_EQUIPO + ") " +
            "REFERENCES " + InscripcionT.TABLA + "(" + InscripcionT.ID_CAMPEONATO + ", " + InscripcionT.ID_EQUIPO + ") ON DELETE CASCADE" +
            ");";

    static final String SQL_INDICE_PLANTILLA_PERSONA =
            "CREATE INDEX idx_plantilla_persona ON " + PlantillaT.TABLA + " (" + PlantillaT.ID_PERSONA + ")";
}
