package com.club.deportivo.ui.inicio;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentInicioBinding;
import com.club.deportivo.model.ResumenInicio;
import com.club.deportivo.model.Usuario;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Inicio (ADMIN y DELEGADO): saludo y totales de personas activas.
 */
public class InicioFragment extends Fragment {

    private FragmentInicioBinding b;

    /** Datos que se cargan juntos en una sola tarea de fondo. */
    private static class Datos {
        ResumenInicio resumen;
        Usuario usuario;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentInicioBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // Las tarjetas llevan a la pestaña Personas (igual que tocar el ícono de la barra inferior)
        View.OnClickListener irAPersonas = v -> {
            BottomNavigationView barra = requireActivity().findViewById(R.id.bottomNav);
            if (barra != null) barra.setSelectedItemId(R.id.nav_personas);
        };
        b.cardJugadores.setOnClickListener(irAPersonas);
        b.cardDelegados.setOnClickListener(irAPersonas);
        b.cardMenores.setOnClickListener(irAPersonas);
        b.cardSinAcceso.setOnClickListener(irAPersonas);

        cargar();
    }

    private void cargar() {
        PersonaDao personaDao = new PersonaDao(requireContext());
        UsuarioDao usuarioDao = new UsuarioDao(requireContext());
        long usuarioId = new SessionManager(requireContext()).getUsuarioId();

        AppExecutors.ejecutar(this, () -> {
            Datos d = new Datos();
            d.resumen = personaDao.resumen();
            d.usuario = usuarioDao.obtener(usuarioId);
            return d;
        }, d -> {
            String nombre = d.usuario == null ? ""
                    : d.usuario.personaNombre != null ? d.usuario.personaNombre : d.usuario.email;
            b.tvSaludo.setText(getString(R.string.inicio_saludo, nombre));
            b.tvTotalJugadores.setText(String.valueOf(d.resumen.jugadores));
            b.tvTotalDelegados.setText(String.valueOf(d.resumen.delegados));
            b.tvTotalMenores.setText(String.valueOf(d.resumen.menores));
            b.tvTotalSinAcceso.setText(String.valueOf(d.resumen.sinAcceso));
        }, e -> b.tvSaludo.setText(R.string.error_titulo));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
