package com.club.deportivo.ui.usuarios;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentFormularioUsuarioBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Rol;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.personas.PersonaAdapter;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.PasswordUtils;
import com.club.deportivo.util.SessionManager;
import com.club.deportivo.util.Validaciones;

/**
 * Alta y edición de usuarios (solo ADMIN).
 *  - Sin argumentos: usuario nuevo.
 *  - ARG_PERSONA_ID: usuario nuevo con la persona ya vinculada (desde "Crear acceso").
 *  - ARG_USUARIO_ID: edición. La contraseña es opcional: si se escribe, se restablece.
 */
public class FormularioUsuarioFragment extends Fragment {

    public static final String ARG_USUARIO_ID = "usuarioId";
    public static final String ARG_PERSONA_ID = "personaId";

    private static final String S_PERSONA = "personaSeleccionada";

    private FragmentFormularioUsuarioBinding b;
    private UsuarioDao usuarioDao;
    private PersonaDao personaDao;
    private SessionManager sesion;
    private PersonaAdapter adapter;

    private long usuarioId;              // 0 = nuevo
    private Usuario original;
    private Persona personaSeleccionada; // null = ninguna
    private boolean esMiCuenta;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable buscar = this::buscarPersonas;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentFormularioUsuarioBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        usuarioDao = new UsuarioDao(requireContext());
        personaDao = new PersonaDao(requireContext());
        sesion = new SessionManager(requireContext());

        Bundle args = getArguments() != null ? getArguments() : new Bundle();
        usuarioId = args.getLong(ARG_USUARIO_ID, 0);
        long personaInicial = args.getLong(ARG_PERSONA_ID, 0);
        if (savedInstanceState != null) {
            personaInicial = savedInstanceState.getLong(S_PERSONA, 0);
        }
        esMiCuenta = usuarioId != 0 && usuarioId == sesion.getUsuarioId();

        b.toolbar.setTitle(usuarioId == 0 ? R.string.usuario_titulo_nuevo : R.string.usuario_titulo_editar);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        if (usuarioId != 0) {
            b.tilPassword.setHint(R.string.hint_pass_nueva_opcional);
            b.tilPassword.setHelperText(getString(R.string.helper_pass_opcional));
        }
        if (esMiCuenta) {
            // Evita que el administrador se quite el acceso a sí mismo
            for (int i = 0; i < b.chipsRol.getChildCount(); i++) b.chipsRol.getChildAt(i).setEnabled(false);
            b.swActivo.setEnabled(false);
        }

        adapter = new PersonaAdapter(this::seleccionarPersona);
        b.rvPersonasSinUsuario.setAdapter(adapter);

