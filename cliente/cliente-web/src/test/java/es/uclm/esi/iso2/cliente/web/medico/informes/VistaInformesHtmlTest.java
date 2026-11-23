package es.uclm.esi.iso2.cliente.web.medico.informes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.informes.RespuestaInforme.TipoError;
import es.uclm.esi.iso2.servidor.informe.Informe;
import es.uclm.esi.iso2.servidor.medico.informes.ResultadoInforme;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/** Tests de la vista HTML del CU18. */
@DisplayName("CU18 cliente - Vista HTML de creación de informes")
class VistaInformesHtmlTest {

    private static final LocalDateTime CITADA = LocalDateTime.of(2026, 11, 19, 10, 0);
    private static final RegistroRealizacion REALIZACION = new RegistroRealizacion("CITA-1", "SOL-1", "MED-1",
            CITADA.plusMinutes(20), "Paciente <nervioso>", false, false);
    private static final Informe BORRADOR = Informe.primerBorrador("INF-1", "CITA-1", "SOL-1", "PAC-1",
            "<b>Hallazgo</b>", null, "Control", "MED-1", CITADA.plusHours(1));
    private static final Informe FIRMADO = Informe.primerBorrador("INF-1", "CITA-1", "SOL-1", "PAC-1",
            "Sin alteraciones", "Normal", "Ninguna", "MED-1", CITADA.plusHours(1)).firmar("MED-1", CITADA.plusHours(2));

    private static RespuestaInforme prueba(List<Informe> versiones) {
        return RespuestaInforme.correcta(new ResultadoInforme("CITA-1", "PAC-1", CITADA, "RX", "Radiografía <AP>",
                REALIZACION, EstadoSolicitud.REALIZADA, versiones));
    }

    private static FormularioInforme vacio() {
        return FormularioInforme.soloPrueba("MED-1", "CITA-1");
    }

