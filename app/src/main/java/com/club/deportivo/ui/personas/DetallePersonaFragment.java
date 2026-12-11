package com.club.deportivo.ui.personas;

import android.content.ActivityNotFoundException;
import android.util.TypedValue;
import android.widget.TextView;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.PlantillaDao;
import com.club.deportivo.model.MiembroPlantilla;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentDetallePersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.ui.usuarios.FormularioUsuarioFragment;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FechaUtils;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Detalle de una persona: datos, secciones de jugador/delegado y acceso a la app.
 * Menú: Editar (ADMIN; DELEGADO solo jugadores) y Desactivar/Activar (solo ADMIN).
 */
public class DetallePersonaFragment extends Fragment {

    public static final String ARG_PERSONA_ID = "personaId";

    private FragmentDetallePersonaBinding b;
    private SessionManager sesion;
    private long personaId;
    private Persona persona;
    private Usuario usuario;

    private static class Datos {
        Persona persona;
        Usuario usuario;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentDetallePersonaBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        sesion = new SessionManager(requireContext());
        personaId = requireArguments().getLong(ARG_PERSONA_ID);

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        b.toolbar.setOnMenuItemClickListener(this::alElegirMenu);
        // Las opciones se muestran según permisos cuando terminan de cargar los datos
        b.toolbar.getMenu().findItem(R.id.action_editar).setVisible(false);
        b.toolbar.getMenu().findItem(R.id.action_desactivar).setVisible(false);
        // Chips informativos: no deben verse como botones
        b.chipJugador.setClickable(false);
        b.chipDelegado.setClickable(false);
        b.chipEstado.setClickable(false);

