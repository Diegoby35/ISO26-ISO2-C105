package es.uclm.esi.iso2.cliente.web.medico.agendas;

import static org.junit.jupiter.api.Assertions.assertAll;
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
import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoConsultaAgendas;

/** Tests de la vista HTML del CU17, casos W07 a W09 del diseño de pruebas. */
@DisplayName("CU17 cliente - Vista HTML de la consulta de agendas")
class VistaConsultaAgendasHtmlTest {

    private static final FormularioConsultaAgendas FORMULARIO =
            new FormularioConsultaAgendas("MED-1", "2026-11-17", "", "TAC", "\"TAC-ABD\"", "");

    private static ResultadoAgenda agenda(String id, String sala, List<HuecoAgenda> huecos) {
        return new ResultadoAgenda(id, sala, Modalidad.RADIOGRAFIA, "MED-1", LocalDate.of(2026, 11, 17), huecos, true);
    }

    @Test
    @DisplayName("Sin consultar todavía muestra solo el formulario, con lo introducido rellenado y escapado")
    void soloFormulario() {
        // Ejecutar
        String html = VistaConsultaAgendasHtml.consulta(FORMULARIO, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/consulta-agendas\">")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("type=\"date\" value=\"2026-11-17\"")),
                () -> assertTrue(html.contains("<option value=\"TAC\" selected>TAC</option>")),
                () -> assertTrue(html.contains("<option value=\"RADIOGRAFIA\">RADIOGRAFIA</option>")),
                () -> assertTrue(html.contains("value=\"&quot;TAC-ABD&quot;\"")),
                () -> assertFalse(html.contains("<table>")),
                () -> assertFalse(html.contains("role=\"alert\"")));
    }

    @Test
    @DisplayName("W07: un resultado vacío muestra que no hay agendas con esos filtros")
    void resultadoVacio() {
        // Ejecutar
        String html = VistaConsultaAgendasHtml.consulta(FORMULARIO,
                RespuestaConsultaAgendas.correcta(new ResultadoConsultaAgendas(List.of())));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains(VistaConsultaAgendasHtml.SIN_AGENDAS)),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("W08 y W09: cada agenda muestra sus datos, enlaza con su detalle del CU16 y escapa el texto")
    void listadoDeAgendas() {
        // Preparar
        ResultadoConsultaAgendas resultado = new ResultadoConsultaAgendas(List.of(
                agenda("AG-1", "<script>alert(1)</script>", List.of(
                        new HuecoAgenda(LocalTime.of(9, 0), LocalTime.of(9, 15), EstadoHueco.LIBRE, null),
                        new HuecoAgenda(LocalTime.of(9, 15), LocalTime.of(9, 30), EstadoHueco.OCUPADO, null))),
                agenda("AG-2", "SALA-2", List.of())));
        // Ejecutar
        String html = VistaConsultaAgendasHtml.consulta(FORMULARIO, RespuestaConsultaAgendas.correcta(resultado));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Agendas encontradas: 2 · Huecos libres en total: 1")),
                () -> assertTrue(html.contains("<td>2026-11-17</td><td>09:00 - 09:30</td>")),
                () -> assertTrue(html.contains("<td>RADIOGRAFIA</td><td>MED-1</td><td>1 / 2</td>")),
                () -> assertTrue(html.contains("<a href=\"/agendas?idMedico=MED-1&amp;idAgenda=AG-1\">Ver agenda AG-1</a>")),
                () -> assertTrue(html.contains("<td>2026-11-17</td><td></td><td>SALA-2</td>")),
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertFalse(html.contains("<script>")));
    }

    @Test
    @DisplayName("Un error se muestra con su título, conserva el formulario y ofrece empezar de nuevo")
    void errores() {
        // Ejecutar
        String permisos = VistaConsultaAgendasHtml.consulta(FORMULARIO,
                RespuestaConsultaAgendas.error(TipoError.PERMISOS, "No autorizado"));
        String validacion = VistaConsultaAgendasHtml.consulta(FORMULARIO,
                RespuestaConsultaAgendas.error(TipoError.VALIDACION, "<b>Fecha</b>"));
        String conflicto = VistaConsultaAgendasHtml.consulta(FORMULARIO,
                RespuestaConsultaAgendas.error(TipoError.CONFLICTO, "Estado"));
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> No autorizado")),
                () -> assertTrue(permisos.contains("value=\"MED-1\"")),
                () -> assertTrue(permisos.contains("<a href=\"/consulta-agendas\">Empezar una consulta nueva</a>")),
                () -> assertTrue(validacion.contains("Revise los datos:</strong> &lt;b&gt;Fecha&lt;/b&gt;")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }
}
