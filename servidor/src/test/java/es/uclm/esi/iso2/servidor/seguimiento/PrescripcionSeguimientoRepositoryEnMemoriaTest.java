package es.uclm.esi.iso2.servidor.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests del repositorio en memoria de prescripciones de seguimiento (CU12, D-28). */
@DisplayName("CU12 - Repositorio de prescripciones de seguimiento en memoria")
class PrescripcionSeguimientoRepositoryEnMemoriaTest {

    private final PrescripcionSeguimientoRepositoryEnMemoria repositorio = new PrescripcionSeguimientoRepositoryEnMemoria();

    private static PrescripcionSeguimiento prescripcion(String id, String paciente, EstadoPrescripcion estado) {
        return new PrescripcionSeguimiento(id, paciente, "MED-1", "RX-TORAX", MotivoSeguimiento.CRIBADO, "",
                new Periodicidad(1, UnidadPeriodicidad.MESES, null), LocalDate.of(2026, 12, 1),
                LocalDateTime.of(2026, 11, 27, 10, 0), estado);
    }

    @Test
    @DisplayName("Guarda y busca por identificador, paciente y estado activo")
    void guardarYBuscar() {
        // Preparar
        PrescripcionSeguimiento activa = prescripcion("PSG-1", "PAC-1", EstadoPrescripcion.ACTIVA);
        PrescripcionSeguimiento finalizada = prescripcion("PSG-2", "PAC-1", EstadoPrescripcion.FINALIZADA);
        PrescripcionSeguimiento deOtro = prescripcion("PSG-3", "PAC-2", EstadoPrescripcion.ACTIVA);
        // Ejecutar
        repositorio.guardar(activa);
        repositorio.guardar(finalizada);
        repositorio.guardar(deOtro);
        // Comprobar
        assertAll(
                () -> assertEquals(activa, repositorio.buscarPorId("PSG-1").orElseThrow()),
                () -> assertEquals(2, repositorio.buscarPorPaciente("PAC-1").size()),
                () -> assertEquals(List.of(deOtro), repositorio.buscarPorPaciente("PAC-2")),
                () -> assertEquals(2, repositorio.buscarActivas().size()),
                () -> assertTrue(repositorio.buscarActivas().stream().allMatch(p -> p.estado() == EstadoPrescripcion.ACTIVA)));
    }

    @Test
    @DisplayName("ERR: buscar un id nulo o inexistente no encuentra nada")
    void buscarInexistente() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(repositorio.buscarPorId(null).isEmpty()),
                () -> assertTrue(repositorio.buscarPorId("PSG-99").isEmpty()),
                () -> assertTrue(repositorio.buscarPorPaciente("PAC-99").isEmpty()));
    }

    @Test
    @DisplayName("Guardar con el mismo id sustituye la prescripción, nunca la duplica")
    void sustituye() {
        // Preparar
        repositorio.guardar(prescripcion("PSG-1", "PAC-1", EstadoPrescripcion.ACTIVA));
        // Ejecutar
        repositorio.guardar(prescripcion("PSG-1", "PAC-1", EstadoPrescripcion.FINALIZADA));
        // Comprobar
        assertAll(
                () -> assertEquals(1, repositorio.buscarPorPaciente("PAC-1").size()),
                () -> assertTrue(repositorio.buscarActivas().isEmpty()));
    }
}
