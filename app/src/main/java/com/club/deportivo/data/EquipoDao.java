package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import androidx.annotation.Nullable;

import com.club.deportivo.data.DbContract.EquipoT;
import com.club.deportivo.data.DbContract.PersonaT;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.Persona;
import com.club.deportivo.util.ReglasCampeonatoEquipos;

import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla equipo. Métodos bloqueantes: llamarlos desde AppExecutors.
 */
public class EquipoDao {

    private static final String SELECT =
            "SELECT e." + EquipoT.ID + ", e." + EquipoT.DNI_DELEGADO + ", e." + EquipoT.NOMBRE + ", " +
            "e." + EquipoT.LOGOTIPO_URL + ", e." + EquipoT.ESTADO + ", " +
            "p." + PersonaT.NOMBRE + " || ' ' || p." + PersonaT.APELLIDOS + " " +
            "FROM " + EquipoT.TABLA + " e LEFT JOIN " + PersonaT.TABLA + " p ON p." + PersonaT.DNI + " = e." + EquipoT.DNI_DELEGADO + " ";

    private final DbHelper helper;

    public EquipoDao(Context context) {
        this.helper = DbHelper.get(context);
    }

    public List<Equipo> listar(@Nullable String texto) {
        String t = texto == null ? "" : texto.trim();
        String sql = SELECT;
        String[] args = new String[0];
        if (!t.isEmpty()) {
            sql += "WHERE e." + EquipoT.NOMBRE + " LIKE ? OR e." + EquipoT.DNI_DELEGADO + " LIKE ? ";
            args = new String[]{"%" + t + "%", "%" + t + "%"};
        }
        sql += "ORDER BY e." + EquipoT.NOMBRE + " COLLATE NOCASE";
        return leer(helper.getReadableDatabase().rawQuery(sql, args));
    }

    @Nullable
    public Equipo obtener(long id) {
        List<Equipo> r = leer(helper.getReadableDatabase().rawQuery(
                SELECT + "WHERE e." + EquipoT.ID + " = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    /**
     * Delegados activos que todavía no representan a otro equipo.
     * @param equipoActual id del equipo que se edita (su propio delegado sí aparece), o 0 al crear.
     */
    public List<Persona> delegadosDisponibles(long equipoActual) {
        String sql = "SELECT " + PersonaT.DNI + ", " + PersonaT.NOMBRE + ", " + PersonaT.APELLIDOS +
                " FROM " + PersonaT.TABLA +
                " WHERE " + PersonaT.ES_DELEGADO + " = 1 AND " + PersonaT.ACTIVO + " = 1" +
                " AND " + PersonaT.DNI + " NOT IN (SELECT " + EquipoT.DNI_DELEGADO + " FROM " + EquipoT.TABLA +
                " WHERE " + EquipoT.ID + " <> ?)" +
                " ORDER BY " + PersonaT.APELLIDOS + " COLLATE NOCASE";
        List<Persona> lista = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(equipoActual)})) {
            while (c.moveToNext()) {
                Persona p = new Persona();
                p.dni = c.getString(0);
                p.nombre = c.getString(1);
                p.apellidos = c.getString(2);
                lista.add(p);
            }
        }
        return lista;
    }

    /** true si ya existe otro equipo con ese nombre (sin distinguir mayúsculas ni tildes). */
    public boolean existeNombre(String nombre, long excluirId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT " + EquipoT.NOMBRE + " FROM " + EquipoT.TABLA + " WHERE " + EquipoT.ID + " <> ?",
                new String[]{String.valueOf(excluirId)})) {
            while (c.moveToNext()) {
                if (ReglasCampeonatoEquipos.nombresIguales(c.getString(0), nombre)) return true;
            }
        }
        return false;
    }

    public long insertar(Equipo e) {
        return helper.getWritableDatabase().insertOrThrow(EquipoT.TABLA, null, aValores(e));
    }

    public void actualizar(Equipo e) {
        helper.getWritableDatabase().update(EquipoT.TABLA, aValores(e),
                EquipoT.ID + " = ?", new String[]{String.valueOf(e.id)});
    }

    private ContentValues aValores(Equipo e) {
        ContentValues v = new ContentValues();
        v.put(EquipoT.DNI_DELEGADO, e.dniDelegado);
        v.put(EquipoT.NOMBRE, e.nombre.trim());
        v.put(EquipoT.LOGOTIPO_URL, e.logotipoUrl == null || e.logotipoUrl.trim().isEmpty() ? null : e.logotipoUrl.trim());
        v.put(EquipoT.ESTADO, e.estado.name());
        return v;
    }

    private List<Equipo> leer(Cursor c) {
        List<Equipo> lista = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                Equipo e = new Equipo();
                e.id = c.getLong(0);
                e.dniDelegado = c.getString(1);
                e.nombre = c.getString(2);
                e.logotipoUrl = c.getString(3);
                e.estado = EstadoEquipo.desdeBd(c.getString(4));
                e.delegadoNombre = c.getString(5);
                lista.add(e);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
