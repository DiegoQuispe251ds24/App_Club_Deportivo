package com.club.deportivo.ui.usuarios;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.UsuarioDao;
import com.club.deportivo.databinding.FragmentListaUsuariosBinding;
import com.club.deportivo.util.AppExecutors;

/**
 * Lista de usuarios (solo ADMIN). Tocar uno abre la edición; el botón + crea uno nuevo.
 */
public class ListaUsuariosFragment extends Fragment {

    private FragmentListaUsuariosBinding b;
    private UsuarioAdapter adapter;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentListaUsuariosBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        adapter = new UsuarioAdapter(u -> {
            Bundle args = new Bundle();
            args.putLong(FormularioUsuarioFragment.ARG_USUARIO_ID, u.id);
            NavHostFragment.findNavController(this).navigate(R.id.formularioUsuarioFragment, args);
        });
        b.rvUsuarios.setAdapter(adapter);
        b.swipe.setOnRefreshListener(this::cargar);
        b.fabNuevoUsuario.setOnClickListener(v ->
                NavHostFragment.findNavController(this).navigate(R.id.formularioUsuarioFragment));
        cargar();
    }

    private void cargar() {
        UsuarioDao dao = new UsuarioDao(requireContext());
        AppExecutors.ejecutar(this, dao::listar, lista -> {
            b.swipe.setRefreshing(false);
            adapter.setLista(lista);
            b.tvVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        }, e -> {
            b.swipe.setRefreshing(false);
            b.tvVacio.setText(R.string.error_titulo);
            b.tvVacio.setVisibility(View.VISIBLE);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
