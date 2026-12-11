package com.club.deportivo.ui.campeonatos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.data.InscripcionDao;
import com.club.deportivo.databinding.FragmentListaGenericaBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.InscripcionEquipo;
import com.club.deportivo.ui.common.FilaAdapter;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorInscripcion;
import com.club.deportivo.util.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detalle de un campeonato: equipos inscritos. Permite inscribir equipos (botón +)
 * y quitar inscripciones (mantener pulsada una fila). Un campeonato finalizado es de solo lectura.
 */
public class DetalleCampeonatoFragment extends Fragment {

    private static final String ARG_ID = "campeonatoId";

    private FragmentListaGenericaBinding b;
    private FilaAdapter adapter;
    private long campeonatoId;
    private Campeonato campeonato;
    /** Nombre de cada equipo inscrito, para mostrarlo en los diálogos. */
    private final Map<Long, String> nombresEquipos = new HashMap<>();

    /** Datos que se cargan en segundo plano. */
    private static class Detalle {
        Campeonato campeonato;
        List<InscripcionEquipo> inscripciones;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentListaGenericaBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        campeonatoId = getArguments() != null ? getArguments().getLong(ARG_ID) : 0;

        b.toolbar.setNavigationIcon(R.drawable.ic_back);
        b.toolbar.setNavigationContentDescription(R.string.cd_volver);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());
        b.toolbar.inflateMenu(R.menu.menu_detalle_campeonato);
        b.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_editar) {
                Bundle args = new Bundle();
                args.putLong("campeonatoId", campeonatoId);
                NavHostFragment.findNavController(this).navigate(R.id.formularioCampeonatoFragment, args);
                return true;
            }
            return false;
        });

        adapter = new FilaAdapter(this::abrirEquipo, this::confirmarQuitar);
        b.rvLista.setAdapter(adapter);
        b.tvVacio.setText(R.string.cm_inscritos_vacio);

        b.fab.setContentDescription(getString(R.string.cm_cd_inscribir));
        b.fab.setOnClickListener(v -> elegirEquipo());
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        CampeonatoDao cDao = new CampeonatoDao(requireContext());
        InscripcionDao iDao = new InscripcionDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            Detalle d = new Detalle();
            d.campeonato = cDao.obtener(campeonatoId);
            d.inscripciones = iDao.listarPorCampeonato(campeonatoId);
            return d;
        }, d -> {
            if (d.campeonato == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            campeonato = d.campeonato;
            b.toolbar.setTitle(campeonato.denominacion);
            b.toolbar.setSubtitle(getString(R.string.cm_detalle_sub, campeonato.temporada, campeonato.anio,
                    getString(ListaCampeonatosFragment.etiquetaEstado(campeonato.estado))));
            boolean editable = ReglasCampeonatoEquipos.permiteCambiarInscripciones(campeonato.estado);
            b.fab.setVisibility(editable ? View.VISIBLE : View.GONE);

            List<FilaAdapter.Fila> filas = new ArrayList<>();
            nombresEquipos.clear();
            for (InscripcionEquipo i : d.inscripciones) {
                nombresEquipos.put(i.idEquipo, i.equipoNombre);
                String delegado = i.delegadoNombre != null ? i.delegadoNombre : getString(R.string.cm_sin_delegado);
                filas.add(new FilaAdapter.Fila(i.idEquipo, i.equipoNombre,
                        getString(R.string.cm_inscrito_por, i.fechaInscripcion, delegado), null, true));
            }
            adapter.setFilas(filas);
            b.tvVacio.setVisibility(filas.isEmpty() ? View.VISIBLE : View.GONE);
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void abrirEquipo(long equipoId) {
        Bundle args = new Bundle();
        args.putLong("campeonatoId", campeonatoId);
        args.putLong("equipoId", equipoId);
        NavHostFragment.findNavController(this).navigate(R.id.detalleEquipoFragment, args);
    }

    private void elegirEquipo() {
        InscripcionDao dao = new InscripcionDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.equiposDisponibles(campeonatoId), disponibles -> {
            if (disponibles.isEmpty()) {
                Toast.makeText(requireContext(), R.string.cm_inscribir_sin_equipos, Toast.LENGTH_LONG).show();
                return;
            }
            String[] nombres = new String[disponibles.size()];
            for (int i = 0; i < nombres.length; i++) nombres[i] = disponibles.get(i).nombre;
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.cm_inscribir_titulo)
                    .setItems(nombres, (d, which) -> inscribir(disponibles.get(which)))
                    .setNegativeButton(R.string.cm_cancelar, null)
                    .show();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void inscribir(Equipo equipo) {
        InscripcionDao dao = new InscripcionDao(requireContext());
        long usuarioId = new SessionManager(requireContext()).getUsuarioId();
        AppExecutors.ejecutar(this, () -> dao.inscribir(campeonatoId, equipo.id, usuarioId), resultado -> {
            if (resultado == ErrorInscripcion.NINGUNO) {
                Toast.makeText(requireContext(), R.string.cm_inscripcion_ok, Toast.LENGTH_SHORT).show();
                cargar();
            } else {
                Toast.makeText(requireContext(), mensajeError(resultado), Toast.LENGTH_LONG).show();
            }
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void confirmarQuitar(long equipoId) {
        if (campeonato == null || !ReglasCampeonatoEquipos.permiteCambiarInscripciones(campeonato.estado)) {
            Toast.makeText(requireContext(), R.string.cm_err_quitar_finalizado, Toast.LENGTH_SHORT).show();
            return;
        }
        String nombre = nombresEquipos.containsKey(equipoId) ? nombresEquipos.get(equipoId) : "";
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cm_quitar_titulo)
                .setMessage(getString(R.string.cm_quitar_mensaje, nombre))
                .setPositiveButton(R.string.cm_quitar_si, (d, w) -> quitar(equipoId))
                .setNegativeButton(R.string.cm_cancelar, null)
                .show();
    }

    private void quitar(long equipoId) {
        InscripcionDao dao = new InscripcionDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.desinscribir(campeonatoId, equipoId), ok -> {
            Toast.makeText(requireContext(),
                    ok ? R.string.cm_quitar_ok : R.string.cm_err_quitar_finalizado, Toast.LENGTH_SHORT).show();
            cargar();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private int mensajeError(ErrorInscripcion e) {
        switch (e) {
            case YA_INSCRITO: return R.string.cm_err_ins_ya;
            case CAMPEONATO_FINALIZADO: return R.string.cm_err_ins_finalizado;
            case EQUIPO_INACTIVO: return R.string.cm_err_ins_inactivo;
            case DELEGADO_NO_VALIDO: return R.string.cm_err_ins_delegado;
            default: return R.string.cm_err_ins_no_encontrado;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
