package es.uclm.esi.iso2.cliente.web.paciente.informes;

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

import es.uclm.esi.iso2.cliente.web.paciente.informes.RespuestaAvisosInformes.TipoError;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.informes.ResultadoAvisoInforme;

@DisplayName("CU06 cliente - Vista de los avisos de informes disponibles")
class VistaAvisosInformesHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 9, 5);

    private static ResultadoAvisoInforme aviso(String id, String prueba, int version, boolean leido) {
        return new ResultadoAvisoInforme(id, "INF-" + id, "CITA-" + id, "PAC-1", prueba, version, version > 1,
                CanalNotificacion.APP_MOVIL, FECHA, leido);
    }

    @Test
    @DisplayName("el acceso pide el paciente con un formulario GET a la ruta del CU06")
    void acceso() {
        String html = VistaAvisosInformesHtml.acceso("<b>");
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/avisos-informes\">")),
                () -> assertTrue(html.contains("identificador del SSO simulado")),
                () -> assertTrue(html.contains("&lt;b&gt;")),
                () -> assertTrue(html.contains("lang=\"es\"")));
    }

    @Test
    @DisplayName("cada aviso enlaza con el detalle de su prueba en el CU07 y solo los nuevos tienen botón POST")
    void avisos() {
        // Preparar
        RespuestaAvisosInformes respuesta = RespuestaAvisosInformes.correcta(List.of(
                aviso("2", "Radiografía de tórax", 2, false), aviso("1", "Ecografía abdominal", 1, true)));
        // Ejecutar
        String html = VistaAvisosInformesHtml.avisos("PAC-1", respuesta);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("10/12/2026 09:05")),
                () -> assertTrue(html.contains("Informe actualizado (versión 2)")),
                () -> assertTrue(html.contains("<td>Informe disponible</td>")),
                () -> assertTrue(html.contains("App móvil")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas/prueba?idPaciente=PAC-1&amp;idCita=CITA-2\"")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas/prueba?idPaciente=PAC-1&amp;idCita=CITA-1\"")),
                () -> assertEquals(1, html.split("Marcar como leído", -1).length - 1),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/avisos-informes/leido\">")),
                () -> assertTrue(html.contains("name=\"idAviso\" value=\"2\"")),
                () -> assertTrue(html.contains("<td>Leído</td>")),
                () -> assertTrue(html.contains("href=\"/historial-pruebas?idPaciente=PAC-1\"")));
    }

    @Test
    @DisplayName("sin avisos explica cuándo llegarán")
    void sinAvisos() {
        String html = VistaAvisosInformesHtml.avisos("PAC-1", RespuestaAvisosInformes.correcta(List.of()));
        assertAll(
                () -> assertTrue(html.contains("No tiene avisos de informes")),
                () -> assertFalse(html.contains("<table>")));
    }

    @Test
    @DisplayName("escapa el texto que viene de fuera")
    void escapa() {
        // Preparar
        String peligroso = "<script>alert(1)</script>";
        RespuestaAvisosInformes respuesta = RespuestaAvisosInformes.correcta(List.of(aviso("1", peligroso, 1, false)));
        // Ejecutar
        String html = VistaAvisosInformesHtml.avisos(peligroso, respuesta);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains(peligroso)),
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")));
    }

    @Test
    @DisplayName("el éxito de marcar como leído se muestra como aviso")
    void exito() {
        String html = VistaAvisosInformesHtml.avisos("PAC-1",
                RespuestaAvisosInformes.correcta(List.of(aviso("1", "Mamografía", 1, true)), "Aviso marcado como leído."));
        assertTrue(html.contains("Aviso marcado como leído."));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"PERMISOS, Sin permisos", "VALIDACION, Revise los datos",
            "CONFLICTO, No se puede realizar la operación"})
    @DisplayName("un error sin avisos se muestra con su título y vuelve a pedir el paciente")
    void errorSinAvisos(TipoError tipo, String titulo) {
        String html = VistaAvisosInformesHtml.avisos("MED-1", RespuestaAvisosInformes.error(tipo, "Mensaje"));
        assertAll(
                () -> assertTrue(html.contains(titulo)),
                () -> assertTrue(html.contains("role=\"alert\"")),
                () -> assertTrue(html.contains("Ver mis avisos")));
    }

    @Test
    @DisplayName("un error al marcar se muestra junto con los avisos")
    void errorConAvisos() {
        String html = VistaAvisosInformesHtml.avisos("PAC-1", RespuestaAvisosInformes
                .error(TipoError.PERMISOS, "El aviso no existe o no es suyo.")
                .conAvisos(List.of(aviso("1", "Mamografía", 1, false))));
        assertAll(
                () -> assertTrue(html.contains("El aviso no existe o no es suyo.")),
                () -> assertTrue(html.contains("Mamografía")));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"APP_MOVIL, App móvil", "CORREO_ELECTRONICO, Correo electrónico", "SMS, SMS"})
    @DisplayName("nombre legible de cada canal")
    void canal(CanalNotificacion canal, String nombre) {
        assertEquals(nombre, VistaAvisosInformesHtml.nombreCanal(canal));
    }

    @Test
    @DisplayName("el enlace del menú lleva el paciente codificado")
    void enlace() {
        assertEquals("/avisos-informes?idPaciente=PAC+1", VistaAvisosInformesHtml.enlaceAvisos("PAC 1"));
    }
}
