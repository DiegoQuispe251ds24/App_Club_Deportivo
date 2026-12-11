package com.club.deportivo.ui.equipos;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.data.PlantillaDao;
import com.club.deportivo.databinding.FragmentDetalleEquipoBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.model.MiembroPlantilla;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.ui.common.FilaAdapter;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorPlantilla;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detalle de un equipo dentro de un campeonato: datos del equipo y su plantilla.
 * Tocar un jugador abre su ficha; el botón + agrega jugadores; mantener pulsado quita uno.
 */
public class DetalleEquipoFragment extends Fragment {

    private static final String ARG_CAMPEONATO = "campeonatoId";
    private static final String ARG_EQUIPO = "equipoId";

    private FragmentDetalleEquipoBinding b;
    private FilaAdapter adapter;
    private long campeonatoId;
    private long equipoId;
    private Campeonato campeonato;
    private final Map<Long, String> nombresJugadores = new HashMap<>();

    private static class Detalle {
        Campeonato campeonato;
        Equipo equipo;
        List<MiembroPlantilla> plantilla;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentDetalleEquipoBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        campeonatoId = requireArguments().getLong(ARG_CAMPEONATO);
        equipoId = requireArguments().getLong(ARG_EQUIPO);

        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        adapter = new FilaAdapter(this::abrirJugador, this::confirmarQuitar);
        b.rvLista.setAdapter(adapter);
        b.tvVacio.setText(R.string.cm_jugadores_vacio);

