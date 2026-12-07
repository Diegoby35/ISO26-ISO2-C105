package es.uclm.esi.iso2.cliente.web.paciente.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.citas.FabricaConsultaCitasPaciente;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU01, con el {@code HttpExchange} falso común y el servicio real de
 * la fábrica con una fecha fija (7/12/2026).
 */
@DisplayName("CU01 cliente - Atención de peticiones HTTP de las citas del paciente")
class CitasPacienteHttpTest {

    private static final Clock RELOJ =
            Clock.fixed(LocalDate.of(2026, 12, 7).atTime(10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final CitasPacienteControlador controlador = new CitasPacienteControlador(
            FabricaConsultaCitasPaciente.crearConDatosDeEjemplo(new CitaRepositoryEnMemoria(),
                    new SolicitudRepositoryEnMemoria(), FabricaConsultaCitasPaciente.registroPacientesDeEjemplo(),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ));

    private String html(IntercambioFalso intercambio) throws IOException {
        CitasPacienteHttp.atender(intercambio, controlador);
        assertEquals(200, intercambio.getResponseCode());
        return intercambio.html();
    }

    @Test
    @DisplayName("GET sin paciente muestra el acceso, sin ninguna cita")
    void acceso() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/mis-citas"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ver mis citas")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("GET con el paciente muestra sus citas en los tres bloques, con fecha, hora, lugar, tipo y estado")
    void citas() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/mis-citas?idPaciente=PAC-3"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Próximas citas (2)")),
                () -> assertTrue(html.contains("Citas realizadas (1)")),
                () -> assertTrue(html.contains("Otras citas (canceladas o pasadas sin realizar) (2)")),
                () -> assertTrue(html.contains("<td>10/12/2026</td><td>12:15</td><td>Consulta del médico MED-1</td>"
                        + "<td>Consulta médica</td><td>Programada</td>")),
                () -> assertTrue(html.contains("<td>Radiografía de tórax</td><td>Realizada</td>")),
                () -> assertFalse(html.contains("13:00")));
    }

    @Test
    @DisplayName("GET con filtros solo muestra las citas que los cumplen y deja los filtros rellenos")
    void conFiltros() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/mis-citas?idPaciente=PAC-3&tipo=PRUEBA_DIAGNOSTICA&estado=REPROGRAMADA"
                + "&desde=2026-12-01&hasta=2026-12-31"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Próximas citas (1)")),
                () -> assertTrue(html.contains("Ecografía abdominal")),
                () -> assertTrue(html.contains("Citas realizadas (0)")),
                () -> assertTrue(html.contains("<option value=\"REPROGRAMADA\" selected>")),
                () -> assertTrue(html.contains("name=\"desde\" type=\"date\" value=\"2026-12-01\"")));
    }

    @Test
    @DisplayName("ERR: con las fechas al revés muestra el error y los filtros, sin citas")
    void fechasAlReves() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/mis-citas?idPaciente=PAC-3&desde=2026-12-31&hasta=2026-12-01"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los filtros")),
                () -> assertTrue(html.contains("name=\"desde\"")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("ERR: un usuario que no es paciente ve el error de permisos y el enlace al acceso")
    void sinPermisos() throws IOException {
        // Ejecutar
        String html = html(IntercambioFalso.get("/mis-citas?idPaciente=MED-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertTrue(html.contains("Volver al acceso")),
                () -> assertFalse(html.contains("name=\"desde\"")));
    }
}
