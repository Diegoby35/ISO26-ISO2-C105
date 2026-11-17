package es.uclm.esi.iso2.servidor.agenda;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/** Tests del repositorio de agendas en memoria (CU16, D-14; lo usará también el CU17, D-16). */
@DisplayName("CU16 - Repositorio de agendas en memoria")
class AgendaRepositoryEnMemoriaTest {

    private AgendaRepositoryEnMemoria repositorio;

    private static AgendaRealizacion agenda(String id, int dia, int hora) {
        return new AgendaRealizacion(id, "SALA-1", Modalidad.ECOGRAFIA, "MED-1",
                LocalDate.of(2026, 11, dia), LocalTime.of(hora, 0), LocalTime.of(hora + 1, 0), 20);
    }

    @BeforeEach
    void setUp() {
        repositorio = new AgendaRepositoryEnMemoria();
    }

    @Test
    @DisplayName("CE: guarda, busca por id y sustituye la agenda con el mismo id")
    void guardarYBuscar() {
        // Preparar
        repositorio.guardar(agenda("AG-1", 20, 9));
        // Ejecutar
        repositorio.guardar(agenda("AG-1", 21, 9));
        // Comprobar
        assertAll(
                () -> assertEquals(1, repositorio.obtenerTodas().size()),
                () -> assertEquals(LocalDate.of(2026, 11, 21), repositorio.buscarPorId(" AG-1 ").orElseThrow().getFecha()));
    }

    @Test
    @DisplayName("ERR: buscar un id inexistente, nulo o vacío no encuentra nada")
    void buscarIdsNoValidos() {
        // Comprobar
        assertAll(
                () -> assertTrue(repositorio.buscarPorId("AG-99").isEmpty()),
                () -> assertTrue(repositorio.buscarPorId(null).isEmpty()),
                () -> assertTrue(repositorio.buscarPorId(" ").isEmpty()));
    }

    @Test
    @DisplayName("ERR: no admite guardar una agenda nula")
    void noGuardaNulos() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> repositorio.guardar(null));
    }

    @Test
    @DisplayName("Lista las agendas no realizadas ordenadas por fecha y hora; las realizadas se conservan")
    void noRealizadasOrdenadas() {
        // Preparar
        AgendaRealizacion tarde = agenda("AG-T", 20, 16);
        AgendaRealizacion manana = agenda("AG-M", 20, 9);
        AgendaRealizacion otroDia = agenda("AG-D", 19, 12);
        AgendaRealizacion realizada = agenda("AG-R", 18, 9);
        realizada.marcarRealizada();
        List.of(tarde, manana, otroDia, realizada).forEach(repositorio::guardar);
        // Ejecutar
        List<AgendaRealizacion> noRealizadas = repositorio.buscarNoRealizadas();
        // Comprobar
        assertAll(
                () -> assertEquals(List.of(otroDia, manana, tarde), noRealizadas),
                () -> assertEquals(List.of(realizada, otroDia, manana, tarde), repositorio.obtenerTodas()));
    }
}
