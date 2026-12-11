package com.club.deportivo.ui.personas;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.club.deportivo.R;
import com.club.deportivo.data.PersonaDao;
import com.club.deportivo.databinding.FragmentFormularioPersonaBinding;
import com.club.deportivo.model.Persona;
import com.club.deportivo.model.Posicion;
import com.club.deportivo.ui.usuarios.FormularioUsuarioFragment;
import com.club.deportivo.util.AppExecutors;
import com.club.deportivo.util.FechaUtils;
import com.club.deportivo.util.FotoUtils;
import com.club.deportivo.util.SelectorFoto;
import com.club.deportivo.util.SessionManager;
import com.club.deportivo.util.Validaciones;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;

/**
 * Alta y edición de personas.
 * Sin argumento = nueva persona; con ARG_PERSONA_ID = edición.
 */
public class FormularioPersonaFragment extends Fragment {

    public static final String ARG_PERSONA_ID = "personaId";

    private static final String TAG_FECHA = "selector_fecha";
    private static final String S_FECHA = "fecha";
    private static final String S_FOTO = "foto";

    private FragmentFormularioPersonaBinding b;
    private SessionManager sesion;
    private PersonaDao dao;

    private long personaId;            // 0 = nueva
    private Persona original;          // datos cargados (modo edición)
    private String fechaIso;           // fecha elegida (yyyy-MM-dd)
    private String fotoRuta;           // foto actual en el formulario
    private boolean guardado;

    /** Debe crearse como campo: registra los launchers de cámara y galería. */
    private final SelectorFoto selectorFoto = new SelectorFoto(this, ruta -> {
        // Si se reemplaza una foto nueva aún no guardada, se borra la anterior
        if (fotoRuta != null && !esFotoOriginal(fotoRuta)) FotoUtils.eliminar(fotoRuta);
        fotoRuta = ruta;
        if (b != null) FotoUtils.cargar(b.ivFoto, fotoRuta, 192);
    });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentFormularioPersonaBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        sesion = new SessionManager(requireContext());
        dao = new PersonaDao(requireContext());
        personaId = getArguments() != null ? getArguments().getLong(ARG_PERSONA_ID, 0) : 0;

        if (savedInstanceState != null) {
            fechaIso = savedInstanceState.getString(S_FECHA);
            fotoRuta = savedInstanceState.getString(S_FOTO);
        }

        b.toolbar.setTitle(personaId == 0 ? R.string.form_titulo_nueva : R.string.form_titulo_editar);
        b.toolbar.setNavigationOnClickListener(v -> NavHostFragment.findNavController(this).navigateUp());

        b.cbJugador.setOnCheckedChangeListener((c, x) -> actualizarSecciones());
        b.cbDelegado.setOnCheckedChangeListener((c, x) -> actualizarSecciones());
        b.etFecha.setOnClickListener(v -> elegirFecha());
        b.btnFoto.setOnClickListener(v -> selectorFoto.mostrar());
        b.btnGuardar.setOnClickListener(v -> guardar());
        reconectarSelectorFecha();

        aplicarPermisos();
        FotoUtils.cargar(b.ivFoto, fotoRuta, 192);

