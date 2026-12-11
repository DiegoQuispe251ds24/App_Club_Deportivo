package com.club.deportivo.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.club.deportivo.R;
import com.club.deportivo.data.DbHelper;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.ActivityLoginBinding;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.clave.CambiarClaveActivity;
import com.club.deportivo.ui.main.MainActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.InsetsUtil;
import com.club.deportivo.util.SessionManager;
import com.club.deportivo.util.Validaciones;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Pantalla de ingreso. Es la Activity de inicio (LAUNCHER).
 * Si ya hay una sesión guardada, pasa directo a MainActivity.
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding b;
    private UsuarioDao usuarioDao;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new SessionManager(this);
        if (sesion.haySesion()) {
            irA(MainActivity.class);
            return;
        }

        EdgeToEdge.enable(this);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        InsetsUtil.aplicar(b.getRoot());

        usuarioDao = new UsuarioDao(this);

        // Abre la base de datos al iniciar: si no existe, DbHelper.onCreate() la crea.
        // Si algo falla (por ejemplo, un error en un CREATE TABLE), se muestra el motivo.
        AppExecutors.ejecutar(this,
                () -> DbHelper.get(this).getReadableDatabase() != null,
                ok -> { },
                e -> new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.error_bd_titulo)
                        .setMessage(String.valueOf(e.getMessage()))
                        .setPositiveButton(android.R.string.ok, null)
                        .show());

        b.btnIngresar.setOnClickListener(v -> ingresar());
        b.etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                ingresar();
                return true;
            }
            return false;
        });
        b.btnOlvide.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.link_olvide)
                .setMessage(R.string.olvide_mensaje)
                .setPositiveButton(android.R.string.ok, null)
                .show());
    }

    private void ingresar() {
        String email = texto(b.etEmail.getText());
        String clave = texto(b.etPassword.getText());

        b.tilEmail.setError(null);
        b.tilPassword.setError(null);
        b.cardError.setVisibility(View.GONE);

        boolean ok = true;
        if (!Validaciones.emailValido(email)) {
            b.tilEmail.setError(getString(R.string.error_email));
            ok = false;
        }
        if (clave.isEmpty()) {
            b.tilPassword.setError(getString(R.string.error_requerido));
            ok = false;
        }
        if (!ok) return;

        ocultarTeclado();
        cargando(true);
        AppExecutors.ejecutar(this,
                () -> usuarioDao.autenticar(email, clave),
                r -> {
                    cargando(false);
                    switch (r.resultado) {
                        case OK:
                            alIngresar(r.usuario);
                            break;
                        case CUENTA_INACTIVA:
                            mostrarError(getString(R.string.error_cuenta_inactiva));
                            break;
                        default:
                            mostrarError(getString(R.string.error_credenciales));
                            break;
                    }
                },
                e -> {
                    cargando(false);
                    mostrarError(getString(R.string.error_generico));
                });
    }

    private void alIngresar(Usuario u) {
        sesion.iniciar(u);
        if (u.debeCambiarClave) {
            Intent i = new Intent(this, CambiarClaveActivity.class);
            i.putExtra(CambiarClaveActivity.EXTRA_OBLIGATORIO, true);
            startActivity(i);
            finish();
        } else {
            irA(MainActivity.class);
        }
    }

    private void cargando(boolean si) {
        b.btnIngresar.setEnabled(!si);
        b.btnIngresar.setText(si ? "" : getString(R.string.btn_ingresar));
        b.progress.setVisibility(si ? View.VISIBLE : View.GONE);
        b.etEmail.setEnabled(!si);
        b.etPassword.setEnabled(!si);
    }

    private void mostrarError(String mensaje) {
        b.tvError.setText(mensaje);
        b.cardError.setVisibility(View.VISIBLE);
    }

    private void ocultarTeclado() {
        InputMethodManager imm = getSystemService(InputMethodManager.class);
        View foco = getCurrentFocus();
        if (imm != null && foco != null) imm.hideSoftInputFromWindow(foco.getWindowToken(), 0);
    }

    private void irA(Class<?> destino) {
        startActivity(new Intent(this, destino));
        finish();
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }
}
