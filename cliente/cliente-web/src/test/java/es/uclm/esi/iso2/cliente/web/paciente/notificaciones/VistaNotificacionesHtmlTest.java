package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoInstruccionesPreparacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.ResultadoNotificacionCita;

@DisplayName("CU05 cliente - Vista HTML de los recordatorios de citas")
class VistaNotificacionesHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 8, 9, 0);

    private static ResultadoNotificacionCita recordatorio(String id, String cita, EstadoNotificacion estado, String titulo) {
        return new ResultadoNotificacionCita(id, cita, "PAC-3", CanalNotificacion.APP_MOVIL, FECHA, FECHA.minusDays(1),
                FECHA.minusDays(1), titulo, "Mensaje", "Ayuno de 6 horas", estado);
    }

    private static RespuestaNotificaciones respuesta(List<ResultadoNotificacionCita> lista, ResultadoInstruccionesPreparacion inst,
                                                     String exito, String error) {
        return new RespuestaNotificaciones("PAC-3", null, lista, inst, exito, error);
    }

    @Test
    @DisplayName("el acceso pide el paciente con un formulario GET")
    void acceso() {
        String html = VistaNotificacionesHtml.acceso();
        assertAll(
                () -> assertTrue(html.contains("<h1>" + VistaNotificacionesHtml.TITULO + "</h1>")),
                () -> assertTrue(html.contains("method=\"get\" action=\"" + NotificacionesHttp.RUTA_NOTIFICACIONES + "\"")),
                () -> assertTrue(html.contains("name=\"paciente\"")));
    }

    @Test
    @DisplayName("sin recordatorios lo dice y no muestra la tabla ni ningún formulario para procesar")
    void buzonVacio() {
        String html = VistaNotificacionesHtml.renderizar(respuesta(List.of(), null, null, null));
        assertAll(
                () -> assertTrue(html.contains("No tiene recordatorios de citas.")),
                () -> assertFalse(html.contains("<table>")),
                () -> assertFalse(html.contains("method=\"post\"")));
    }

    @ParameterizedTest(name = "{0}: se muestra como {1}")
    @CsvSource({"ENVIADA, Nuevo, true", "LEIDA, Leído, false"})
    @DisplayName("cada recordatorio muestra su estado y solo los nuevos tienen el botón de marcar como leído")
    void estadoYBoton(EstadoNotificacion estado, String texto, boolean conBoton) {
        String html = VistaNotificacionesHtml.renderizar(
                respuesta(List.of(recordatorio("NOTIF-1", "CITA-1", estado, "Recordatorio")), null, null, null));
        assertAll(
                () -> assertTrue(html.contains("<td>" + texto + "</td>")),
                () -> assertEquals(conBoton, html.contains("Marcar como leído")),
                () -> assertEquals(conBoton, html.contains("action=\"" + NotificacionesHttp.RUTA_MARCAR_LEIDA + "\"")),
                () -> assertTrue(html.contains("href=\"/notificaciones-citas?paciente=PAC-3&amp;cita=CITA-1\"")));
    }

    @Test
    @DisplayName("muestra el aviso, el error y las instrucciones de la cita elegida")
    void avisoErrorEInstrucciones() {
        ResultadoInstruccionesPreparacion inst = new ResultadoInstruccionesPreparacion("CITA-1", "PAC-3",
                "TAC abdominal con contraste", FECHA, "Ayuno de 6 horas", true, true, "", "Preparación previa: Ayuno de 6 horas.");
        String html = VistaNotificacionesHtml.renderizar(respuesta(List.of(), inst, "Hecho", "Fallo"));
        assertAll(
                () -> assertTrue(html.contains("role=\"status\">Hecho")),
                () -> assertTrue(html.contains("role=\"alert\"")),
                () -> assertTrue(html.contains("Fallo")),
                () -> assertTrue(html.contains("Instrucciones de preparación de la cita CITA-1")),
                () -> assertTrue(html.contains("TAC abdominal con contraste")),
                () -> assertTrue(html.contains("Preparación previa: Ayuno de 6 horas.")));
    }

    @Test
    @DisplayName("escapa los textos que vienen del servidor")
    void escapa() {
        String html = VistaNotificacionesHtml.renderizar(respuesta(
                List.of(recordatorio("NOTIF-\"1", "CITA-<1>", EstadoNotificacion.ENVIADA, "<script>x</script>")),
                null, null, "<b>error</b>"));
        assertAll(
                () -> assertFalse(html.contains("<script>")),
                () -> assertFalse(html.contains("<b>error</b>")),
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertTrue(html.contains("CITA-&lt;1&gt;")),
                () -> assertTrue(html.contains("value=\"NOTIF-&quot;1\"")));
    }
}
