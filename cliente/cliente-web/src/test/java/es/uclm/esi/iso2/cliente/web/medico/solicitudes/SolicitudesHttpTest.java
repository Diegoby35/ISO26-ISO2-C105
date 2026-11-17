package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.comun.IntercambioFalso;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;

/**
 * Tests de la atención de peticiones HTTP del CU11. Las peticiones se simulan con el HttpExchange falso
 * común; el servicio es el de la fábrica con datos de ejemplo.
 */
@DisplayName("CU11 cliente - Atención de peticiones HTTP de solicitudes")
class SolicitudesHttpTest {

    private final SolicitudPruebaControlador controlador =
            new SolicitudPruebaControlador(FabricaSolicitudPruebas.crearConDatosDeEjemplo());

    private IntercambioFalso atender(IntercambioFalso intercambio) throws IOException {
        SolicitudesHttp.atender(intercambio, controlador);
        return intercambio;
    }

    @Test
    @DisplayName("GET devuelve el formulario en HTML con código 200 y el catálogo")
    void getDevuelveFormulario() throws IOException {
        // Ejecutar
        IntercambioFalso intercambio = atender(IntercambioFalso.get("/solicitudes"));
        // Comprobar
        assertAll(
                () -> assertEquals(200, intercambio.getResponseCode()),
                () -> assertEquals("text/html; charset=utf-8", intercambio.getResponseHeaders().getFirst("Content-Type")),
                () -> assertTrue(intercambio.html().contains("<form method=\"post\" action=\"/solicitudes\">")),
                () -> assertTrue(intercambio.html().contains("RX-TORAX")));
    }

    @Test
    @DisplayName("POST con datos válidos registra la solicitud y muestra la confirmación")
    void postValidoConfirma() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/solicitudes",
                "idMedico=MED-1&idPaciente=PAC-1&codigoTipoPrueba=RX-TORAX"
                        + "&indicacionClinica=Tos&justificacion=Descartar+neumon%C3%ADa&prioridad=URGENTE")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Solicitud registrada")),
                () -> assertTrue(html.contains("PENDIENTE")));
    }

    @Test
    @DisplayName("ERR: POST de un paciente de otro médico vuelve al formulario con el error y los datos escritos")
    void postSinPermisosConservaDatos() throws IOException {
        // Ejecutar
        String html = atender(IntercambioFalso.post("/solicitudes",
                "idMedico=MED-1&idPaciente=PAC-2&codigoTipoPrueba=RX-TORAX"
                        + "&indicacionClinica=Tos+persistente&justificacion=Control&prioridad=ORDINARIA")).html();
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Sin permisos")),
                () -> assertTrue(html.contains("<form")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("value=\"PAC-2\"")),
                () -> assertTrue(html.contains("value=\"RX-TORAX\" selected")),
                () -> assertTrue(html.contains(">Tos persistente</textarea>")),
                () -> assertTrue(html.contains("value=\"ORDINARIA\" checked")));
    }
}
