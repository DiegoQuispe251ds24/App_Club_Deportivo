package com.club.deportivo.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import androidx.annotation.Nullable;

import com.club.deportivo.data.DbContract.CampeonatoT;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.EstadoCampeonato;

import java.util.ArrayList;
import java.util.List;

/**
 * Acceso a la tabla campeonato. Métodos bloqueantes: llamarlos desde AppExecutors.
 */
public class CampeonatoDao {

    private static final String SELECT =
            "SELECT " + CampeonatoT.ID + ", " + CampeonatoT.DENOMINACION + ", " + CampeonatoT.TEMPORADA + ", " +
            CampeonatoT.ANIO + ", " + CampeonatoT.FECHA_INICIO + ", " + CampeonatoT.FECHA_FIN + ", " +
            CampeonatoT.PUNTOS_VICTORIA + ", " + CampeonatoT.PUNTOS_EMPATE + ", " + CampeonatoT.ESTADO +
            " FROM " + CampeonatoT.TABLA + " ";

    private final DbHelper helper;

    public CampeonatoDao(Context context) {
        this.helper = DbHelper.get(context);
    }

    public List<Campeonato> listar() {
        return leer(helper.getReadableDatabase().rawQuery(
                SELECT + "ORDER BY " + CampeonatoT.ANIO + " DESC, " + CampeonatoT.FECHA_INICIO + " DESC", null));
    }

    @Nullable
    public Campeonato obtener(long id) {
        List<Campeonato> r = leer(helper.getReadableDatabase().rawQuery(
                SELECT + "WHERE " + CampeonatoT.ID + " = ?", new String[]{String.valueOf(id)}));
        return r.isEmpty() ? null : r.get(0);
    }

    public long insertar(Campeonato c) {
        return helper.getWritableDatabase().insertOrThrow(CampeonatoT.TABLA, null, aValores(c));
    }

    public void actualizar(Campeonato c) {
        helper.getWritableDatabase().update(CampeonatoT.TABLA, aValores(c),
                CampeonatoT.ID + " = ?", new String[]{String.valueOf(c.id)});
    }

    private ContentValues aValores(Campeonato c) {
        ContentValues v = new ContentValues();
        v.put(CampeonatoT.DENOMINACION, c.denominacion);
        v.put(CampeonatoT.TEMPORADA, c.temporada);
        v.put(CampeonatoT.ANIO, c.anio);
        v.put(CampeonatoT.FECHA_INICIO, c.fechaInicio);
        v.put(CampeonatoT.FECHA_FIN, c.fechaFin);
        v.put(CampeonatoT.PUNTOS_VICTORIA, c.puntosVictoria);
        v.put(CampeonatoT.PUNTOS_EMPATE, c.puntosEmpate);
        v.put(CampeonatoT.ESTADO, c.estado.name());
        return v;
    }

    private List<Campeonato> leer(Cursor c) {
        List<Campeonato> lista = new ArrayList<>();
        try {
            while (c.moveToNext()) {
                Campeonato x = new Campeonato();
                x.id = c.getLong(0);
                x.denominacion = c.getString(1);
                x.temporada = c.getString(2);
                x.anio = c.getInt(3);
                x.fechaInicio = c.getString(4);
                x.fechaFin = c.getString(5);
                x.puntosVictoria = c.getInt(6);
                x.puntosEmpate = c.getInt(7);
                x.estado = EstadoCampeonato.desdeBd(c.getString(8));
                lista.add(x);
            }
        } finally {
            c.close();
        }
        return lista;
    }
}
