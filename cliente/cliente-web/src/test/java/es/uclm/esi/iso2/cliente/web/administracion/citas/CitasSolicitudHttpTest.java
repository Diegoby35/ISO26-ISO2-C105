package es.uclm.esi.iso2.cliente.web.administracion.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;

/**
 * Tests del campo "Solicitud de prueba" del formulario del CU25 (D-26, que cierra el pendiente de la D-20):
 * la solicitud escrita llega a la cita, y un campo vacío o ausente se guarda sin solicitud. Usan el
 * servicio real de la fábrica con un repositorio compartido para leer la cita guardada.
 */
@DisplayName("CU25 cliente - Solicitud de prueba al programar una cita")
class CitasSolicitudHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 11, 16).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final String PROGRAMAR = "idAdministrativo=ADMVO-1&idPaciente=PAC-2&tipoCita=PRUEBA_DIAGNOSTICA"
            + "&idDoctor=&idSalaOEquipo=SALA-RX-9&fechaHora=2026-11-20T11%3A00";

    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final CitasControlador controlador = new CitasControlador(
            FabricaGestionCitasAdmin.crearConDatosDeEjemplo(citas, RELOJ));

    private String atender(IntercambioFalso intercambio) throws IOException {
        CitasHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    private Cita citaProgramada() {
        return citas.buscarPorSalaOEquipo("SALA-RX-9").get(0);
    }

    @Test
    @DisplayName("El panel ofrece el campo de la solicitud de prueba")
    void campoEnElFormulario() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/citas?idAdministrativo=ADMVO-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("name=\"idSolicitud\"")),
                () -> assertTrue(html.contains("Solicitud de prueba (opcional)")));
    }

    @Test
    @DisplayName("La solicitud escrita en el formulario se guarda en la cita programada")
    void solicitudGuardada() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/citas/programar", PROGRAMAR + "&idSolicitud=SOL-EJ-5"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Cita programada correctamente")),
                () -> assertEquals("SOL-EJ-5", citaProgramada().getIdSolicitud()));
    }

    @ParameterizedTest(name = "idSolicitud=[{0}]: la cita queda sin solicitud")
    @ValueSource(strings = {"", "%20%20"})
    @DisplayName("(ERR) Una solicitud vacía o en blanco se envía como null y la cita queda sin solicitud")
    void solicitudVacia(String valor) throws IOException {
        // Ejecutar
        atender(IntercambioFalso.post("/citas/programar", PROGRAMAR + "&idSolicitud=" + valor));
        // Comprobar
        assertNull(citaProgramada().getIdSolicitud());
    }

    @Test
    @DisplayName("Sin el campo en la petición (formularios antiguos), la cita se programa sin solicitud")
    void sinCampo() throws IOException {
        // Ejecutar
        atender(IntercambioFalso.post("/citas/programar", PROGRAMAR));
        // Comprobar
        assertNull(citaProgramada().getIdSolicitud());
    }
}
