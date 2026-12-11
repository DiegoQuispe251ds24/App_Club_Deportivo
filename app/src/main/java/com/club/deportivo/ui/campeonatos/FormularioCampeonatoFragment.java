package com.club.deportivo.ui.campeonatos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.databinding.FragmentFormularioCampeonatoBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.Validaciones;

/**
 * Alta y edición de campeonatos. Las reglas (fechas, año, puntos) están en ReglasCampeonatoEquipos.
 */
public class FormularioCampeonatoFragment extends Fragment {

    private static final String ARG_ID = "campeonatoId";

    private FragmentFormularioCampeonatoBinding b;
    private long campeonatoId;
    private Campeonato original;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentFormularioCampeonatoBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        campeonatoId = getArguments() != null ? getArguments().getLong(ARG_ID) : 0;
        b.toolbar.setTitle(campeonatoId == 0 ? R.string.cm_form_campeonato_nuevo : R.string.cm_form_campeonato_editar);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        b.btnGuardar.setOnClickListener(v -> guardar());

        if (campeonatoId != 0) {
            cargarExistente();
        } else {
            b.chipPlanificado.setChecked(true);
        }
    }

    private void cargarExistente() {
        CampeonatoDao dao = new CampeonatoDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.obtener(campeonatoId), c -> {
            if (c == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            original = c;
            b.etDenominacion.setText(c.denominacion);
            b.etTemporada.setText(c.temporada);
            b.etAnio.setText(String.valueOf(c.anio));
            b.etInicio.setText(c.fechaInicio);
            b.etFin.setText(c.fechaFin);
            b.etVictoria.setText(String.valueOf(c.puntosVictoria));
            b.etEmpate.setText(String.valueOf(c.puntosEmpate));
            switch (c.estado) {
                case EN_CURSO: b.chipEnCurso.setChecked(true); break;
                case FINALIZADO: b.chipFinalizado.setChecked(true); break;
                default: b.chipPlanificado.setChecked(true); break;
            }
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void guardar() {
        limpiarErrores();

        String denominacion = texto(b.etDenominacion);
        if (Validaciones.vacio(denominacion)) {
            b.tilDenominacion.setError(getString(R.string.error_requerido));
            return;
        }
        String temporada = texto(b.etTemporada);
        if (Validaciones.vacio(temporada)) {
            b.tilTemporada.setError(getString(R.string.error_requerido));
            return;
        }
        Integer anio = entero(b.etAnio);
        if (anio == null || !ReglasCampeonatoEquipos.anioValido(anio)) {
            b.tilAnio.setError(getString(R.string.cm_error_anio));
            return;
        }
        String inicio = texto(b.etInicio);
        String fin = texto(b.etFin);
        if (!ReglasCampeonatoEquipos.fechasValidas(inicio, fin)) {
            b.tilInicio.setError(getString(R.string.cm_error_fechas));
            b.tilFin.setError(getString(R.string.cm_error_fechas));
            return;
        }
        Integer victoria = entero(b.etVictoria);
        Integer empate = entero(b.etEmpate);
        if (victoria == null || empate == null || !ReglasCampeonatoEquipos.puntosValidos(victoria, empate)) {
            b.tilEmpate.setError(getString(R.string.cm_error_puntos));
            return;
        }

        Campeonato c = original != null ? original : new Campeonato();
        c.denominacion = denominacion;
        c.temporada = temporada;
        c.anio = anio;
        c.fechaInicio = inicio;
        c.fechaFin = fin;
        c.puntosVictoria = victoria;
        c.puntosEmpate = empate;
        c.estado = estadoSeleccionado();

        final Campeonato aGuardar = c;
        final CampeonatoDao dao = new CampeonatoDao(requireContext());
        b.btnGuardar.setEnabled(false);
        AppExecutors.<Long>ejecutar(this, () -> {
            if (aGuardar.id == 0) return dao.insertar(aGuardar);
            dao.actualizar(aGuardar);
            return aGuardar.id;
        }, id -> {
            Toast.makeText(requireContext(), R.string.guardado_ok, Toast.LENGTH_SHORT).show();
            NavHostFragment.findNavController(this).navigateUp();
        }, err -> {
            b.btnGuardar.setEnabled(true);
            Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show();
        });
    }

    private EstadoCampeonato estadoSeleccionado() {
        int id = b.chipsEstado.getCheckedChipId();
        if (id == R.id.chipEnCurso) return EstadoCampeonato.EN_CURSO;
        if (id == R.id.chipFinalizado) return EstadoCampeonato.FINALIZADO;
        return EstadoCampeonato.PLANIFICADO;
    }

    private void limpiarErrores() {
        b.tilDenominacion.setError(null);
        b.tilTemporada.setError(null);
        b.tilAnio.setError(null);
        b.tilInicio.setError(null);
        b.tilFin.setError(null);
        b.tilEmpate.setError(null);
    }

    private static String texto(EditText e) {
        return e.getText() == null ? "" : e.getText().toString().trim();
    }

    private static Integer entero(EditText e) {
        try {
            return Integer.parseInt(texto(e));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
