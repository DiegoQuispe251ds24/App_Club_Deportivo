package com.club.deportivo.ui.personas;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentListaPersonasBinding;
import com.club.deportivo.model.FiltroPersonas;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.util.AppExecutors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

/**
 * Lista de personas con búsqueda, pestañas por tipo y filtros por estado y posición.
 * ADMIN y DELEGADO pueden agregar personas (el delegado solo jugadores).
 */
public class ListaPersonasFragment extends Fragment {

    private static final long ESPERA_BUSQUEDA_MS = 300;

    private FragmentListaPersonasBinding b;
    private PersonaAdapter adapter;
    private PersonaDao dao;

    /** El filtro vive en el Fragment (no en la vista) para conservarse al volver del detalle. */
    private final FiltroPersonas filtro = new FiltroPersonas();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable buscar = this::cargar;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentListaPersonasBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        dao = new PersonaDao(requireContext());

        adapter = new PersonaAdapter(p -> {
            Bundle args = new Bundle();
            args.putLong(DetallePersonaFragment.ARG_PERSONA_ID, p.id);
            NavHostFragment.findNavController(this).navigate(R.id.detallePersonaFragment, args);
        });
        b.rvPersonas.setAdapter(adapter);

        // 1. Restaurar el estado del filtro en las vistas (antes de poner los listeners)
        b.etBuscar.setText(filtro.texto);
        TabLayout.Tab tab = b.tabs.getTabAt(filtro.tipo);
        if (tab != null) tab.select();
        b.chipActivos.setChecked(filtro.activos);
        b.chipInactivos.setChecked(filtro.inactivos);
        actualizarChipPosicion();

        // 2. Listeners
        b.etBuscar.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void onTextChanged(CharSequence s, int a, int c, int d) { }
            @Override public void afterTextChanged(Editable s) {
                filtro.texto = s.toString();
                handler.removeCallbacks(buscar);
                handler.postDelayed(buscar, ESPERA_BUSQUEDA_MS);   // espera a que termine de escribir
            }
        });
        b.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab t) {
                filtro.tipo = t.getPosition();
                cargar();
            }
            @Override public void onTabUnselected(TabLayout.Tab t) { }
            @Override public void onTabReselected(TabLayout.Tab t) { }
        });
        b.chipActivos.setOnCheckedChangeListener((c, checked) -> {
            filtro.activos = checked;
            cargar();
        });
        b.chipInactivos.setOnCheckedChangeListener((c, checked) -> {
            filtro.inactivos = checked;
            cargar();
        });
        b.chipPosicion.setOnClickListener(v -> elegirPosicion());
        b.chipPosicion.setOnCloseIconClickListener(v -> {
            filtro.posicion = null;
            actualizarChipPosicion();
            cargar();
        });

        b.swipe.setOnRefreshListener(this::cargar);
        b.btnReintentar.setOnClickListener(v -> cargar());
        b.fabNuevaPersona.setOnClickListener(v -> nuevaPersona());
        b.btnVacioAgregar.setOnClickListener(v -> nuevaPersona());

        cargar();
    }

    private void cargar() {
        if (b == null) return;
        if (!b.swipe.isRefreshing()) b.progress.setVisibility(View.VISIBLE);
        b.estadoError.setVisibility(View.GONE);

        AppExecutors.ejecutar(this, () -> dao.listar(filtro), lista -> {
            b.progress.setVisibility(View.GONE);
            b.swipe.setRefreshing(false);
            adapter.setLista(lista);
            boolean vacia = lista.isEmpty();
            b.estadoVacio.setVisibility(vacia ? View.VISIBLE : View.GONE);
            b.rvPersonas.setVisibility(vacia ? View.INVISIBLE : View.VISIBLE);
        }, e -> {
            b.progress.setVisibility(View.GONE);
            b.swipe.setRefreshing(false);
            b.estadoVacio.setVisibility(View.GONE);
            b.rvPersonas.setVisibility(View.INVISIBLE);
            b.estadoError.setVisibility(View.VISIBLE);
        });
    }

    private void elegirPosicion() {
        Posicion[] valores = Posicion.values();
        String[] opciones = new String[valores.length + 1];
        opciones[0] = getString(R.string.pos_todas);
        int marcada = 0;
        for (int i = 0; i < valores.length; i++) {
            opciones[i + 1] = getString(valores[i].etiqueta);
            if (valores[i] == filtro.posicion) marcada = i + 1;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.chip_posicion)
                .setSingleChoiceItems(opciones, marcada, (d, which) -> {
                    filtro.posicion = which == 0 ? null : valores[which - 1];
                    actualizarChipPosicion();
                    cargar();
                    d.dismiss();
                })
                .show();
    }

    private void actualizarChipPosicion() {
        boolean hay = filtro.posicion != null;
        b.chipPosicion.setText(hay ? getString(filtro.posicion.etiqueta) : getString(R.string.chip_posicion));
        b.chipPosicion.setCloseIconVisible(hay);
    }

    private void nuevaPersona() {
        NavHostFragment.findNavController(this).navigate(R.id.formularioPersonaFragment);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(buscar);
        b = null;
    }
}
