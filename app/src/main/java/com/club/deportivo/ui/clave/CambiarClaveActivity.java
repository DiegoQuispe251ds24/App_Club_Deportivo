package com.club.deportivo.ui.clave;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.ActivityCambiarClaveBinding;
import com.club.deportivo.ui.login.LoginActivity;
import com.club.deportivo.ui.main.MainActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.InsetsUtil;
import com.club.deportivo.util.PasswordUtils;
import com.club.deportivo.util.SessionManager;
import com.club.deportivo.util.Validaciones;

/**
 * Cambio de contraseña. Se abre de dos formas:
 *  - Obligatorio (EXTRA_OBLIGATORIO = true): justo después del login cuando el usuario tiene
 *    una clave inicial. No se puede omitir; volver atrás cierra la sesión.
 *  - Voluntario: desde el menú de Perfil.
 */
public class CambiarClaveActivity extends AppCompatActivity {

    public static final String EXTRA_OBLIGATORIO = "obligatorio";

    private ActivityCambiarClaveBinding b;
    private boolean obligatorio;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        b = ActivityCambiarClaveBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        InsetsUtil.aplicar(b.getRoot());

        sesion = new SessionManager(this);
        obligatorio = getIntent().getBooleanExtra(EXTRA_OBLIGATORIO, false);

        if (obligatorio) {
            b.toolbar.setNavigationIcon(null);
            b.tvAvisoObligatorio.setVisibility(View.VISIBLE);
        } else {
            b.toolbar.setNavigationOnClickListener(v -> finish());
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (obligatorio) {
                    // No puede usar la app sin cambiar la clave: se cierra la sesión
                    sesion.cerrar();
                    startActivity(new Intent(CambiarClaveActivity.this, LoginActivity.class));
                }
                finish();
            }
        });

        b.etNueva.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                b.pbFuerza.setProgressCompat(PasswordUtils.fuerza(s.toString()), true);
            }
        });

        b.btnGuardar.setOnClickListener(v -> guardar());
    }

    private void guardar() {
        String actual = texto(b.etActual.getText());
        String nueva = texto(b.etNueva.getText());
        String confirmar = texto(b.etConfirmar.getText());

        b.tilActual.setError(null);
        b.tilNueva.setError(null);
        b.tilConfirmar.setError(null);

        boolean ok = true;
        if (actual.isEmpty()) {
            b.tilActual.setError(getString(R.string.error_requerido));
            ok = false;
        }
        if (!Validaciones.claveValida(nueva)) {
            b.tilNueva.setError(getString(R.string.error_clave_debil));
            ok = false;
        } else if (nueva.equals(actual)) {
            b.tilNueva.setError(getString(R.string.error_clave_igual));
            ok = false;
        }
        if (!nueva.equals(confirmar)) {
            b.tilConfirmar.setError(getString(R.string.error_clave_no_coincide));
            ok = false;
        }
        if (!ok) return;

        b.btnGuardar.setEnabled(false);
        long id = sesion.getUsuarioId();
        UsuarioDao dao = new UsuarioDao(this);
        AppExecutors.ejecutar(this,
                () -> dao.cambiarClave(id, actual, nueva),
                cambiada -> {
                    b.btnGuardar.setEnabled(true);
                    if (!cambiada) {
                        b.tilActual.setError(getString(R.string.error_clave_actual));
                        return;
                    }
                    Toast.makeText(this, R.string.clave_actualizada, Toast.LENGTH_SHORT).show();
                    if (obligatorio) {
                        startActivity(new Intent(this, MainActivity.class));
                    }
                    finish();
                },
                e -> {
                    b.btnGuardar.setEnabled(true);
                    Toast.makeText(this, R.string.error_generico, Toast.LENGTH_SHORT).show();
                });
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