        if (personaId != 0) {
            cargar(savedInstanceState == null);
        } else if (savedInstanceState == null && sesion.esDelegado()) {
            b.cbJugador.setChecked(true);     // el delegado solo registra jugadores
        }
        actualizarSecciones();
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // Tras rotar, las casillas se restauran solas pero la visibilidad de las secciones no
        actualizarSecciones();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(S_FECHA, fechaIso);
        outState.putString(S_FOTO, fotoRuta);
    }

    // ------------------------------------------------------------------ carga

    /** @param llenarCampos false tras una rotación: los campos ya tienen lo que escribió el usuario. */
    private void cargar(boolean llenarCampos) {
        AppExecutors.ejecutar(this, () -> dao.obtener(personaId), p -> {
            if (p == null) {
                Toast.makeText(requireContext(), R.string.error_no_encontrado, Toast.LENGTH_SHORT).show();
                NavHostFragment.findNavController(this).navigateUp();
                return;
            }
            original = p;
            if (llenarCampos) llenar(p);
            aplicarPermisos();
            actualizarSecciones();
        }, e -> Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show());
    }

    private void llenar(Persona p) {
        b.cbJugador.setChecked(p.esJugador);
        b.cbDelegado.setChecked(p.esDelegado);
        b.etDni.setText(p.dni);
        b.etNombre.setText(p.nombre);
        b.etApellidos.setText(p.apellidos);
        fechaIso = p.fechaNacimiento;
        b.etFecha.setText(FechaUtils.aVista(fechaIso));
        b.swActivo.setChecked(p.activo);
        if (p.posicion != null) b.chipsPosicion.check(chipDe(p.posicion));
        b.etTelefono.setText(p.telefono);
        b.etCorreo.setText(p.correo);
        b.cbConsentimiento.setChecked(p.consentimientoAdulto);
        fotoRuta = p.foto;
        FotoUtils.cargar(b.ivFoto, fotoRuta, 192);
    }

    // ------------------------------------------------------------------ reglas de la vista

    /** Restricciones por rol (ver la guía: permisos del delegado). */
    private void aplicarPermisos() {
        boolean admin = sesion.esAdmin();
        b.cbDelegado.setEnabled(admin);
        b.cbJugador.setEnabled(admin);
        b.swActivo.setEnabled(admin);
        // Crear acceso: solo ADMIN y solo si la persona aún no tiene usuario
        boolean yaTieneAcceso = original != null && original.tieneAcceso;
        b.cbCrearAcceso.setVisibility(admin && !yaTieneAcceso ? View.VISIBLE : View.GONE);
    }

    private void actualizarSecciones() {
        if (b == null) return;
        b.groupJugador.setVisibility(b.cbJugador.isChecked() ? View.VISIBLE : View.GONE);
        b.groupDelegado.setVisibility(b.cbDelegado.isChecked() ? View.VISIBLE : View.GONE);
        boolean menor = fechaIso != null && FechaUtils.edad(fechaIso) < 18;
        b.tvAvisoMenor.setVisibility(menor ? View.VISIBLE : View.GONE);
        b.cbConsentimiento.setVisibility(menor ? View.VISIBLE : View.GONE);
    }

    private void elegirFecha() {
        CalendarConstraints restricciones = new CalendarConstraints.Builder()
                .setEnd(System.currentTimeMillis())
                .setValidator(DateValidatorPointBackward.now())   // no se permiten fechas futuras
                .build();
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(R.string.hint_fecha)
                .setSelection(fechaIso != null ? FechaUtils.aMillisUtc(fechaIso) : null)
                .setCalendarConstraints(restricciones)
                .build();
        picker.addOnPositiveButtonClickListener(this::alElegirFecha);
        picker.show(getChildFragmentManager(), TAG_FECHA);
    }

    /** Si el selector seguía abierto al rotar, se vuelve a conectar su listener. */
    @SuppressWarnings("unchecked")
    private void reconectarSelectorFecha() {
        Fragment f = getChildFragmentManager().findFragmentByTag(TAG_FECHA);
        if (f instanceof MaterialDatePicker) {
            ((MaterialDatePicker<Long>) f).addOnPositiveButtonClickListener(this::alElegirFecha);
        }
    }

    private void alElegirFecha(Long millis) {
        if (millis == null || b == null) return;
        fechaIso = FechaUtils.desdeMillisUtc(millis);
        b.etFecha.setText(FechaUtils.aVista(fechaIso));
        b.tilFecha.setError(null);
        actualizarSecciones();
    }

    // ------------------------------------------------------------------ guardar

    private void guardar() {
        Persona p = leerYValidar();
        if (p == null) return;

        boolean crearAcceso = b.cbCrearAcceso.getVisibility() == View.VISIBLE && b.cbCrearAcceso.isChecked();
        String fotoAnterior = original != null ? original.foto : null;
        b.btnGuardar.setEnabled(false);

        AppExecutors.<Long>ejecutar(this, () -> {
            if (dao.existeDni(p.dni, p.id)) return -1L;
            if (p.id == 0) {
                return dao.insertar(p);
            }
            dao.actualizar(p);
            return p.id;
        }, id -> {
            b.btnGuardar.setEnabled(true);
            if (id == -1L) {
                b.tilDni.setError(getString(R.string.error_dni_repetido));
                b.etDni.requestFocus();
                return;
            }
            guardado = true;
            // Si cambió la foto, se borra el archivo anterior para no acumular basura
            if (fotoAnterior != null && !fotoAnterior.equals(p.foto)) FotoUtils.eliminar(fotoAnterior);
            Toast.makeText(requireContext(), R.string.guardado_ok, Toast.LENGTH_SHORT).show();

            if (crearAcceso) {
                // Abre el formulario de usuario con la persona ya vinculada y saca este formulario de la pila
                Bundle args = new Bundle();
                args.putLong(FormularioUsuarioFragment.ARG_PERSONA_ID, id);
                NavOptions opciones = new NavOptions.Builder()
                        .setPopUpTo(R.id.formularioPersonaFragment, true)
                        .build();
                NavHostFragment.findNavController(this).navigate(R.id.formularioUsuarioFragment, args, opciones);
            } else {
                NavHostFragment.findNavController(this).navigateUp();
            }
        }, e -> {
            b.btnGuardar.setEnabled(true);
            Toast.makeText(requireContext(), R.string.error_generico, Toast.LENGTH_SHORT).show();
        });
    }

    /** Lee el formulario, marca los errores y devuelve la persona o null si algo es inválido. */
    @Nullable
    private Persona leerYValidar() {
        b.tilDni.setError(null);
        b.tilNombre.setError(null);
        b.tilApellidos.setError(null);
        b.tilFecha.setError(null);
        b.tilTelefono.setError(null);
        b.tilCorreo.setError(null);

        Persona p = new Persona();
        p.id = personaId;
        p.esJugador = b.cbJugador.isChecked();
        p.esDelegado = b.cbDelegado.isChecked();
        p.dni = texto(b.etDni.getText());
        p.nombre = texto(b.etNombre.getText());
        p.apellidos = texto(b.etApellidos.getText());
        p.fechaNacimiento = fechaIso;
        p.activo = b.swActivo.isChecked();
        p.posicion = posicionElegida();
        p.telefono = texto(b.etTelefono.getText());
        p.correo = texto(b.etCorreo.getText());
        p.foto = fotoRuta;

        View primerError = null;

        if (!p.esJugador && !p.esDelegado) {
            Toast.makeText(requireContext(), R.string.error_tipo_persona, Toast.LENGTH_SHORT).show();
            primerError = b.cbJugador;
        }
        if (!Validaciones.dniValido(p.dni)) {
            b.tilDni.setError(getString(R.string.error_dni));
            primerError = primero(primerError, b.etDni);
        }
        if (p.nombre.isEmpty()) {
            b.tilNombre.setError(getString(R.string.error_requerido));
            primerError = primero(primerError, b.etNombre);
        }
        if (p.apellidos.isEmpty()) {
            b.tilApellidos.setError(getString(R.string.error_requerido));
            primerError = primero(primerError, b.etApellidos);
        }
        if (fechaIso == null) {
            b.tilFecha.setError(getString(R.string.error_requerido));
            primerError = primero(primerError, b.etFecha);
        } else if (FechaUtils.edad(fechaIso) > 100) {
            b.tilFecha.setError(getString(R.string.error_fecha));
            primerError = primero(primerError, b.etFecha);
        }
        if (p.esJugador && p.posicion == null) {
            Toast.makeText(requireContext(), R.string.error_posicion, Toast.LENGTH_SHORT).show();
            primerError = primero(primerError, b.chipsPosicion);
        }
        if (p.esDelegado) {
            if (!Validaciones.telefonoValido(p.telefono)) {
                b.tilTelefono.setError(getString(R.string.error_telefono));
                primerError = primero(primerError, b.etTelefono);
            }
            if (!p.correo.isEmpty() && !Validaciones.emailValido(p.correo)) {
                b.tilCorreo.setError(getString(R.string.error_email));
                primerError = primero(primerError, b.etCorreo);
            }
        }
        // Menor de edad: el consentimiento del adulto es obligatorio y queda registrado
        boolean menor = fechaIso != null && FechaUtils.edad(fechaIso) < 18;
        p.consentimientoAdulto = menor && b.cbConsentimiento.isChecked();
        if (menor && !b.cbConsentimiento.isChecked()) {
            b.cbConsentimiento.setError(getString(R.string.error_consentimiento));
            primerError = primero(primerError, b.cbConsentimiento);
        } else {
            b.cbConsentimiento.setError(null);
        }

        if (primerError != null) {
            primerError.requestFocus();
            // Desplaza el ScrollView hasta el primer campo con error
            Rect zona = new Rect();
            primerError.getDrawingRect(zona);
            primerError.requestRectangleOnScreen(zona, false);
            return null;
        }
        return p;
    }

    // ------------------------------------------------------------------ utilidades

    @Nullable
    private Posicion posicionElegida() {
        int id = b.chipsPosicion.getCheckedChipId();
        if (id == R.id.posPortero) return Posicion.PORTERO;
        if (id == R.id.posDefensa) return Posicion.DEFENSA;
        if (id == R.id.posMedio) return Posicion.MEDIOCAMPISTA;
        if (id == R.id.posDelantero) return Posicion.DELANTERO;
        return null;
    }

    private static int chipDe(Posicion p) {
        switch (p) {
            case PORTERO: return R.id.posPortero;
            case DEFENSA: return R.id.posDefensa;
            case MEDIOCAMPISTA: return R.id.posMedio;
            default: return R.id.posDelantero;
        }
    }

    private boolean esFotoOriginal(String ruta) {
        return original != null && ruta.equals(original.foto);
    }

    private static View primero(@Nullable View actual, View candidato) {
        return actual != null ? actual : candidato;
    }

    private static String texto(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Si se sale sin guardar, se borra la foto nueva que no llegó a usarse
        boolean rotando = getActivity() != null && getActivity().isChangingConfigurations();
        if (!guardado && !rotando && fotoRuta != null && !esFotoOriginal(fotoRuta)) {
            FotoUtils.eliminar(fotoRuta);
        }
    }
}
