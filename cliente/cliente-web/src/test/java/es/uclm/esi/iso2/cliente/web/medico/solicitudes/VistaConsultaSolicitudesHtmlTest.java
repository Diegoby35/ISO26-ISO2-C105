package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.solicitudes.RespuestaGestionSolicitudes.TipoError;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;

@DisplayName("CU15 cliente - Vista de consulta de solicitudes")
class VistaConsultaSolicitudesHtmlTest {

    private static final FormularioConsultaSolicitudes FORMULARIO =
            new FormularioConsultaSolicitudes("MED-1", "PAC-1", "2026-11-10", "2026-11-20", "CITADA");

    @Test
    @DisplayName("sin resultado muestra el formulario con sus filtros conservados")
    void formulario() {
        String html = VistaConsultaSolicitudesHtml.consulta(FORMULARIO, null);

        assertTrue(html.contains("action=\"/consulta-solicitudes\""));
        assertTrue(html.contains("value=\"PAC-1\""));
        assertTrue(html.contains("value=\"2026-11-10\""));
        assertTrue(html.contains("<option value=\"CITADA\" selected>CITADA</option>"));
        assertFalse(html.contains("<table>"));
    }

    @Test
    @DisplayName("muestra solicitudes desde el modelo compartido y escapa los valores externos")
    void listadoEscapado() {
        SolicitudPruebaDiagnostica solicitud = new SolicitudPruebaDiagnostica(
                "SOL-1", "<PAC-1>", "MED-1", "RX<&", "No se presenta", "Justificación", Prioridad.ORDINARIA,
                LocalDateTime.of(2026, 11, 17, 9, 30), EstadoSolicitud.PENDIENTE);
        String html = VistaConsultaSolicitudesHtml.consulta(FORMULARIO,
                RespuestaConsultaSolicitudes.correcta(List.of(solicitud)));

        assertTrue(html.contains("<td>SOL-1</td><td>17/11/2026 09:30</td><td>&lt;PAC-1&gt;</td><td>RX&lt;&amp;</td>"));
        assertFalse(html.contains("<PAC-1>"));
    }

    @Test
    @DisplayName("muestra resultados vacíos y errores de permisos")
    void vacioYError() {
        String vacio = VistaConsultaSolicitudesHtml.consulta(FORMULARIO,
                RespuestaConsultaSolicitudes.correcta(List.of()));
        String error = VistaConsultaSolicitudesHtml.consulta(FORMULARIO,
                RespuestaConsultaSolicitudes.error(TipoError.PERMISOS, "No autorizado"));

        assertTrue(vacio.contains(VistaConsultaSolicitudesHtml.SIN_SOLICITUDES));
        assertTrue(error.contains("<strong>Sin permisos:</strong> No autorizado"));
    }
}
