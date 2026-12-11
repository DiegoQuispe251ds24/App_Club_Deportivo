package com.club.deportivo.ui.equipos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.databinding.FragmentFormularioEquipoBinding;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.Persona;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.ReglasCampeonatoEquipos;

import java.util.ArrayList;
import java.util.List;

/**
 * Alta y edición de equipos. El delegado se elige de los delegados activos que aún
 * no representan a otro equipo (cada delegado representa como máximo un equipo).
 */
public class FormularioEquipoFragment extends Fragment {

    private static final String ARG_ID = "equipoId";
    private static final long SIN_ID = 0L;

    private FragmentFormularioEquipoBinding b;
    private long equipoId;
    private Equipo original;
    private String dniSeleccionado;
    /** DNI de cada opción del desplegable, en el mismo orden que sus textos. */
    private final List<String> dnis = new ArrayList<>();

    /** Datos que se cargan en segundo plano. */
    private static class Datos {
        Equipo equipo;
        List<Persona> delegados;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentFormularioEquipoBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        equipoId = getArguments() != null ? getArguments().getLong(ARG_ID) : SIN_ID;
        b.toolbar.setTitle(equipoId == SIN_ID ? R.string.cm_form_equipo_nuevo : R.string.cm_form_equipo_editar);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        b.btnGuardar.setOnClickListener(v -> guardar());
        b.etDelegado.setOnItemClickListener((parent, v, posicion, id) -> dniSeleccionado = dnis.get(posicion));
        cargarDatos();
    }

    private void cargarDatos() {
        EquipoDao dao = new EquipoDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            Datos d = new Datos();
            d.equipo = equipoId == SIN_ID ? null : dao.obtener(equipoId);
            d.delegados = dao.delegadosDisponibles(equipoId);
            return d;
        }, d -> {
            if (equipoId != SIN_ID && d.equipo == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            mostrar(d);
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void mostrar(Datos d) {
        original = d.equipo;
        List<String> textos = new ArrayList<>();
        dnis.clear();

        if (original != null) {
            b.etNombre.setText(original.nombre);
            b.etLogo.setText(original.logotipoUrl);
            b.swActivo.setChecked(original.estado == EstadoEquipo.ACTIVO);
            // El delegado actual debe aparecer aunque ya no esté en la lista de disponibles
            if (!contiene(d.delegados, original.dniDelegado)) {
                String nombre = original.delegadoNombre != null ? original.delegadoNombre : "";
                textos.add(nombre + " (" + original.dniDelegado + ")");
                dnis.add(original.dniDelegado);
            }
        }
        for (Persona p : d.delegados) {
            textos.add(p.nombreCompleto() + " (" + p.dni + ")");
            dnis.add(p.dni);
        }

        b.etDelegado.setAdapter(new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_list_item_1, textos));
        b.tvSinDelegados.setVisibility(dnis.isEmpty() ? View.VISIBLE : View.GONE);

        if (original != null) {
            dniSeleccionado = original.dniDelegado;
            int indice = dnis.indexOf(dniSeleccionado);
            if (indice >= 0) b.etDelegado.setText(textos.get(indice), false);
        }
    }

    private static boolean contiene(List<Persona> personas, String dni) {
        for (Persona p : personas) {
            if (p.dni.equals(dni)) return true;
        }
        return false;
    }

    private void guardar() {
        b.tilNombre.setError(null);
        b.tilDelegado.setError(null);

        String nombre = texto(b.etNombre);
        if (!ReglasCampeonatoEquipos.nombreEquipoValido(nombre)) {
            b.tilNombre.setError(getString(R.string.cm_error_nombre_equipo));
            return;
        }
        if (dniSeleccionado == null) {
            b.tilDelegado.setError(getString(R.string.cm_error_delegado));
            return;
        }

        String logo = texto(b.etLogo);
        Equipo e = original != null ? original : new Equipo();
        e.nombre = nombre;
        e.dniDelegado = dniSeleccionado;
        e.logotipoUrl = logo.isEmpty() ? null : logo;
        e.estado = b.swActivo.isChecked() ? EstadoEquipo.ACTIVO : EstadoEquipo.INACTIVO;

        final Equipo aGuardar = e;
        final EquipoDao dao = new EquipoDao(requireContext());
        b.btnGuardar.setEnabled(false);
        AppExecutors.<Long>ejecutar(this, () -> {
            if (dao.existeNombre(aGuardar.nombre, aGuardar.id)) return -1L;
            if (aGuardar.id == SIN_ID) return dao.insertar(aGuardar);
            dao.actualizar(aGuardar);
            return aGuardar.id;
        }, resultado -> {
            if (resultado == -1L) {
                b.btnGuardar.setEnabled(true);
                b.tilNombre.setError(getString(R.string.cm_error_nombre_repetido));
                return;
            }
            Toast.makeText(requireContext(), R.string.guardado_ok, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigateUp();
        }, err -> {
            b.btnGuardar.setEnabled(true);
            Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show();
        });
    }

    private static String texto(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
