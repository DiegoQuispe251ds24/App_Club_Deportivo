package com.club.deportivo.ui.usuarios;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemUsuarioBinding;
import com.club.deportivo.model.Usuario;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de item_usuario.xml.
 */
public class UsuarioAdapter extends RecyclerView.Adapter<UsuarioAdapter.VH> {

    public interface OnUsuarioClick { void alTocar(Usuario usuario); }

    private final List<Usuario> lista = new ArrayList<>();
    private final OnUsuarioClick listener;

    public UsuarioAdapter(OnUsuarioClick listener) {
        this.listener = listener;
    }

    public void setLista(List<Usuario> nueva) {
        lista.clear();
        lista.addAll(nueva);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemUsuarioBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        h.bind(lista.get(position));
    }

    @Override
    public int getItemCount() {
        return lista.size();
    }

    class VH extends RecyclerView.ViewHolder {
        private final ItemUsuarioBinding b;

        VH(ItemUsuarioBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(Usuario u) {
            Context ctx = b.getRoot().getContext();
            b.tvEmail.setText(u.email);
            String persona = u.personaNombre != null ? u.personaNombre : ctx.getString(R.string.cuenta_tecnica);
            b.tvDetalle.setText(ctx.getString(R.string.usuario_detalle, u.rol, persona));
            b.tvEstado.setText(u.activo ? R.string.estado_activo : R.string.estado_inactivo);
            b.tvEstado.setTextColor(ContextCompat.getColor(ctx,
                    u.activo ? R.color.club_primary : R.color.club_error));
            b.getRoot().setOnClickListener(v -> listener.alTocar(u));
        }
    }
}
