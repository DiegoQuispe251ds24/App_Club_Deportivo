package com.club.deportivo.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import android.util.LruCache;
import android.widget.ImageView;

import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;

import com.club.deportivo.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

/**
 * Manejo de fotos: se guardan como archivos JPG en el almacenamiento interno de la app
 * (carpeta files/fotos) y en SQLite solo se guarda la ruta. Guardar imágenes como BLOB
 * hace la base de datos pesada y lenta, y los cursores tienen un límite de ~2 MB por fila.
 */
public final class FotoUtils {

    private static final int LADO_MAXIMO = 1024;   // px del lado mayor al guardar
    private static final int CALIDAD_JPG = 85;

    /** Caché en memoria de miniaturas para que la lista se desplace con fluidez. */
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override
        protected int sizeOf(String key, Bitmap value) {
            return value.getByteCount();
        }
    };

    private FotoUtils() { }

    /**
     * Lee la imagen del Uri (cámara o galería), corrige la rotación, la reduce y la guarda.
     * Debe ejecutarse en un hilo de fondo. Devuelve la ruta absoluta del archivo creado.
     */
    public static String guardarDesdeUri(Context context, Uri uri) throws IOException {
        // 1. Leer solo las dimensiones para calcular el factor de reducción
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, opts);
        }
        if (opts.outWidth <= 0 || opts.outHeight <= 0) {
            throw new IOException("El archivo seleccionado no es una imagen válida");
        }

        // 2. Decodificar reducida
        BitmapFactory.Options dec = new BitmapFactory.Options();
        dec.inSampleSize = calcularMuestreo(opts.outWidth, opts.outHeight, LADO_MAXIMO);
        Bitmap bmp;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, dec);
        }
        if (bmp == null) throw new IOException("No se pudo leer la imagen");

        // 3. Corregir orientación según EXIF (las fotos de cámara suelen venir giradas)
        int grados = 0;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in != null) {
                grados = new ExifInterface(in).getRotationDegrees();
            }
        } catch (IOException ignorado) {
            // sin EXIF: se deja como está
        }
        if (grados != 0) {
            Matrix m = new Matrix();
            m.postRotate(grados);
            Bitmap rotada = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
            if (rotada != bmp) bmp.recycle();
            bmp = rotada;
        }

        // 4. Guardar como JPG en files/fotos con nombre único
        File carpeta = new File(context.getFilesDir(), "fotos");
        if (!carpeta.exists() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta de fotos");
        }
        File destino = new File(carpeta, UUID.randomUUID() + ".jpg");
        try (OutputStream out = new FileOutputStream(destino)) {
            bmp.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPG, out);
        } finally {
            bmp.recycle();
        }
        return destino.getAbsolutePath();
    }

    /** Muestra la foto en el ImageView (carga en segundo plano con caché). Sin foto, ícono genérico. */
    public static void cargar(ImageView iv, @Nullable String ruta, int ladoPx) {
        iv.setTag(R.id.tag_foto_ruta, ruta);
        if (ruta == null || !new File(ruta).exists()) {
            iv.setImageResource(R.drawable.ic_person);
            return;
        }
        String clave = ruta + "@" + ladoPx;
        Bitmap enCache = CACHE.get(clave);
        if (enCache != null) {
            iv.setImageBitmap(enCache);
            return;
        }
        iv.setImageResource(R.drawable.ic_person);
        AppExecutors.fondo(() -> {
            Bitmap bmp = decodificar(ruta, ladoPx);
            if (bmp != null) CACHE.put(clave, bmp);
            AppExecutors.main(() -> {
                // La vista pudo reciclarse para otra persona mientras se cargaba
                if (bmp != null && ruta.equals(iv.getTag(R.id.tag_foto_ruta))) {
                    iv.setImageBitmap(bmp);
                }
            });
        });
    }

    /** Borra un archivo de foto que ya no se usa. */
    public static void eliminar(@Nullable String ruta) {
        if (ruta == null) return;
        File f = new File(ruta);
        if (f.exists() && !f.delete()) {
            f.deleteOnExit();
        }
    }

    @Nullable
    private static Bitmap decodificar(String ruta, int ladoPx) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(ruta, opts);
        BitmapFactory.Options dec = new BitmapFactory.Options();
        dec.inSampleSize = calcularMuestreo(opts.outWidth, opts.outHeight, ladoPx);
        return BitmapFactory.decodeFile(ruta, dec);
    }

    private static int calcularMuestreo(int ancho, int alto, int ladoObjetivo) {
        int muestreo = 1;
        int mayor = Math.max(ancho, alto);
        while (mayor / (muestreo * 2) >= ladoObjetivo) {
            muestreo *= 2;
        }
        return muestreo;
    }
}
