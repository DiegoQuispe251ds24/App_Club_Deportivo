package com.club.deportivo.ui.personas;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemPersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.util.FotoUtils;
import com.google.android.material.chip.Chip;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador de item_persona.xml. Se usa en la lista de personas y, en modo selección,
 * en el formulario de usuario para elegir la persona vinculada.
 */
public class PersonaAdapter extends RecyclerView.Adapter<PersonaAdapter.VH> {

    public interface OnPersonaClick { void alTocar(Persona persona); }

    private final List<Persona> lista = new ArrayList<>();
    private final OnPersonaClick listener;
    /** Solo en modo selección: id de la persona marcada (0 = ninguna). */
    private long seleccionadaId = 0;

    public PersonaAdapter(OnPersonaClick listener) {
        this.listener = listener;
    }

    public void setLista(List<Persona> nueva) {
        lista.clear();
        lista.addAll(nueva);
        notifyDataSetChanged();
    }

    public void setSeleccionada(long id) {
        seleccionadaId = id;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemPersonaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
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
        private final ItemPersonaBinding b;
        private final int fondoNormal;

        VH(ItemPersonaBinding b) {
            super(b.getRoot());
            this.b = b;
            // Los chips son informativos: que no capturen el toque de la fila
            for (Chip c : new Chip[]{b.chipJugador, b.chipDelegado, b.chipPosicionItem}) {
                c.setClickable(false);
                c.setFocusable(false);
            }
            TypedValue tv = new TypedValue();
            b.getRoot().getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
            fondoNormal = tv.resourceId;
        }

        void bind(Persona p) {
            Context ctx = b.getRoot().getContext();

            b.tvNombre.setText(p.nombreLista());
            b.chipJugador.setVisibility(p.esJugador ? View.VISIBLE : View.GONE);
            b.chipDelegado.setVisibility(p.esDelegado ? View.VISIBLE : View.GONE);
            if (p.esJugador && p.posicion != null) {
                b.chipPosicionItem.setText(p.posicion.etiqueta);
                b.chipPosicionItem.setVisibility(View.VISIBLE);
            } else {
                b.chipPosicionItem.setVisibility(View.GONE);
            }
            b.tvSecundario.setText(ctx.getString(R.string.item_secundario, p.dni, p.edad()));

            b.tvEstado.setText(p.activo ? R.string.estado_activo : R.string.estado_inactivo);
            b.tvEstado.setTextColor(ContextCompat.getColor(ctx,
                    p.activo ? R.color.club_primary : R.color.club_error));

            // El ícono de llave indica que tiene acceso; se describe para lectores de pantalla
            b.ivAcceso.setVisibility(p.tieneAcceso ? View.VISIBLE : View.INVISIBLE);
            ViewCompat.setStateDescription(b.getRoot(),
                    p.tieneAcceso ? ctx.getString(R.string.cd_tiene_acceso) : null);

            FotoUtils.cargar(b.ivAvatar, p.foto, 96);

            // Modo selección: resaltar la persona elegida
            if (seleccionadaId != 0 && p.id == seleccionadaId) {
                b.getRoot().setBackgroundColor(ContextCompat.getColor(ctx, R.color.club_secondary_container));
            } else {
                b.getRoot().setBackgroundResource(fondoNormal);
            }

            b.getRoot().setOnClickListener(v -> listener.alTocar(p));
        }
    }
}
