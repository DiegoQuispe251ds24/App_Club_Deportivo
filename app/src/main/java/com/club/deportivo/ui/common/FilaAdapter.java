package com.club.deportivo.ui.common;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.club.deportivo.R;
import com.club.deportivo.databinding.ItemFilaBinding;

import java.util.ArrayList;
import java.util.List;

/**
 * Adaptador genérico de item_fila.xml (título, subtítulo y etiqueta de estado).
 * Lo usan las listas de campeonatos, equipos e inscripciones.
 */
public class FilaAdapter extends RecyclerView.Adapter<FilaAdapter.VH> {

    /** Datos de una fila ya formateados para mostrar. */
    public static class Fila {
        public final long id;
        public final String titulo;
        public final String subtitulo;
        /** Texto de estado; vacío o null para ocultarlo. */
        public final String etiqueta;
        /** Recurso de color del texto de la etiqueta (R.color.*). */
        public final int colorEtiqueta;

        /** Versión simple: true = primario ("correcto"), false = error ("atención"). */
        public Fila(long id, String titulo, String subtitulo, String etiqueta, boolean etiquetaOk) {
            this(id, titulo, subtitulo, etiqueta, etiquetaOk ? R.color.club_primary : R.color.club_error);
        }

        public Fila(long id, String titulo, String subtitulo, String etiqueta, int colorEtiqueta) {
            this.id = id;
            this.titulo = titulo;
            this.subtitulo = subtitulo;
            this.etiqueta = etiqueta;
            this.colorEtiqueta = colorEtiqueta;
        }
    }

    public interface OnFilaTocada { void alTocar(long id); }
    public interface OnFilaMantenida { void alMantener(long id); }

    private final List<Fila> filas = new ArrayList<>();
    private final OnFilaTocada onTocar;
    private final OnFilaMantenida onMantener;

    public FilaAdapter(OnFilaTocada onTocar, OnFilaMantenida onMantener) {
        this.onTocar = onTocar;
        this.onMantener = onMantener;
    }

    public void setFilas(List<Fila> nuevas) {
        filas.clear();
        filas.addAll(nuevas);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemFilaBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        h.bind(filas.get(position));
    }

    @Override
    public int getItemCount() {
        return filas.size();
    }

    class VH extends RecyclerView.ViewHolder {
        private final ItemFilaBinding b;

        VH(ItemFilaBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(Fila f) {
            b.tvTitulo.setText(f.titulo);
            b.tvSubtitulo.setText(f.subtitulo);
            boolean hayEtiqueta = f.etiqueta != null && !f.etiqueta.isEmpty();
            b.tvEtiqueta.setVisibility(hayEtiqueta ? android.view.View.VISIBLE : android.view.View.GONE);
            if (hayEtiqueta) {
                b.tvEtiqueta.setText(f.etiqueta);
                b.tvEtiqueta.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), f.colorEtiqueta));
            }
            b.getRoot().setOnClickListener(onTocar == null ? null : v -> onTocar.alTocar(f.id));
            b.getRoot().setOnLongClickListener(onMantener == null ? null : v -> {
                onMantener.alMantener(f.id);
                return true;
            });
        }
    }
}