        b.etPassword.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                b.pbFuerza.setProgressCompat(PasswordUtils.fuerza(s.toString()), true);
            }
        });
        b.etBuscarPersona.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                handler.removeCallbacks(buscar);
                handler.postDelayed(buscar, 300);
            }
        });
        b.chipSinPersona.setOnCheckedChangeListener((c, checked) -> {
            if (checked) {
                personaSeleccionada = null;
                adapter.setSeleccionada(0);
                mostrarPersonaSeleccionada();
                if (b.chipsRol.getCheckedChipId() == View.NO_ID) b.chipsRol.check(R.id.rolAdmin);
            }
        });
        b.btnGuardar.setOnClickListener(v -> guardar());

        cargar(personaInicial, savedInstanceState == null);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(S_PERSONA, personaSeleccionada != null ? personaSeleccionada.id : 0);
    }

    // ------------------------------------------------------------------ carga

    private static class Datos {
        Usuario usuario;
        Persona persona;
    }

    private void cargar(long personaInicial, boolean llenarCampos) {
        AppExecutors.ejecutar(this, () -> {
            Datos d = new Datos();
            if (usuarioId != 0) d.usuario = usuarioDao.obtener(usuarioId);
            long pid = personaInicial;
            if (pid == 0 && d.usuario != null && d.usuario.personaId != null && llenarCampos) {
                pid = d.usuario.personaId;
            }
            if (pid != 0) d.persona = personaDao.obtener(pid);
            return d;
        }, d -> {
            original = d.usuario;
            if (usuarioId != 0 && original == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            if (llenarCampos && original != null) {
                b.etEmail.setText(original.email);
                b.chipsRol.check(chipDeRol(original.rol));
                b.swActivo.setChecked(original.activo);
                b.chipSinPersona.setChecked(original.personaId == null);
            }
            if (d.persona != null) {
                seleccionarPersona(d.persona);
            }
            buscarPersonas();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void buscarPersonas() {
        if (b == null) return;
        String texto = b.etBuscarPersona.getText() == null ? "" : b.etBuscarPersona.getText().toString();
        // En edición también debe aparecer la persona que ya está vinculada a este usuario
        long incluir = original != null && original.personaId != null ? original.personaId : 0;
        AppExecutors.ejecutar(this, () -> personaDao.listarSinUsuario(texto, incluir),
                lista -> adapter.setLista(lista), null);
    }

    // ------------------------------------------------------------------ selección

    private void seleccionarPersona(Persona p) {
        personaSeleccionada = p;
        adapter.setSeleccionada(p.id);
        b.chipSinPersona.setChecked(false);
        mostrarPersonaSeleccionada();

        // Sugerencias para ahorrar escritura
        if (b.chipsRol.getCheckedChipId() == View.NO_ID) {
            b.chipsRol.check(p.esDelegado ? R.id.rolDelegado : R.id.rolJugador);
        }
        if (texto(b.etEmail.getText()).isEmpty() && p.correo != null) {
            b.etEmail.setText(p.correo);
        }
    }

    private void mostrarPersonaSeleccionada() {
        b.tilBuscarPersona.setHelperText(personaSeleccionada == null ? null
                : getString(R.string.persona_seleccionada, personaSeleccionada.nombreCompleto()));
    }

    // ------------------------------------------------------------------ guardar

    private void guardar() {
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);

        String email = texto(b.etEmail.getText());
        String clave = b.etPassword.getText() == null ? "" : b.etPassword.getText().toString();
        String rol = rolElegido();
        boolean sinPersona = b.chipSinPersona.isChecked();

        boolean ok = true;
        if (!Validaciones.emailValido(email)) {
            b.tilEmail.setError(getString(R.string.error_email));
            ok = false;
        }
        boolean claveRequerida = usuarioId == 0;
        if ((claveRequerida || !clave.isEmpty()) && !Validaciones.claveValida(clave)) {
            b.tilPassword.setError(getString(R.string.error_clave_debil));
            ok = false;
        }
        if (rol == null) {
            aviso(R.string.error_rol);
            ok = false;
        } else if (sinPersona && !Rol.ADMIN.equals(rol)) {
            aviso(R.string.error_cuenta_tecnica);
            ok = false;
        } else if (!sinPersona && personaSeleccionada == null) {
            aviso(R.string.error_persona_requerida);
            ok = false;
        } else if (personaSeleccionada != null && Rol.JUGADOR.equals(rol) && !personaSeleccionada.esJugador) {
            aviso(R.string.error_rol_jugador);
            ok = false;
        } else if (personaSeleccionada != null && Rol.DELEGADO.equals(rol) && !personaSeleccionada.esDelegado) {
            aviso(R.string.error_rol_delegado);
            ok = false;
        }
        if (!ok) return;

        Usuario u = original != null ? original : new Usuario();
        u.email = email;
        u.rol = rol;
        u.activo = b.swActivo.isChecked();
        u.personaId = sinPersona ? null : personaSeleccionada.id;
        String claveNueva = clave.isEmpty() ? null : clave;

        b.btnGuardar.setEnabled(false);
        AppExecutors.ejecutar(this, () -> {
            if (usuarioDao.existeEmail(email, u.id)) return false;
            if (u.id == 0) {
                u.id = usuarioDao.insertar(u, claveNueva);
            } else {
                usuarioDao.actualizar(u, claveNueva);
            }
            return true;
        }, guardadoOk -> {
            b.btnGuardar.setEnabled(true);
            if (!guardadoOk) {
                b.tilEmail.setError(getString(R.string.error_email_repetido));
                return;
            }
            if (esMiCuenta) sesion.iniciar(u);   // por si cambió su propio correo
            Toast.makeText(requireContext(), R.string.guardado_ok, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigateUp();
        }, e -> {
            b.btnGuardar.setEnabled(true);
            Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show();
        });
    }

    // ------------------------------------------------------------------ utilidades

    @Nullable
    private String rolElegido() {
        int id = b.chipsRol.getCheckedChipId();
        if (id == R.id.rolAdmin) return Rol.ADMIN;
        if (id == R.id.rolDelegado) return Rol.DELEGADO;
        if (id == R.id.rolJugador) return Rol.JUGADOR;
        return null;
    }

    private static int chipDeRol(String rol) {
        if (Rol.ADMIN.equals(rol)) return R.id.rolAdmin;
        if (Rol.DELEGADO.equals(rol)) return R.id.rolDelegado;
        return R.id.rolJugador;
    }

    private void aviso(int mensaje) {
        Toast.makeText(requireContext(), mensaje, Toast.LENGTH_LONG).show();
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(buscar);
        b = null;
    }
}
