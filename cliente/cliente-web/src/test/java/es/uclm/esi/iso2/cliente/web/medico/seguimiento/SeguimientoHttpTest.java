package es.uclm.esi.iso2.cliente.web.medico.seguimiento;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.medico.seguimiento.FabricaPrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;

/**
 * Tests de la atención de peticiones HTTP del CU12, con el HttpExchange falso común y el servicio real de la
 * fábrica con un reloj fijo (27/11/2026).
 */
@DisplayName("CU12 cliente - Atención de peticiones HTTP de seguimiento")
class SeguimientoHttpTest {

    private static final Clock RELOJ = Clock.fixed(
            LocalDateTime.of(2026, 11, 27, 10, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private final SeguimientoControlador controlador = new SeguimientoControlador(
            FabricaPrescripcionSeguimiento.crearConDatosDeEjemplo(new PrescripcionSeguimientoRepositoryEnMemoria(),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), FabricaPrescripcionSeguimiento.registroDeEjemplo(),
                    RELOJ));

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        SeguimientoHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET sin paciente devuelve los formularios en HTML con código 200, sin listado")
    void getSinPaciente() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender(IntercambioFalso.get("/seguimiento"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", intercambio.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(intercambio.html().contains("<form method=\"post\" action=\"/seguimiento\">")),
                () -> assertTrue(intercambio.html().contains("RX-TORAX")),
                () -> assertFalse(intercambio.html().contains("<table>")));
    }

    @Test
    @DisplayName("GET con paciente muestra sus prescripciones y deja el paciente puesto en el formulario")
    void getConPaciente() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/seguimiento?idMedico=MED-1&idPaciente=PAC-1")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>" + FabricaPrescripcionSeguimiento.PRESCRIPCION_EJEMPLO + "</td>")),
                () -> assertTrue(html.contains("<td>27/12/2026, 27/06/2027, 27/12/2027</td>")),
                () -> assertTrue(html.contains("value=\"PAC-1\"")));
    }

    @Test
    @DisplayName("ERR: GET de un paciente de otro médico muestra el error de permisos")
    void getPacienteAjeno() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.get("/seguimiento?idMedico=MED-1&idPaciente=PAC-2")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("POST válido registra la prescripción y muestra la confirmación")
    void postValido() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/seguimiento",
                "idMedico=MED-1&idPaciente=PAC-3&codigoTipoPrueba=MAMO&motivo=CRIBADO&observaciones="
                        + "&intervalo=12&unidad=MESES&numeroRevisiones=&fechaInicio=2026-12-01")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Prescripción de seguimiento registrada")),
                () -> assertTrue(html.contains("ACTIVA")),
                () -> assertTrue(html.contains("Cada 12 meses, sin fin fijado")),
                () -> assertTrue(html.contains("01/12/2026, 01/12/2027, 01/12/2028")));
    }

    @Test
    @DisplayName("ERR: POST con fecha pasada vuelve al formulario con el error y los datos escritos")
    void postNoValidoConservaDatos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/seguimiento",
                "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=RX-TORAX&motivo=OTRO&observaciones=Control+anual"
                        + "&intervalo=2&unidad=SEMANAS&numeroRevisiones=3&fechaInicio=2026-11-01")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Revise los datos")),
                () -> assertTrue(html.contains("value=\"PAC-1\"")),
                () -> assertTrue(html.contains("value=\"OTRO\" selected")),
                () -> assertTrue(html.contains(">Control anual</textarea>")),
                () -> assertTrue(html.contains("value=\"SEMANAS\" checked")),
                () -> assertTrue(html.contains("value=\"2026-11-01\"")));
    }

    @Test
    @DisplayName("ERR: POST de un usuario que no es médico se rechaza por permisos")
    void postNoMedico() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/seguimiento",
                "idMedico=ADMVO-1&idPaciente=PAC-1&codigoTipoPrueba=RX-TORAX&motivo=CRIBADO"
                        + "&intervalo=1&unidad=MESES&fechaInicio=2026-12-01")).html();
        // Comprobar
        assertTrue(html.contains("Sin permisos"));
    }
}
