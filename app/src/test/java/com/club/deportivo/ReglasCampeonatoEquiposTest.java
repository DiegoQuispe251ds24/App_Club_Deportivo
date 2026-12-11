package com.club.deportivo;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.club.deportivo.model.EstadoCampeonato;
import com.club.deportivo.model.EstadoEquipo;
import com.club.deportivo.util.ReglasCampeonatoEquipos;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorInscripcion;
import com.club.deportivo.util.ReglasCampeonatoEquipos.ErrorPlantilla;

import org.junit.Test;

/** Pruebas de las reglas del módulo Campeonato y Equipos (sin Android). */
public class ReglasCampeonatoEquiposTest {

    @Test
    public void nombreDeEquipoDebeTenerEntre3Y60Caracteres() {
        assertFalse(ReglasCampeonatoEquipos.nombreEquipoValido(null));
        assertFalse(ReglasCampeonatoEquipos.nombreEquipoValido("AB"));
        assertFalse(ReglasCampeonatoEquipos.nombreEquipoValido("   "));
        assertTrue(ReglasCampeonatoEquipos.nombreEquipoValido("ABC"));
        assertTrue(ReglasCampeonatoEquipos.nombreEquipoValido("  Unión Miraflores  "));
        assertFalse(ReglasCampeonatoEquipos.nombreEquipoValido(repetir('x', 61)));
        assertTrue(ReglasCampeonatoEquipos.nombreEquipoValido(repetir('x', 60)));
    }

    @Test
    public void nombresIgualesIgnoraMayusculasYTildes() {
        assertTrue(ReglasCampeonatoEquipos.nombresIguales("Unión Miraflores", "UNIÓN MIRAFLORES"));
        assertTrue(ReglasCampeonatoEquipos.nombresIguales("  Los Andes ", "los andes"));
        assertFalse(ReglasCampeonatoEquipos.nombresIguales("Unión", "Union"));
        assertFalse(ReglasCampeonatoEquipos.nombresIguales("Los Andes", "Los Andes FC"));
    }

    @Test
    public void fechasDebenSerValidasYFinNoAnteriorAInicio() {
        assertTrue(ReglasCampeonatoEquipos.fechasValidas("2026-03-01", "2026-06-30"));
        assertTrue(ReglasCampeonatoEquipos.fechasValidas("2026-03-01", "2026-03-01"));
        assertFalse(ReglasCampeonatoEquipos.fechasValidas("2026-06-30", "2026-03-01"));
        assertFalse(ReglasCampeonatoEquipos.fechasValidas("01/03/2026", "2026-06-30"));
        assertFalse(ReglasCampeonatoEquipos.fechasValidas("2026-02-30", "2026-06-30"));
        assertNull(ReglasCampeonatoEquipos.parseFecha(""));
    }

    @Test
    public void anioYPuntosRespetanLasReglas() {
        assertTrue(ReglasCampeonatoEquipos.anioValido(2026));
        assertFalse(ReglasCampeonatoEquipos.anioValido(1999));
        assertTrue(ReglasCampeonatoEquipos.puntosValidos(3, 1));
        assertTrue(ReglasCampeonatoEquipos.puntosValidos(3, 3));
        assertFalse(ReglasCampeonatoEquipos.puntosValidos(1, 3));
        assertFalse(ReglasCampeonatoEquipos.puntosValidos(-1, 0));
    }

    @Test
    public void inscripcionValidaSoloSiTodoCumple() {
        assertEquals(ErrorInscripcion.NINGUNO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, false));
        assertEquals(ErrorInscripcion.NINGUNO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.PLANIFICADO, EstadoEquipo.ACTIVO, true, false));
    }

    @Test
    public void noSePuedeInscribirDosVeces() {
        assertEquals(ErrorInscripcion.YA_INSCRITO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, true));
    }

    @Test
    public void campeonatoFinalizadoNoAceptaInscripciones() {
        assertEquals(ErrorInscripcion.CAMPEONATO_FINALIZADO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.FINALIZADO, EstadoEquipo.ACTIVO, true, false));
        assertFalse(ReglasCampeonatoEquipos.permiteCambiarInscripciones(EstadoCampeonato.FINALIZADO));
    }

    @Test
    public void equipoInactivoNoSeInscribe() {
        assertEquals(ErrorInscripcion.EQUIPO_INACTIVO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.INACTIVO, true, false));
    }

    @Test
    public void delegadoNoValidoBloqueaLaInscripcion() {
        assertEquals(ErrorInscripcion.DELEGADO_NO_VALIDO, ReglasCampeonatoEquipos.validarInscripcion(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, false, false));
    }

    @Test
    public void datosFaltantesDanNoEncontrado() {
        assertEquals(ErrorInscripcion.NO_ENCONTRADO, ReglasCampeonatoEquipos.validarInscripcion(
                null, EstadoEquipo.ACTIVO, true, false));
    }

    @Test
    public void plantillaAceptaJugadorValidoEnEquipoInscrito() {
        assertEquals(ErrorPlantilla.NINGUNO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, true, false, 10, false));
        assertEquals(ErrorPlantilla.NINGUNO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.PLANIFICADO, EstadoEquipo.ACTIVO, true, true, false, null, false));
    }

    @Test
    public void plantillaRechazaCampeonatoFinalizado() {
        assertEquals(ErrorPlantilla.CAMPEONATO_FINALIZADO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.FINALIZADO, EstadoEquipo.ACTIVO, true, true, false, null, false));
    }

    @Test
    public void plantillaRequiereEquipoInscritoYActivo() {
        assertEquals(ErrorPlantilla.EQUIPO_NO_INSCRITO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, false, true, false, null, false));
        assertEquals(ErrorPlantilla.EQUIPO_INACTIVO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.INACTIVO, true, true, false, null, false));
    }

    @Test
    public void plantillaRechazaJugadorInvalidoOYaUsadoEnElCampeonato() {
        assertEquals(ErrorPlantilla.JUGADOR_NO_VALIDO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, false, false, null, false));
        assertEquals(ErrorPlantilla.YA_EN_OTRO_EQUIPO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, true, true, null, false));
    }

    @Test
    public void dorsalDebeEstarEntre1Y99YNoRepetirse() {
        assertTrue(ReglasCampeonatoEquipos.dorsalValido(null));
        assertTrue(ReglasCampeonatoEquipos.dorsalValido(1));
        assertTrue(ReglasCampeonatoEquipos.dorsalValido(99));
        assertFalse(ReglasCampeonatoEquipos.dorsalValido(0));
        assertFalse(ReglasCampeonatoEquipos.dorsalValido(100));
        assertEquals(ErrorPlantilla.DORSAL_NO_VALIDO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, true, false, 100, false));
        assertEquals(ErrorPlantilla.DORSAL_OCUPADO, ReglasCampeonatoEquipos.validarPlantilla(
                EstadoCampeonato.EN_CURSO, EstadoEquipo.ACTIVO, true, true, false, 7, true));
    }

    private static String repetir(char c, int veces) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < veces; i++) sb.append(c);
        return sb.toString();
    }
}
