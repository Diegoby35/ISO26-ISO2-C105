package es.uclm.esi.iso2.servidor.realizacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Tests del repositorio en memoria de realizaciones (D-20). */
@DisplayName("Realizaciones - Repositorio en memoria")
class RealizacionRepositoryEnMemoriaTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 19, 10, 0);

    private final RealizacionRepositoryEnMemoria repositorio = new RealizacionRepositoryEnMemoria();

    @Test
    @DisplayName("Guarda y busca por cita; guardar otra de la misma cita la sustituye")
    void guardarYBuscar() {
        // Preparar
        RegistroRealizacion primera = new RegistroRealizacion("CITA-1", "SOL-1", "MED-1", FECHA, null, true, true);
        RegistroRealizacion segunda = new RegistroRealizacion("CITA-1", "SOL-1", "MED-2", FECHA, "x", true, true);
        // Ejecutar
        repositorio.guardar(primera);
        repositorio.guardar(segunda);
        // Comprobar
        assertAll(
                () -> assertEquals(segunda, repositorio.buscarPorCita("CITA-1").orElseThrow()),
                () -> assertTrue(repositorio.buscarPorCita("CITA-2").isEmpty()),
                () -> assertTrue(repositorio.buscarPorCita(null).isEmpty()));
    }

    @Test
    @DisplayName("ERR: no se guarda una realización nula ni sin cita o sin fecha")
    void datosObligatorios() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> repositorio.guardar(null)),
                () -> assertThrows(NullPointerException.class,
                        () -> new RegistroRealizacion(null, "SOL-1", "MED-1", FECHA, null, false, false)),
                () -> assertThrows(NullPointerException.class,
                        () -> new RegistroRealizacion("CITA-1", "SOL-1", "MED-1", null, null, false, false)));
    }
}
