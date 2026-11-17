package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.agendas.RespuestaAgenda.TipoError;
import es.uclm.esi.iso2.servidor.agenda.EstadoHueco;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.agendas.HuecoAgenda;
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoAgenda;

/** Tests de la vista HTML del CU16. */
@DisplayName("CU16 cliente - Vista HTML de agendas")
class VistaAgendasHtmlTest {

    private static ResultadoAgenda agenda(boolean gestionable) {
        return new ResultadoAgenda("AG-1", "SALA<1>", Modalidad.RADIOGRAFIA, "MED-1", LocalDate.of(2026, 11, 17),
                List.of(new HuecoAgenda(LocalTime.of(9, 0), LocalTime.of(9, 15), EstadoHueco.LIBRE, ""),
                        new HuecoAgenda(LocalTime.of(9, 15), LocalTime.of(9, 30), EstadoHueco.BLOQUEADO,
                                "<script>alert(1)</script>"),
                        new HuecoAgenda(LocalTime.of(9, 30), LocalTime.of(9, 45), EstadoHueco.OCUPADO, "")),
                gestionable);
    }

    @Test
    @DisplayName("El formulario para abrir una agenda conserva y escapa lo introducido")
    void abrirAgenda() {
        // Ejecutar
        String html = VistaAgendasHtml.abrirAgenda("MED-1", "\"AG\"");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/agendas\">")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("value=\"&quot;AG&quot;\"")));
    }

    @Test
    @DisplayName("El responsable ve botones para bloquear huecos libres y desbloquear bloqueados")
    void detalleGestionable() {
        // Preparar
        RespuestaAgenda respuesta = RespuestaAgenda.correcta(agenda(true));
        // Ejecutar
        String html = VistaAgendasHtml.detalle("MED-1", respuesta, "AG-1");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("action=\"/agendas/bloquear\"")),
                () -> assertTrue(html.contains("action=\"/agendas/desbloquear\"")),
                () -> assertTrue(html.contains("Huecos libres: 1 / 3")),
                () -> assertTrue(html.contains(
                        "<tr class=\"ocupado\"><td>09:30 - 09:45</td><td>OCUPADO</td><td></td><td></td></tr>")),
                () -> assertTrue(html.contains("SALA&lt;1&gt;")),
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertFalse(html.contains("<script>")),
                () -> assertFalse(html.contains("Solo puede consultar")));
    }

    @Test
    @DisplayName("Quien no es responsable solo puede consultar: no hay botones")
    void detalleSoloConsulta() {
        // Preparar
        RespuestaAgenda respuesta = RespuestaAgenda.correcta(agenda(false));
        // Ejecutar
        String html = VistaAgendasHtml.detalle("MED-2", respuesta, "AG-1");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Solo puede consultar")),
                () -> assertFalse(html.contains("<form")));
    }

    @Test
    @DisplayName("Un error se muestra con su título y enlaces para volver")
    void detalleConError() {
        // Ejecutar
        String permisos = VistaAgendasHtml.detalle("ADM-1", RespuestaAgenda.error(TipoError.PERMISOS, "No"), "AG-1");
        String validacion = VistaAgendasHtml.detalle("MED-1", RespuestaAgenda.error(TipoError.VALIDACION, "Falta"), "AG-1");
        String conflicto = VistaAgendasHtml.detalle("MED-1", RespuestaAgenda.error(TipoError.CONFLICTO, "Ocupado"), "AG-1");
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> No")),
                () -> assertTrue(validacion.contains("Revise los datos")),
                () -> assertTrue(validacion.contains("Volver a la agenda")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("El enlace a una agenda (el que usará el CU17) codifica los parámetros")
    void enlaceAgenda() {
        // Ejecutar
        String enlace = VistaAgendasHtml.enlaceAgenda("MED 1", "AG-1");
        // Comprobar
        assertEquals("/agendas?idMedico=MED+1&amp;idAgenda=AG-1", enlace);
    }

    @Test
    @DisplayName("ERR: escapa los caracteres especiales de HTML y trata null como vacío")
    void escapar() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("&amp;&lt;&gt;&quot;&#39;a", VistaAgendasHtml.escapar("&<>\"'a")),
                () -> assertEquals("", VistaAgendasHtml.escapar(null)));
    }
}
