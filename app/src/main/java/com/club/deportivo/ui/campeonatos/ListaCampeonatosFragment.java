package com.club.deportivo.ui.campeonatos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.CampeonatoDao;
import com.club.deportivo.databinding.FragmentListaGenericaBinding;
import com.club.deportivo.model.Campeonato;
import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.ui.common.FilaAdapter;
import com.club.deportivo.util.AppExecutors;

import java.util.ArrayList;
import java.util.List;

/**
 * Pantalla raíz "Campeonatos" del menú de administrador.
 * Tocar un campeonato abre su detalle (inscripciones); el botón + crea uno nuevo;
 * el icono de la barra abre la lista de equipos.
 */
public class ListaCampeonatosFragment extends Fragment {

    private FragmentListaGenericaBinding b;
    private FilaAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentListaGenericaBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        b.toolbar.setTitle(R.string.cm_campeonatos_titulo);
        b.toolbar.inflateMenu(R.menu.menu_campeonatos);
        b.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_equipos) {
                NavHostFragment.findNavController(this).navigate(R.id.listaEquiposFragment);
                return true;
            }
            return false;
        });

        adapter = new FilaAdapter(id -> {
            Bundle args = new Bundle();
            args.putLong("campeonatoId", id);
            NavHostFragment.findNavController(this).navigate(R.id.detalleCampeonatoFragment, args);
        }, null);
        b.rvLista.setAdapter(adapter);
        b.tvVacio.setText(R.string.cm_campeonatos_vacio);

        b.fab.setContentDescription(getString(R.string.cm_cd_nuevo_campeonato));
        b.fab.setVisibility(View.VISIBLE);
        b.fab.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.formularioCampeonatoFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        CampeonatoDao dao = new CampeonatoDao(requireContext());
        AppExecutors.ejecutar(this, dao::listar, lista -> {
            List<FilaAdapter.Fila> filas = new ArrayList<>();
            for (Campeonato c : lista) {
                filas.add(new FilaAdapter.Fila(
                        c.id,
                        c.denominacion + " " + c.anio,
                        c.temporada + " · " + c.fechaInicio + " → " + c.fechaFin,
                        getString(etiquetaEstado(c.estado)),
                        colorEstado(c.estado)));
            }
            adapter.setFilas(filas);
            b.tvVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        }, e -> b.tvVacio.setVisibility(View.VISIBLE));
    }

    /** Texto legible de un estado de campeonato. */
    static int etiquetaEstado(EstadoCampeonato estado) {
        switch (estado) {
            case EN_CURSO: return R.string.cm_estado_en_curso;
            case FINALIZADO: return R.string.cm_estado_finalizado;
            default: return R.string.cm_estado_planificado;
        }
    }

    /** Solo "En curso" destaca; los demás estados usan un color neutro. */
    static int colorEstado(EstadoCampeonato estado) {
        return estado == EstadoCampeonato.EN_CURSO ? R.color.club_primary : R.color.club_on_surface_variant;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