        b.fab.setContentDescription(getString(R.string.cm_cd_agregar_jugador));
        b.fab.setOnClickListener(v -> elegirJugador());
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        CampeonatoDao cDao = new CampeonatoDao(requireContext());
        EquipoDao eDao = new EquipoDao(requireContext());
        PlantillaDao pDao = new PlantillaDao(requireContext());
        AppExecutors.ejecutar(this, () -> {
            Detalle d = new Detalle();
            d.campeonato = cDao.obtener(campeonatoId);
            d.equipo = eDao.obtener(equipoId);
            d.plantilla = pDao.listarPorEquipo(campeonatoId, equipoId);
            return d;
        }, d -> {
            if (d.campeonato == null || d.equipo == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            mostrar(d);
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void mostrar(Detalle d) {
        campeonato = d.campeonato;
        Equipo e = d.equipo;
        b.toolbar.setTitle(e.nombre);
        b.toolbar.setSubtitle(campeonato.denominacion + " · " + campeonato.anio);

        String delegado = e.delegadoNombre != null ? e.delegadoNombre : getString(R.string.cm_sin_delegado);
        String estado = getString(e.estado == EstadoEquipo.ACTIVO ? R.string.estado_activo : R.string.estado_inactivo);
        b.tvDatos.setText(getString(R.string.cm_equipo_datos, delegado, estado, d.plantilla.size()));

        boolean editable = ReglasCampeonatoEquipos.permiteCambiarInscripciones(campeonato.estado);
        b.fab.setVisibility(editable ? View.VISIBLE : View.GONE);

        nombresJugadores.clear();
        List<FilaAdapter.Fila> filas = new ArrayList<>();
        for (MiembroPlantilla m : d.plantilla) {
            nombresJugadores.put(m.idPersona, m.nombreCompleto());
            String numero = m.dorsal != null ? "#" + m.dorsal + "  " : "";
            filas.add(new FilaAdapter.Fila(m.idPersona, numero + m.nombreCompleto(),
                    textoPosicion(m.posicion) + " · DNI " + m.dni, null, R.color.club_on_surface_variant));
        }
        adapter.setFilas(filas);
        b.tvVacio.setVisibility(filas.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String textoPosicion(String posicion) {
        Posicion p = Posicion.desdeBd(posicion);
        return p == null ? getString(R.string.cm_sin_posicion) : getString(p.etiqueta);
    }

    private void abrirJugador(long personaId) {
        Bundle args = new Bundle();
        args.putLong("personaId", personaId);
        NavHostFragment.findNavController(this).navigate(R.id.detallePersonaFragment, args);
    }

    private void elegirJugador() {
        PlantillaDao dao = new PlantillaDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.jugadoresDisponibles(campeonatoId), disponibles -> {
            if (disponibles.isEmpty()) {
                Toast.makeText(requireContext(), R.string.cm_sin_jugadores_libres, Toast.LENGTH_LONG).show();
                return;
            }
            String[] nombres = new String[disponibles.size()];
            for (int i = 0; i < nombres.length; i++) {
                Persona p = disponibles.get(i);
                nombres[i] = p.nombre + " " + p.apellidos + " (" + p.dni + ")";
            }
            new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.cm_elige_jugador)
                    .setItems(nombres, (d, which) -> pedirDorsal(disponibles.get(which)))
                    .setNegativeButton(R.string.cm_cancelar, null)
                    .show();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void pedirDorsal(Persona jugador) {
        EditText campo = new EditText(requireContext());
        campo.setInputType(InputType.TYPE_CLASS_NUMBER);
        campo.setHint(R.string.cm_dorsal_hint);
        campo.setMaxLines(1);
        FrameLayout contenedor = new FrameLayout(requireContext());
        int margen = (int) (20 * getResources().getDisplayMetrics().density);
        contenedor.setPadding(margen, margen / 2, margen, 0);
        contenedor.addView(campo);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(jugador.nombre + " " + jugador.apellidos)
                .setMessage(R.string.cm_dorsal_titulo)
                .setView(contenedor)
                .setPositiveButton(R.string.cm_agregar, (d, w) -> {
                    String texto = campo.getText() == null ? "" : campo.getText().toString().trim();
                    Integer dorsal = null;
                    if (!texto.isEmpty()) {
                        try {
                            dorsal = Integer.parseInt(texto);
                        } catch (NumberFormatException ex) {
                            Toast.makeText(requireContext(), R.string.cm_err_dorsal, Toast.LENGTH_LONG).show();
                            return;
                        }
                    }
                    agregar(jugador.id, dorsal);
                })
                .setNegativeButton(R.string.cm_cancelar, null)
                .show();
    }

    private void agregar(long personaId, Integer dorsal) {
        PlantillaDao dao = new PlantillaDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.agregar(campeonatoId, equipoId, personaId, dorsal), resultado -> {
            if (resultado == ErrorPlantilla.NINGUNO) {
                Toast.makeText(requireContext(), R.string.cm_jugador_ok, Toast.LENGTH_SHORT).show();
                cargar();
            } else {
                Toast.makeText(requireContext(), mensajeError(resultado), Toast.LENGTH_LONG).show();
            }
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void confirmarQuitar(long personaId) {
        if (campeonato == null || !ReglasCampeonatoEquipos.permiteCambiarInscripciones(campeonato.estado)) {
            Toast.makeText(requireContext(), R.string.cm_err_quitar_finalizado, Toast.LENGTH_SHORT).show();
            return;
        }
        String nombre = nombresJugadores.containsKey(personaId) ? nombresJugadores.get(personaId) : "";
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.cm_quitar_jugador_titulo)
                .setMessage(getString(R.string.cm_quitar_jugador_mensaje, nombre))
                .setPositiveButton(R.string.cm_quitar_si, (d, w) -> quitar(personaId))
                .setNegativeButton(R.string.cm_cancelar, null)
                .show();
    }

    private void quitar(long personaId) {
        PlantillaDao dao = new PlantillaDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.quitar(campeonatoId, personaId), ok -> {
            Toast.makeText(requireContext(),
                    ok ? R.string.cm_jugador_quitado : R.string.cm_err_quitar_finalizado, Toast.LENGTH_SHORT).show();
            cargar();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private int mensajeError(ErrorPlantilla e) {
        switch (e) {
            case EQUIPO_NO_INSCRITO: return R.string.cm_err_equipo_no_inscrito;
            case EQUIPO_INACTIVO: return R.string.cm_err_ins_inactivo;
            case CAMPEONATO_FINALIZADO: return R.string.cm_err_quitar_finalizado;
            case JUGADOR_NO_VALIDO: return R.string.cm_err_jug_no_valido;
            case YA_EN_OTRO_EQUIPO: return R.string.cm_err_jug_otro_equipo;
            case DORSAL_NO_VALIDO: return R.string.cm_err_dorsal;
            case DORSAL_OCUPADO: return R.string.cm_err_dorsal_ocupado;
            default: return R.string.cm_err_ins_no_encontrado;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
