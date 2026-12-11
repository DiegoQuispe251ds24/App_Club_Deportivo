package com.club.deportivo.model;

import com.club.deportivo.util.FechaUtils;

/**
 * Fila de la tabla persona. Una persona puede ser jugador, delegado o ambos.
 */
public class Persona {
    public long id;
    public String dni;
    public String nombre;
    public String apellidos;
    /** Fecha en formato ISO yyyy-MM-dd. */
    public String fechaNacimiento;
    public boolean activo = true;
    public boolean esJugador;
    public boolean esDelegado;
    public Posicion posicion;
    /** Ruta absoluta del archivo de foto en el almacenamiento interno (puede ser null). */
    public String foto;
    public String telefono;
    public String correo;
    public boolean consentimientoAdulto;
    public String fechaRegistro;

    /** Dato calculado con LEFT JOIN: la persona tiene un usuario vinculado. */
    public boolean tieneAcceso;

    public String nombreCompleto() {
        return nombre + " " + apellidos;
    }

    /** "Apellidos, Nombre" para listas ordenadas por apellido. */
    public String nombreLista() {
        return apellidos + ", " + nombre;
    }

    public int edad() {
        return FechaUtils.edad(fechaNacimiento);
    }

    public boolean esMenorDeEdad() {
        return fechaNacimiento != null && edad() < 18;
    }
}
