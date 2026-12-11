package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.data.DbContract.InscripcionT;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.data.DbContract.PlantillaT;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.MiembroPlantilla;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorPlantilla;

import java.util.ArrayList;
import java.util.List;

/**
 * Plantillas: jugadores de cada equipo en cada campeonato (tabla plantilla).
 * Métodos bloqueantes: llamarlos desde AppExecutors.
 */
public class PlantillaDao {

    private final DbHelper helper;

    public PlantillaDao(Context context) {
        this.helper = DbHelper.get(context);
    }

    /** Jugadores de un equipo en un campeonato; primero los que tienen dorsal, ordenados por número. */
    public List<MiembroPlantilla> listarPorEquipo(long idCampeonato, long idEquipo) {
        String sql = "SELECT p." + PersonaT.ID + ", p." + PersonaT.DNI + ", p." + PersonaT.NOMBRE + ", " +
                "p." + PersonaT.APELLIDOS + ", p." + PersonaT.POSICION + ", pl." + PlantillaT.DORSAL + ", " +
                "pl." + PlantillaT.ID_CAMPEONATO + ", pl." + PlantillaT.ID_EQUIPO + " " +
                "FROM " + PlantillaT.TABLA + " pl JOIN " + PersonaT.TABLA + " p ON p." + PersonaT.ID + " = pl." + PlantillaT.ID_PERSONA + " " +
                "WHERE pl." + PlantillaT.ID_CAMPEONATO + " = ? AND pl." + PlantillaT.ID_EQUIPO + " = ? " +
                "ORDER BY pl." + PlantillaT.DORSAL + " IS NULL, pl." + PlantillaT.DORSAL + ", p." + PersonaT.APELLIDOS + " COLLATE NOCASE";
        List<MiembroPlantilla> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql,
                new String[]{String.valueOf(idCampeonato), String.valueOf(idEquipo)})) {
            while (c.moveToNext()) {
                MiembroPlantilla m = new MiembroPlantilla();
                m.idPersona = c.getLong(0);
                m.dni = c.getString(1);
                m.nombre = c.getString(2);
                m.apellidos = c.getString(3);
                m.posicion = c.getString(4);
                m.dorsal = c.isNull(5) ? null : c.getInt(5);
                m.idCampeonato = c.getLong(6);
                m.idEquipo = c.getLong(7);
                lista.add(m);
            }
        }
        return lista;
    }

    /** Historial de un jugador: en qué equipo jugó en cada campeonato. */
    public List<MiembroPlantilla> porPersona(long idPersona) {
        String sql = "SELECT pl." + PlantillaT.ID_CAMPEONATO + ", c." + CampeonatoT.DENOMINACION + ", c." + CampeonatoT.ANIO + ", " +
                "pl." + PlantillaT.ID_EQUIPO + ", e." + EquipoT.NOMBRE + ", pl." + PlantillaT.DORSAL + " " +
                "FROM " + PlantillaT.TABLA + " pl " +
                "JOIN " + CampeonatoT.TABLA + " c ON c." + CampeonatoT.ID + " = pl." + PlantillaT.ID_CAMPEONATO + " " +
                "JOIN " + EquipoT.TABLA + " e ON e." + EquipoT.ID + " = pl." + PlantillaT.ID_EQUIPO + " " +
                "WHERE pl." + PlantillaT.ID_PERSONA + " = ? " +
                "ORDER BY c." + CampeonatoT.ANIO + " DESC, c." + CampeonatoT.FECHA_INICIO + " DESC";
        List<MiembroPlantilla> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(idPersona)})) {
            while (c.moveToNext()) {
                MiembroPlantilla m = new MiembroPlantilla();
                m.idPersona = idPersona;
                m.idCampeonato = c.getLong(0);
                m.campeonatoNombre = c.getString(1);
                m.campeonatoAnio = c.getInt(2);
                m.idEquipo = c.getLong(3);
                m.equipoNombre = c.getString(4);
                m.dorsal = c.isNull(5) ? null : c.getInt(5);
                lista.add(m);
            }
        }
        return lista;
    }

    /** Jugadores activos que todavía no tienen equipo en ese campeonato. */
    public List<Persona> jugadoresDisponibles(long idCampeonato) {
        String sql = "SELECT " + PersonaT.ID + ", " + PersonaT.DNI + ", " + PersonaT.NOMBRE + ", " +
                PersonaT.APELLIDOS + ", " + PersonaT.POSICION + " FROM " + PersonaT.TABLA +
                " WHERE " + PersonaT.ES_JUGADOR + " = 1 AND " + PersonaT.ACTIVO + " = 1 AND " + PersonaT.ID +
                " NOT IN (SELECT " + PlantillaT.ID_PERSONA + " FROM " + PlantillaT.TABLA +
                " WHERE " + PlantillaT.ID_CAMPEONATO + " = ?) " +
                "ORDER BY " + PersonaT.APELLIDOS + " COLLATE NOCASE";
        List<Persona> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(idCampeonato)})) {
            while (c.moveToNext()) {
                Persona p = new Persona();
                p.id = c.getLong(0);
                p.dni = c.getString(1);
                p.nombre = c.getString(2);
                p.apellidos = c.getString(3);
                p.posicion = Posicion.desdeBd(c.getString(4));
                lista.add(p);
            }
        }
        return lista;
    }

    /** Agrega un jugador a la plantilla de un equipo, dentro de una transacción. */
    public ErrorPlantilla agregar(long idCampeonato, long idEquipo, long idPersona, Integer dorsal) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            EstadoCampeonato estadoCampeonato = null;
            try (Cursor c = db.rawQuery("SELECT " + CampeonatoT.ESTADO + " FROM " + CampeonatoT.TABLA +
                    " WHERE " + CampeonatoT.ID + " = ?", new String[]{String.valueOf(idCampeonato)})) {
                if (c.moveToFirst()) estadoCampeonato = EstadoCampeonato.desdeBd(c.getString(0));
            }
            EstadoEquipo estadoEquipo = null;
            try (Cursor c = db.rawQuery("SELECT " + EquipoT.ESTADO + " FROM " + EquipoT.TABLA +
                    " WHERE " + EquipoT.ID + " = ?", new String[]{String.valueOf(idEquipo)})) {
                if (c.moveToFirst()) estadoEquipo = EstadoEquipo.desdeBd(c.getString(0));
            }
            boolean equipoInscrito = existe(db,
                    "SELECT 1 FROM " + InscripcionT.TABLA + " WHERE " + InscripcionT.ID_CAMPEONATO + " = ? AND " +
                    InscripcionT.ID_EQUIPO + " = ? LIMIT 1",
                    String.valueOf(idCampeonato), String.valueOf(idEquipo));
            boolean jugadorValido = existe(db,
                    "SELECT 1 FROM " + PersonaT.TABLA + " WHERE " + PersonaT.ID + " = ? AND " +
                    PersonaT.ES_JUGADOR + " = 1 AND " + PersonaT.ACTIVO + " = 1 LIMIT 1",
                    String.valueOf(idPersona));
            boolean yaEnCampeonato = existe(db,
                    "SELECT 1 FROM " + PlantillaT.TABLA + " WHERE " + PlantillaT.ID_CAMPEONATO + " = ? AND " +
                    PlantillaT.ID_PERSONA + " = ? LIMIT 1",
                    String.valueOf(idCampeonato), String.valueOf(idPersona));
            boolean dorsalOcupado = dorsal != null && existe(db,
                    "SELECT 1 FROM " + PlantillaT.TABLA + " WHERE " + PlantillaT.ID_CAMPEONATO + " = ? AND " +
                    PlantillaT.ID_EQUIPO + " = ? AND " + PlantillaT.DORSAL + " = ? LIMIT 1",
                    String.valueOf(idCampeonato), String.valueOf(idEquipo), String.valueOf(dorsal));

            ErrorPlantilla error = ReglasCampeonatoEquipos.validarPlantilla(estadoCampeonato, estadoEquipo,
                    equipoInscrito, jugadorValido, yaEnCampeonato, dorsal, dorsalOcupado);
            if (error == ErrorPlantilla.NINGUNO) {
                ContentValues v = new ContentValues();
                v.put(PlantillaT.ID_CAMPEONATO, idCampeonato);
                v.put(PlantillaT.ID_EQUIPO, idEquipo);
                v.put(PlantillaT.ID_PERSONA, idPersona);
                if (dorsal == null) v.putNull(PlantillaT.DORSAL); else v.put(PlantillaT.DORSAL, dorsal);
                db.insertOrThrow(PlantillaT.TABLA, null, v);
            }
            db.setTransactionSuccessful();
            return error;
        } finally {
            db.endTransaction();
        }
    }

    /** Quita un jugador de la plantilla. No se permite si el campeonato ya finalizó. */
    public boolean quitar(long idCampeonato, long idPersona) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            EstadoCampeonato estado = null;
            try (Cursor c = db.rawQuery("SELECT " + CampeonatoT.ESTADO + " FROM " + CampeonatoT.TABLA +
                    " WHERE " + CampeonatoT.ID + " = ?", new String[]{String.valueOf(idCampeonato)})) {
                if (c.moveToFirst()) estado = EstadoCampeonato.desdeBd(c.getString(0));
            }
            if (!ReglasCampeonatoEquipos.permiteCambiarInscripciones(estado)) return false;
            db.delete(PlantillaT.TABLA, PlantillaT.ID_CAMPEONATO + " = ? AND " + PlantillaT.ID_PERSONA + " = ?",
                    new String[]{String.valueOf(idCampeonato), String.valueOf(idPersona)});
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    private static boolean existe(SQLiteDatabase db, String sql, String... args) {
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst();
        }
    }
}
