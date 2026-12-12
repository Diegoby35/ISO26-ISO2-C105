package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.huecos.RespuestaHuecosAgenda.TipoError;
import es.uclm.esi.iso2.servidor.administracion.huecos.EntradaEsperandoHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.HuecoDisponible;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoHuecosAgenda;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

@DisplayName("CU30 cliente - Vista HTML de gestión de huecos")
class VistaHuecosAgendaHtmlTest {

    @Test
    @DisplayName("Acceso inicial muestra formulario GET /huecos")
    void acceso() {
        String html = VistaHuecosAgendaHtml.acceso();

        assertAll(
                () -> assertTrue(html.contains("action=\"/huecos\"")),
                () -> assertTrue(html.contains("Consultar huecos disponibles")));
    }

    @Test
    @DisplayName("Listado muestra huecos, sugerencias compatibles, formulario de asignación y escapa XSS")
    void listadoYSeguridad() {
        EntradaEsperandoHueco entrada = new EntradaEsperandoHueco("LE-1", "PAC-1", "SOL-1", "RX-TORAX",
                Modalidad.RADIOGRAFIA, Prioridad.URGENTE, LocalDateTime.of(2026, 12, 10, 10, 0), "<img src=x>");
        HuecoDisponible cancelado = new HuecoDisponible("AG-1", "<script>alert(1)</script>",
                Modalidad.RADIOGRAFIA, LocalDate.of(2026, 12, 11), LocalTime.of(9, 0), 30, true, List.of(entrada));
        HuecoDisponible sinSugerencias = new HuecoDisponible("AG-2", "SALA-RM",
                Modalidad.RESONANCIA, LocalDate.of(2026, 12, 11), LocalTime.of(10, 0), 30, false, List.of());
        RespuestaHuecosAgenda resp = RespuestaHuecosAgenda.conConsulta(
                new ResultadoHuecosAgenda(List.of(cancelado, sinSugerencias), List.of(entrada)));

        String html = VistaHuecosAgendaHtml.listado("ADMVO-1", "RADIOGRAFIA", resp, "Hueco asignado", null);

        assertAll(
                () -> assertFalse(html.contains("<script>alert(1)</script>")),
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                () -> assertTrue(html.contains("&lt;img src=x&gt;")),
                () -> assertTrue(html.contains("Liberado por cancelación")),
                () -> assertTrue(html.contains("Sin solicitudes compatibles en lista de espera")),
                () -> assertTrue(html.contains("action=\"/huecos/asignar\"")),
                () -> assertTrue(html.contains("Hueco asignado")));
    }

    @Test
    @DisplayName("Listado vacío o con error muestra mensajes claros")
    void vacioYError() {
        String vacio = VistaHuecosAgendaHtml.listado("ADMVO-1", null,
                RespuestaHuecosAgenda.conConsulta(new ResultadoHuecosAgenda(List.of(), List.of())),
                null, RespuestaHuecosAgenda.error(TipoError.CONFLICTO, "Hueco ocupado"));
        String errPerm = VistaHuecosAgendaHtml.listado("MED-1", null,
                RespuestaHuecosAgenda.error(TipoError.PERMISOS, "Acceso denegado"), null, null);

        assertAll(
                () -> assertTrue(vacio.contains("No hay huecos libres disponibles")),
                () -> assertTrue(vacio.contains("No se puede realizar la operación")),
                () -> assertTrue(vacio.contains("Hueco ocupado")),
                () -> assertTrue(errPerm.contains("Sin permisos")),
                () -> assertTrue(errPerm.contains("Acceso denegado")));
    }
}
