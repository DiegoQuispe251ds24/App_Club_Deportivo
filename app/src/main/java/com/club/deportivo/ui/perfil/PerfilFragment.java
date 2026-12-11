package com.club.deportivo.ui.perfil;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentPerfilJugadorBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.clave.CambiarClaveActivity;
import com.club.deportivo.ui.main.MainActivity;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FechaUtils;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SelectorFoto;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * "Mi perfil" para todos los roles (usa fragment_perfil_jugador.xml).
 *  - JUGADOR: es su única pantalla.
 *  - ADMIN / DELEGADO: pestaña Perfil de la barra inferior.
 * Permite cambiar la foto, cambiar la contraseña y cerrar sesión.
 */
public class PerfilFragment extends Fragment {

    private FragmentPerfilJugadorBinding b;
    private Usuario usuario;
    private Persona persona;

    private final SelectorFoto selectorFoto = new SelectorFoto(this, this::guardarFoto);

    private static class Datos {
        Usuario usuario;
        Persona persona;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentPerfilJugadorBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        b.toolbar.setOnMenuItemClickListener(this::alElegirMenu);
        b.btnCambiarFoto.setOnClickListener(v -> selectorFoto.mostrar());
        b.chipPosicion.setClickable(false);
        b.chipEstado.setClickable(false);
        cargar();
    }

    private void cargar() {
        long id = new SessionManager(requireContext()).getUsuarioId();
        UsuarioDao usuarioDao = new UsuarioDao(requireContext());
        PersonaDao personaDao = new PersonaDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            Datos d = new Datos();
            d.usuario = usuarioDao.obtener(id);
            if (d.usuario != null && d.usuario.personaId != null) {
                d.persona = personaDao.obtener(d.usuario.personaId);
            }
            return d;
        }, d -> {
            usuario = d.usuario;
            persona = d.persona;
            mostrar();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void mostrar() {
        if (usuario == null) return;
        if (persona == null) {
            // Cuenta técnica (p. ej. el administrador inicial): solo email y rol
            b.tvNombreCompleto.setText(usuario.email);
            b.chipPosicion.setText(usuario.rol);
            b.chipEstado.setText(usuario.activo ? R.string.estado_activo : R.string.estado_inactivo);
            b.btnCambiarFoto.setVisibility(View.GONE);
            b.cardDatos.setVisibility(View.GONE);
            FotoUtils.cargar(b.ivFoto, null, 320);
            return;
        }
        FotoUtils.cargar(b.ivFoto, persona.foto, 320);
        b.tvNombreCompleto.setText(persona.nombreCompleto());
        // Jugador: su posición; otros roles: el rol
        if (persona.esJugador && persona.posicion != null) {
            b.chipPosicion.setText(persona.posicion.etiqueta);
        } else {
            b.chipPosicion.setText(usuario.rol);
        }
        b.chipEstado.setText(persona.activo ? R.string.estado_activo : R.string.estado_inactivo);
        b.tvEdad.setText(getString(R.string.edad_anios, persona.edad()));
        b.tvDni.setText(persona.dni);
        b.tvNacimiento.setText(FechaUtils.aVista(persona.fechaNacimiento));
        b.btnCambiarFoto.setVisibility(View.VISIBLE);
        b.cardDatos.setVisibility(View.VISIBLE);
    }

    private void guardarFoto(String ruta) {
        if (persona == null) {
            FotoUtils.eliminar(ruta);
            return;
        }
        String anterior = persona.foto;
        long pid = persona.id;
        PersonaDao dao = new PersonaDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            dao.actualizarFoto(pid, ruta);
            return true;
        }, ok -> {
            FotoUtils.eliminar(anterior);
            persona.foto = ruta;
            FotoUtils.cargar(b.ivFoto, ruta, 320);
            Toast.makeText(requireContext(), R.string.foto_actualizada, Toast.LENGTH_SHORT).show();
        }, e -> {
            FotoUtils.eliminar(ruta);
            Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show();
        });
    }

    private boolean alElegirMenu(MenuItem item) {
        if (item.getItemId() == R.id.action_cambiar_clave) {
            startActivity(new Intent(requireContext(), CambiarClaveActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_cerrar_sesion) {
            new MaterialAlertDialogBuilder(requireContext())
                    .setMessage(R.string.confirmar_cerrar_sesion)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.menu_cerrar_sesion, (d, w) ->
                            ((MainActivity) requireActivity()).cerrarSesion())
                    .show();
            return true;
        }
        return false;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
