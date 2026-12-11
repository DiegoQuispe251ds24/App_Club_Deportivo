package com.club.deportivo.util;

import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Desde Android 15 (targetSdk 35) las apps se dibujan de borde a borde: el contenido queda
 * debajo de la barra de estado y de navegación. Este método agrega a la vista raíz el
 * relleno necesario, incluido el teclado, para que nada quede tapado.
 */
public final class InsetsUtil {

    private InsetsUtil() { }

    public static void aplicar(View raiz) {
        ViewCompat.setOnApplyWindowInsetsListener(raiz, (v, insets) -> {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets teclado = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(barras.left, barras.top, barras.right, Math.max(barras.bottom, teclado.bottom));
            // Consumimos los insets para que las vistas hijas (p. ej. BottomNavigationView) no los sumen otra vez
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
