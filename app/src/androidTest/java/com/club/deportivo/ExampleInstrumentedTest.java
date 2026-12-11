package com.club.deportivo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.club.deportivo.data.DbHelper;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Pruebas de instrumentación: se ejecutan en un emulador o dispositivo con
 * "Run tests" o ./gradlew connectedDebugAndroidTest.
 */
@RunWith(AndroidJUnit4.class)
public class ExampleInstrumentedTest {

    @Test
    public void laBaseDeDatosCreaElModuloCampeonatoYEquipos() {
        Context ctx = ApplicationProvider.getApplicationContext();
        SQLiteDatabase db = DbHelper.get(ctx).getReadableDatabase();

        assertTrue(existeTabla(db, "campeonato"));
        assertTrue(existeTabla(db, "equipo"));
        assertTrue(existeTabla(db, "inscripcion_equipo"));
    }

    @Test
    public void lasInscripcionesDePruebaRespetanLasClavesForaneas() {
        Context ctx = ApplicationProvider.getApplicationContext();
        SQLiteDatabase db = DbHelper.get(ctx).getReadableDatabase();
        try (Cursor c = db.rawQuery("PRAGMA foreign_key_check", null)) {
            assertEquals("No debe haber filas que violen claves foráneas", 0, c.getCount());
        }
    }

    private static boolean existeTabla(SQLiteDatabase db, String nombre) {
        try (Cursor c = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", new String[]{nombre})) {
            return c.moveToFirst();
        }
    }
}
