package com.club.deportivo.ui.main;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.navigation.NavController;
import androidx.navigation.NavGraph;
import androidx.navigation.fragment.NavHostFragment;
import androidx.navigation.ui.NavigationUI;

import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.ActivityMainBinding;
import com.club.deportivo.ui.clave.CambiarClaveActivity;
import com.club.deportivo.ui.login.LoginActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.InsetsUtil;
import com.club.deportivo.util.SessionManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Contenedor principal. Configura la navegación según el rol:
 *  - ADMIN:    Inicio, Personas, Usuarios, Perfil
 *  - DELEGADO: Inicio, Personas, Perfil
 *  - JUGADOR:  solo su Perfil, sin barra inferior
 */
public class MainActivity extends AppCompatActivity {

    /** Destinos de primer nivel: en ellos se muestra la barra inferior. */
    private static final Set<Integer> DESTINOS_RAIZ = new HashSet<>(Arrays.asList(
            R.id.nav_inicio, R.id.nav_personas, R.id.nav_campeonatos, R.id.nav_usuarios, R.id.nav_perfil));

    private ActivityMainBinding b;
    private SessionManager sesion;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sesion = new SessionManager(this);
        if (!sesion.haySesion()) {
            irALogin();
            return;
        }

        EdgeToEdge.enable(this);
        b = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        InsetsUtil.aplicar(b.getRoot());

        configurarNavegacion();
        verificarCuenta();
    }

    private void configurarNavegacion() {
        NavHostFragment host = (NavHostFragment) getSupportFragmentManager().findFragmentById(R.id.navHost);
        if (host == null) return;
        NavController nav = host.getNavController();

        NavGraph grafo = nav.getNavInflater().inflate(R.navigation.nav_graph);
        boolean jugador = sesion.esJugador();
        grafo.setStartDestination(jugador ? R.id.nav_perfil : R.id.nav_inicio);
        nav.setGraph(grafo);

        if (jugador) {
            b.bottomNav.setVisibility(View.GONE);
            return;
        }

        b.bottomNav.getMenu().clear();
        b.bottomNav.inflateMenu(sesion.esAdmin() ? R.menu.menu_bottom_admin : R.menu.menu_bottom_delegado);
        NavigationUI.setupWithNavController(b.bottomNav, nav);

        // Ocultar la barra inferior en el detalle y en los formularios
        nav.addOnDestinationChangedListener((controller, destino, args) ->
                b.bottomNav.setVisibility(
                        DESTINOS_RAIZ.contains(destino.getId()) ? View.VISIBLE : View.GONE));
    }

    /**
     * La sesión se guarda en SharedPreferences; aquí se comprueba contra la BD que la cuenta
     * siga activa, que el rol no haya cambiado y que no tenga un cambio de clave pendiente.
     */
    private void verificarCuenta() {
        long id = sesion.getUsuarioId();
        String rolSesion = sesion.getRol();
        UsuarioDao dao = new UsuarioDao(this);
        AppExecutors.ejecutar(this, () -> dao.obtener(id), u -> {
            if (u == null || !u.activo || !u.personaActiva) {
                Toast.makeText(this, R.string.error_cuenta_inactiva, Toast.LENGTH_LONG).show();
                cerrarSesion();
            } else if (u.debeCambiarClave) {
                Intent i = new Intent(this, CambiarClaveActivity.class);
                i.putExtra(CambiarClaveActivity.EXTRA_OBLIGATORIO, true);
                startActivity(i);
                finish();
            } else if (!u.rol.equals(rolSesion)) {
                // El administrador cambió el rol: se actualiza la sesión y se reconstruye la navegación
                sesion.iniciar(u);
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        }, null);
    }

    public void cerrarSesion() {
        sesion.cerrar();
        irALogin();
    }

    private void irALogin() {
        Intent i = new Intent(this, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }
}
