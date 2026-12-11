package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.data.DbContract.InscripcionT;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.InscripcionEquipo;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorInscripcion;

import java.util.ArrayList;
import java.util.List;

/**
 * Inscripciones de equipos a campeonatos (tabla inscripcion_equipo).
 * Las reglas de negocio están en ReglasCampeonatoEquipos; aquí solo se leen los datos y se aplican en una transacción.
 */
public class InscripcionDao {

    private final DbHelper helper;

    public InscripcionDao(Context context) {
        this.helper = DbHelper.get(context);
    }

    public List<InscripcionEquipo> listarPorCampeonato(long idCampeonato) {
        String sql = "SELECT i." + InscripcionT.ID_CAMPEONATO + ", i." + InscripcionT.ID_EQUIPO + ", " +
                "i." + InscripcionT.FECHA + ", i." + InscripcionT.REGISTRADO_POR + ", " +
                "e." + EquipoT.NOMBRE + ", p." + PersonaT.NOMBRE + " || ' ' || p." + PersonaT.APELLIDOS + " " +
                "FROM " + InscripcionT.TABLA + " i " +
                "JOIN " + EquipoT.TABLA + " e ON e." + EquipoT.ID + " = i." + InscripcionT.ID_EQUIPO + " " +
                "LEFT JOIN " + PersonaT.TABLA + " p ON p." + PersonaT.DNI + " = e." + EquipoT.DNI_DELEGADO + " " +
                "WHERE i." + InscripcionT.ID_CAMPEONATO + " = ? " +
                "ORDER BY e." + EquipoT.NOMBRE + " COLLATE NOCASE";
        List<InscripcionEquipo> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(idCampeonato)})) {
            while (c.moveToNext()) {
                InscripcionEquipo x = new InscripcionEquipo();
                x.idCampeonato = c.getLong(0);
                x.idEquipo = c.getLong(1);
                x.fechaInscripcion = c.getString(2);
                x.registradoPor = c.getLong(3);
                x.equipoNombre = c.getString(4);
                x.delegadoNombre = c.getString(5);
                lista.add(x);
            }
        }
        return lista;
    }

    /** Equipos activos que todavía no están inscritos en ese campeonato. */
    public List<Equipo> equiposDisponibles(long idCampeonato) {
        String sql = "SELECT " + EquipoT.ID + ", " + EquipoT.NOMBRE + " FROM " + EquipoT.TABLA +
                " WHERE " + EquipoT.ESTADO + " = 'ACTIVO' AND " + EquipoT.ID + " NOT IN (" +
                "SELECT " + InscripcionT.ID_EQUIPO + " FROM " + InscripcionT.TABLA +
                " WHERE " + InscripcionT.ID_CAMPEONATO + " = ?) " +
                "ORDER BY " + EquipoT.NOMBRE + " COLLATE NOCASE";
        List<Equipo> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(idCampeonato)})) {
            while (c.moveToNext()) {
                Equipo e = new Equipo();
                e.id = c.getLong(0);
                e.nombre = c.getString(1);
                lista.add(e);
            }
        }
        return lista;
    }

    /**
     * Inscribe un equipo en un campeonato dentro de una transacción.
     * Devuelve NINGUNO si se inscribió; en otro caso, el motivo del rechazo (no se modifica nada).
     */
    public ErrorInscripcion inscribir(long idCampeonato, long idEquipo, long usuarioId) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            EstadoCampeonato estadoCampeonato = estadoCampeonato(db, idCampeonato);
            EstadoEquipo estadoEquipo = null;
            String dniDelegado = null;
            try (Cursor c = db.rawQuery("SELECT " + EquipoT.ESTADO + ", " + EquipoT.DNI_DELEGADO +
                    " FROM " + EquipoT.TABLA + " WHERE " + EquipoT.ID + " = ?",
                    new String[]{String.valueOf(idEquipo)})) {
                if (c.moveToFirst()) {
                    estadoEquipo = EstadoEquipo.desdeBd(c.getString(0));
                    dniDelegado = c.getString(1);
                }
            }

            boolean delegadoValido = false;
            if (dniDelegado != null) {
                try (Cursor c = db.rawQuery("SELECT 1 FROM " + PersonaT.TABLA + " WHERE " + PersonaT.DNI +
                        " = ? AND " + PersonaT.ES_DELEGADO + " = 1 AND " + PersonaT.ACTIVO + " = 1 LIMIT 1",
                        new String[]{dniDelegado})) {
                    delegadoValido = c.moveToFirst();
                }
            }

            boolean yaInscrito;
            try (Cursor c = db.rawQuery("SELECT 1 FROM " + InscripcionT.TABLA + " WHERE " +
                    InscripcionT.ID_CAMPEONATO + " = ? AND " + InscripcionT.ID_EQUIPO + " = ? LIMIT 1",
                    new String[]{String.valueOf(idCampeonato), String.valueOf(idEquipo)})) {
                yaInscrito = c.moveToFirst();
            }

            ErrorInscripcion error = ReglasCampeonatoEquipos.validarInscripcion(
                    estadoCampeonato, estadoEquipo, delegadoValido, yaInscrito);
            if (error == ErrorInscripcion.NINGUNO) {
                ContentValues v = new ContentValues();
                v.put(InscripcionT.ID_CAMPEONATO, idCampeonato);
                v.put(InscripcionT.ID_EQUIPO, idEquipo);
                v.put(InscripcionT.REGISTRADO_POR, usuarioId);
                db.insertOrThrow(InscripcionT.TABLA, null, v);
            }
            db.setTransactionSuccessful();
            return error;
        } finally {
            db.endTransaction();
        }
    }

    /** Quita una inscripción. No se permite si el campeonato ya finalizó. */
    public boolean desinscribir(long idCampeonato, long idEquipo) {
        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        try {
            if (!ReglasCampeonatoEquipos.permiteCambiarInscripciones(estadoCampeonato(db, idCampeonato))) {
                return false;
            }
            db.delete(InscripcionT.TABLA, InscripcionT.ID_CAMPEONATO + " = ? AND " + InscripcionT.ID_EQUIPO + " = ?",
                    new String[]{String.valueOf(idCampeonato), String.valueOf(idEquipo)});
            db.setTransactionSuccessful();
            return true;
        } finally {
            db.endTransaction();
        }
    }

    private EstadoCampeonato estadoCampeonato(SQLiteDatabase db, long idCampeonato) {
        try (Cursor c = db.rawQuery("SELECT " + CampeonatoT.ESTADO + " FROM " + CampeonatoT.TABLA +
                " WHERE " + CampeonatoT.ID + " = ?", new String[]{String.valueOf(idCampeonato)})) {
            return c.moveToFirst() ? EstadoCampeonato.desdeBd(c.getString(0)) : null;
        }
    }
}
