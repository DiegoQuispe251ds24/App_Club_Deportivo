package com.club.deportivo.util;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.fragment.app.Fragment;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Ejecuta las operaciones de base de datos en un hilo de fondo y entrega el resultado
 * en el hilo principal. Android no permite (o desaconseja) hacer E/S en el hilo de la UI.
 *
 * Uso:
 *   AppExecutors.ejecutar(this, () -> dao.listar(f), lista -> adapter.submit(lista), error -> mostrarError());
 */
public final class AppExecutors {

    private static final String TAG = "AppExecutors";

    /** Un solo hilo: las escrituras en SQLite quedan en orden y sin bloqueos. */
    private static final ExecutorService BD = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    public interface Exito<T> { void alTerminar(T resultado); }
    public interface Fallo { void alFallar(Throwable error); }

    private AppExecutors() { }

    /** Versión para Fragments: ignora el resultado si la vista ya fue destruida. */
    public static <T> void ejecutar(Fragment fragment, Callable<T> tarea, Exito<T> exito, Fallo fallo) {
        ejecutarInterno(tarea, exito, fallo, () -> fragment.isAdded() && fragment.getView() != null);
    }

    /** Versión para Activities: ignora el resultado si la Activity se está cerrando. */
    public static <T> void ejecutar(Activity activity, Callable<T> tarea, Exito<T> exito, Fallo fallo) {
        ejecutarInterno(tarea, exito, fallo, () -> !activity.isFinishing() && !activity.isDestroyed());
    }

    private interface Vigente { boolean es(); }

    private static <T> void ejecutarInterno(Callable<T> tarea, Exito<T> exito, Fallo fallo, Vigente vigente) {
        BD.execute(() -> {
            try {
                T r = tarea.call();
                MAIN.post(() -> { if (vigente.es()) exito.alTerminar(r); });
            } catch (Exception e) {
                Log.e(TAG, "Error en operación de base de datos", e);
                MAIN.post(() -> { if (vigente.es() && fallo != null) fallo.alFallar(e); });
            }
        });
    }

    /** Para trabajo de fondo que no es de BD (por ejemplo, procesar una foto). */
    public static void fondo(Runnable r) {
        BD.execute(r);
    }

    public static void main(Runnable r) {
        MAIN.post(r);
    }
}