    @Test
    @DisplayName("El formulario para abrir una prueba conserva y escapa lo introducido")
    void abrirPrueba() {
        // Ejecutar
        String html = VistaInformesHtml.abrirPrueba("MED-1", "\"CITA\"");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/informes\">")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("value=\"&quot;CITA&quot;\"")));
    }

    @Test
    @DisplayName("Una prueba sin informe muestra sus datos escapados y el formulario vacío con los dos botones")
    void sinInforme() {
        // Ejecutar
        String html = VistaInformesHtml.detalle(vacio(), prueba(List.of()), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h1>Informe de la prueba CITA-1</h1>")),
                () -> assertTrue(html.contains("Radiografía &lt;AP&gt; (RX) · Paciente PAC-1 · Citada el 19/11/2026 10:00")),
                () -> assertTrue(html.contains("Realizada el 19/11/2026 10:20 por MED-1 · Observaciones: Paciente &lt;nervioso&gt;")),
                () -> assertTrue(html.contains("<h2>Nuevo informe</h2>")),
                () -> assertTrue(html.contains("action=\"/informes/guardar\"")),
                () -> assertTrue(html.contains("name=\"hallazgos\" rows=\"4\"></textarea>")),
                () -> assertTrue(html.contains("name=\"accion\" value=\"borrador\"")),
                () -> assertTrue(html.contains("name=\"accion\" value=\"firmar\"")),
                () -> assertFalse(html.contains("Versiones firmadas")));
    }

    @Test
    @DisplayName("Sin texto enviado se muestra el borrador guardado; con texto enviado, lo que escribió el médico")
    void contenidoDelFormulario() {
        // Ejecutar
        String guardado = VistaInformesHtml.detalle(vacio(), prueba(List.of(BORRADOR)), "Borrador guardado", null);
        String escrito = VistaInformesHtml.detalle(new FormularioInforme("MED-1", "CITA-1", "Nuevo", null, null),
                prueba(List.of(BORRADOR)), null, RespuestaInforme.error(TipoError.VALIDACION, "Demasiado largo"));
        // Comprobar
        assertAll(
                () -> assertTrue(guardado.contains("role=\"status\">Borrador guardado")),
                () -> assertTrue(guardado.contains("<h2>Borrador (versión 1)</h2>")),
                () -> assertTrue(guardado.contains(">&lt;b&gt;Hallazgo&lt;/b&gt;</textarea>")),
                () -> assertTrue(guardado.contains("name=\"recomendaciones\" rows=\"4\">Control</textarea>")),
                () -> assertFalse(guardado.contains("<b>")),
                () -> assertTrue(escrito.contains("<strong>Revise los datos:</strong> Demasiado largo")),
                () -> assertTrue(escrito.contains("name=\"hallazgos\" rows=\"4\">Nuevo</textarea>")),
                () -> assertTrue(escrito.contains("name=\"recomendaciones\" rows=\"4\"></textarea>")));
    }

    @Test
    @DisplayName("Un informe firmado no tiene formulario de edición: ofrece la nueva versión y muestra lo firmado")
    void firmado() {
        // Ejecutar
        String html = VistaInformesHtml.detalle(vacio(), prueba(List.of(FIRMADO)), null, null);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains("/informes/guardar")),
                () -> assertTrue(html.contains("action=\"/informes/nueva-version\"")),
                () -> assertTrue(html.contains("<h3>Versión 1 · firmada el 19/11/2026 12:00 por MED-1</h3>")),
                () -> assertTrue(html.contains("<li>Conclusión: Normal</li>")));
    }

    @Test
    @DisplayName("Con una nueva versión en borrador se edita esa y debajo sigue la versión firmada")
    void nuevaVersionEnBorrador() {
        // Ejecutar
        String html = VistaInformesHtml.detalle(vacio(),
                prueba(List.of(FIRMADO, FIRMADO.nuevaVersion("INF-2", "MED-1", CITADA.plusDays(1)))), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h2>Borrador (versión 2)</h2>")),
                () -> assertTrue(html.contains("name=\"conclusion\" rows=\"4\">Normal</textarea>")),
                () -> assertTrue(html.contains("<h3>Versión 1 · firmada")),
                () -> assertFalse(html.contains("<h3>Versión 2")));
    }

    @Test
    @DisplayName("La confirmación avisa de que firmar cierra el informe y muestra lo que se firma")
    void confirmarFirma() {
        // Ejecutar
        String html = VistaInformesHtml.confirmarFirma("MED-1", prueba(List.of(BORRADOR)));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("el informe queda cerrado y no se puede modificar")),
                () -> assertTrue(html.contains("<li>Hallazgos: &lt;b&gt;Hallazgo&lt;/b&gt;</li>")),
                () -> assertTrue(html.contains("<li>Conclusión: (vacío)</li>")),
                () -> assertTrue(html.contains("action=\"/informes/firmar\"")),
                () -> assertTrue(html.contains("Confirmar firma")),
                () -> assertTrue(html.contains("href=\"/informes?idMedico=MED-1&amp;idCita=CITA-1\">Volver sin firmar")));
    }

    @Test
    @DisplayName("Si otro médico tiene un borrador, no hay formularios: solo el aviso y el informe vigente")
    void borradorDeOtroMedico() {
        // Ejecutar
        String html = VistaInformesHtml.detalle(vacio(), RespuestaInforme.correcta(new ResultadoInforme("CITA-1",
                "PAC-1", CITADA, "RX", "Radiografía", REALIZACION, EstadoSolicitud.INFORMADA, List.of(FIRMADO),
                "MED-<2>", false)), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("El médico MED-&lt;2&gt; está redactando un borrador de este informe")),
                () -> assertFalse(html.contains("<form")),
                () -> assertTrue(html.contains("<h3>Versión 1 · firmada")));
    }

    @Test
    @DisplayName("Un error al abrir la prueba se muestra solo, con el enlace para abrir otra")
    void errorAlAbrir() {
        // Ejecutar
        String permisos = VistaInformesHtml.detalle(vacio(), RespuestaInforme.error(TipoError.PERMISOS, "No"), null, null);
        String conflicto = VistaInformesHtml.detalle(vacio(),
                RespuestaInforme.error(TipoError.CONFLICTO, "No realizada"), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> No")),
                () -> assertTrue(permisos.contains("<a href=\"/informes\">Abrir otra prueba</a>")),
                () -> assertFalse(permisos.contains("<form")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("El enlace a una prueba codifica los parámetros")
    void enlacePrueba() {
        // Ejecutar y comprobar
        assertEquals("/informes?idMedico=MED+1&amp;idCita=CITA-1", VistaInformesHtml.enlacePrueba("MED 1", "CITA-1"));
    }
}
