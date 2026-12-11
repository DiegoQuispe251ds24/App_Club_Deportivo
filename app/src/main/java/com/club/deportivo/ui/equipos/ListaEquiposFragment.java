package com.club.deportivo.ui.equipos;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.EquipoDao;
import com.club.deportivo.databinding.FragmentListaGenericaBinding;
import com.club.deportivo.model.Equipo;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.ui.common.FilaAdapter;
import com.club.deportivo.util.AppExecutors;

import java.util.ArrayList;
import java.util.List;

/** Lista de equipos. Tocar uno lo edita; el botón + crea uno nuevo. */
public class ListaEquiposFragment extends Fragment {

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
        b.toolbar.setTitle(R.string.cm_equipos_titulo);
        b.toolbar.setNavigationIcon(R.drawable.ic_back);
        b.toolbar.setNavigationContentDescription(R.string.cd_volver);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        adapter = new FilaAdapter(id -> {
            Bundle args = new Bundle();
            args.putLong("equipoId", id);
            NavHostFragment.findNavController(this).navigate(R.id.formularioEquipoFragment, args);
        }, null);
        b.rvLista.setAdapter(adapter);
        b.tvVacio.setText(R.string.cm_equipos_vacio);

        b.fab.setContentDescription(getString(R.string.cm_cd_nuevo_equipo));
        b.fab.setVisibility(View.VISIBLE);
        b.fab.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.formularioEquipoFragment));
    }

    @Override
    public void onResume() {
        super.onResume();
        cargar();
    }

    private void cargar() {
        EquipoDao dao = new EquipoDao(requireContext());
        AppExecutors.ejecutar(this, () -> dao.listar(null), lista -> {
            List<FilaAdapter.Fila> filas = new ArrayList<>();
            for (Equipo e : lista) {
                boolean activo = e.estado == EstadoEquipo.ACTIVO;
                String delegado = e.delegadoNombre != null ? e.delegadoNombre : getString(R.string.cm_sin_delegado);
                filas.add(new FilaAdapter.Fila(e.id, e.nombre,
                        delegado + " · " + e.dniDelegado,
                        getString(activo ? R.string.estado_activo : R.string.estado_inactivo),
                        activo));
            }
            adapter.setFilas(filas);
            b.tvVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        }, e -> b.tvVacio.setVisibility(View.VISIBLE));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