        b.btnLlamar.setOnClickListener(v -> {
            if (persona != null) abrir(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + persona.telefono)));
        });
        b.btnWhatsapp.setOnClickListener(v -> {
            if (persona != null) abrir(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("https://wa.me/" + numeroWhatsapp(persona.telefono))));
        });
        b.btnCorreo.setOnClickListener(v -> {
            if (persona != null) abrir(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + persona.correo)));
        });
        b.btnCrearAcceso.setOnClickListener(v -> crearAcceso());

        cargar();
    }

    private void cargar() {
        PersonaDao personaDao = new PersonaDao(requireContext());
        UsuarioDao usuarioDao = new UsuarioDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            Datos d = new Datos();
            d.persona = personaDao.obtener(personaId);
            d.usuario = usuarioDao.obtenerPorPersona(personaId);
            return d;
        }, d -> {
            if (d.persona == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            persona = d.persona;
            usuario = d.usuario;
            mostrar();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    /** Lista los campeonatos en los que el jugador ha tenido plantilla; tocar uno abre el equipo. */
    private void cargarEquipos() {
        PlantillaDao dao = new PlantillaDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.porPersona(personaId), lista -> {
            b.cardEquipos.setVisibility(persona.esJugador ? View.VISIBLE : View.GONE);
            b.contenedorEquipos.removeAllViews();
            b.tvSinEquipos.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
            float densidad = getResources().getDisplayMetrics().density;
            int relleno = (int) (12 * densidad);
            for (MiembroPlantilla m : lista) {
                TextView fila = new TextView(requireContext());
                fila.setText(getString(R.string.cm_membresia, m.campeonatoNombre, m.campeonatoAnio,
                        m.equipoNombre, m.dorsal == null ? "—" : String.valueOf(m.dorsal)));
                fila.setPadding(0, relleno, 0, relleno);
                fila.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
                fila.setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putLong("campeonatoId", m.idCampeonato);
                    args.putLong("equipoId", m.idEquipo);
                    NavHostFragment.findNavController(this).navigate(R.id.detalleEquipoFragment, args);
                });
                b.contenedorEquipos.addView(fila);
            }
        }, e -> { });
    }

    private void mostrar() {
        Persona p = persona;
        FotoUtils.cargar(b.ivFoto, p.foto, 256);
        b.tvNombreCompleto.setText(p.nombreCompleto());
        b.chipJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
        b.chipDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
        b.chipEstado.setText(p.activo ? R.string.estado_activo : R.string.estado_inactivo);

        b.tvDni.setText(p.dni);
        b.tvNacimiento.setText(FechaUtils.aVista(p.fechaNacimiento));
        b.tvEdad.setText(getString(R.string.edad_anios, p.edad()));

        b.groupJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
        b.tvPosicion.setText(p.posicion != null ? getString(p.posicion.etiqueta) : "—");

        b.groupDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
        boolean hayTel = p.telefono != null && !p.telefono.isEmpty();
        boolean hayCorreo = p.correo != null && !p.correo.isEmpty();
        b.tvTelefono.setText(hayTel ? p.telefono : "—");
        b.tvCorreo.setText(hayCorreo ? p.correo : "—");
        b.btnLlamar.setEnabled(hayTel);
        b.btnWhatsapp.setEnabled(hayTel);
        b.btnCorreo.setEnabled(hayCorreo);

        cargarEquipos();

        // Acceso a la app
        if (usuario != null) {
            b.groupConAcceso.setVisibility(View.VISIBLE);
            b.groupSinAcceso.setVisibility(View.GONE);
            b.tvUsuarioEmail.setText(usuario.email);
            b.tvUsuarioRol.setText(usuario.rol);
            b.tvUsuarioEstado.setText(usuario.activo ? R.string.estado_activo : R.string.estado_inactivo);
        } else {
            b.groupConAcceso.setVisibility(View.GONE);
            b.groupSinAcceso.setVisibility(View.VISIBLE);
            // Solo el administrador gestiona usuarios
            b.btnCrearAcceso.setVisibility(sesion.esAdmin() && p.activo ? View.VISIBLE : View.GONE);
        }

        // Menú según permisos
        MenuItem editar = b.toolbar.getMenu().findItem(R.id.action_editar);
        MenuItem desactivar = b.toolbar.getMenu().findItem(R.id.action_desactivar);
        editar.setVisible(puedeEditar(p));
        desactivar.setVisible(sesion.esAdmin());
        desactivar.setTitle(p.activo ? R.string.menu_desactivar : R.string.menu_activar);
    }

    /** ADMIN edita a todos; DELEGADO solo a jugadores que no son delegados. */
    private boolean puedeEditar(Persona p) {
        if (sesion.esAdmin()) return true;
        return sesion.esDelegado() && p.esJugador && !p.esDelegado;
    }

    private boolean alElegirMenu(MenuItem item) {
        if (persona == null) return false;
        if (item.getItemId() == R.id.action_editar) {
            Bundle args = new Bundle();
            args.putLong(FormularioPersonaFragment.ARG_PERSONA_ID, personaId);
            NavHostFragment.findNavController(this).navigate(R.id.formularioPersonaFragment, args);
            return true;
        }
        if (item.getItemId() == R.id.action_desactivar) {
            confirmarCambioEstado();
            return true;
        }
        return false;
    }

    private void confirmarCambioEstado() {
        boolean activar = !persona.activo;
        // El administrador no puede desactivarse a sí mismo
        if (!activar && usuario != null && usuario.id == sesion.getUsuarioId()) {
            Toast.makeText(requireContext(), R.string.error_desactivar_propio, Toast.LENGTH_LONG).show();
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(activar ? R.string.menu_activar : R.string.menu_desactivar)
                .setMessage(getString(activar ? R.string.confirmar_activar : R.string.confirmar_desactivar,
                        persona.nombreCompleto()))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    PersonaDao dao = new PersonaDao(requireContext());
                    AppExecutors.ejecutar(this, () -> {
                        dao.cambiarEstado(personaId, activar);
                        return true;
                    }, ok -> cargar(), e -> Toast.makeText(requireContext(),
                            R.string.error_generico, Toast.LENGTH_SHORT).show());
                })
                .show();
    }

    private void crearAcceso() {
        Bundle args = new Bundle();
        args.putLong(FormularioUsuarioFragment.ARG_PERSONA_ID, personaId);
        NavHostFragment.findNavController(this).navigate(R.id.formularioUsuarioFragment, args);
    }

    /** wa.me exige el número con código de país y sin "+": se asume Perú (51) si tiene 9 dígitos. */
    private static String numeroWhatsapp(String tel) {
        String n = tel == null ? "" : tel.replaceAll("[^0-9]", "");
        return n.length() == 9 ? "51" + n : n;
    }

    private void abrir(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.error_sin_app, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
