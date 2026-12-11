package com.club.deportivo.util;

import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.club.deportivo.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

/**
 * Muestra el diálogo "Cámara / Galería", obtiene la imagen y la guarda en el
 * almacenamiento interno. Devuelve la ruta del archivo final al callback.
 *
 * Debe crearse como campo del Fragment (antes de onCreate), porque
 * registerForActivityResult solo se puede llamar en ese momento.
 */
public class SelectorFoto {

    public interface Listener { void alSeleccionar(String rutaFoto); }

    private final Fragment fragment;
    private final Listener listener;
    private final ActivityResultLauncher<Uri> camara;
    private final ActivityResultLauncher<PickVisualMediaRequest> galeria;

    public SelectorFoto(Fragment fragment, Listener listener) {
        this.fragment = fragment;
        this.listener = listener;

        camara = fragment.registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            Context ctx = fragment.getContext();
            if (Boolean.TRUE.equals(ok) && ctx != null) procesar(uriCaptura(ctx));
        });
        // Selector de fotos del sistema: no requiere permisos de almacenamiento
        galeria = fragment.registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) procesar(uri);
        });
    }

    public void mostrar() {
        Context ctx = fragment.requireContext();
        String[] opciones = {ctx.getString(R.string.foto_camara), ctx.getString(R.string.foto_galeria)};
        new MaterialAlertDialogBuilder(ctx)
                .setTitle(R.string.btn_foto)
                .setItems(opciones, (d, which) -> {
                    if (which == 0) abrirCamara(); else abrirGaleria();
                })
                .show();
    }

    private void abrirCamara() {
        Context ctx = fragment.requireContext();
        if (!ctx.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
            Toast.makeText(ctx, R.string.error_sin_camara, Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            camara.launch(uriCaptura(ctx));
        } catch (android.content.ActivityNotFoundException e) {
            Toast.makeText(ctx, R.string.error_sin_camara, Toast.LENGTH_SHORT).show();
        }
    }

    private void abrirGaleria() {
        galeria.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    /** Archivo temporal fijo en cache/camara/, compartido con la app de cámara vía FileProvider. */
    private static Uri uriCaptura(Context ctx) {
        File carpeta = new File(ctx.getCacheDir(), "camara");
        //noinspection ResultOfMethodCallIgnored
        carpeta.mkdirs();
        File archivo = new File(carpeta, "captura.jpg");
        return FileProvider.getUriForFile(ctx, ctx.getPackageName() + ".fileprovider", archivo);
    }

    private void procesar(Uri uri) {
        Context ctx = fragment.getContext();
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        AppExecutors.fondo(() -> {
            try {
                String ruta = FotoUtils.guardarDesdeUri(app, uri);
                AppExecutors.main(() -> {
                    if (fragment.isAdded()) listener.alSeleccionar(ruta);
                });
            } catch (Exception e) {
                AppExecutors.main(() ->
                        Toast.makeText(app, R.string.error_foto, Toast.LENGTH_SHORT).show());
            }
        });
    }
}
