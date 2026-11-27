package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.medico.realizacion.RespuestaRealizacion.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;

/** Tests de la vista HTML del CU20. */
@DisplayName("CU20 cliente - Vista HTML del registro de realización")
class VistaRealizacionHtmlTest {

    private static final LocalDateTime CITADA = LocalDateTime.of(2026, 11, 19, 10, 0);
    private static final FormularioRealizacion FORMULARIO = new FormularioRealizacion("MED-1", "CITA-1",
            "2026-11-19T10:25", "<b>nota</b>", "si", null);

    private static RespuestaRealizacion cita(String preparacion, boolean consentimiento, EstadoCita estado,
                                             RegistroRealizacion realizacion) {
        return RespuestaRealizacion.correcta(new ResultadoRealizacion("CITA-1", CITADA, "SALA<1>", "TAC",
                "TAC con contraste", preparacion, consentimiento, estado, EstadoSolicitud.CITADA, realizacion));
    }

    @Test
    @DisplayName("El formulario para abrir una cita conserva y escapa lo introducido")
    void abrirCita() {
        // Ejecutar
        String html = VistaRealizacionHtml.abrirCita("MED-1", "\"CITA\"");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/realizacion\">")),
                () -> assertTrue(html.contains("value=\"MED-1\"")),
                () -> assertTrue(html.contains("value=\"&quot;CITA&quot;\"")));
    }

    @Test
    @DisplayName("Una cita que exige preparación y consentimiento muestra las dos casillas y conserva lo escrito")
    void formularioConRequisitos() {
        // Ejecutar
        String html = VistaRealizacionHtml.detalle(FORMULARIO,
                cita("Ayuno <6h>", true, EstadoCita.PROGRAMADA, null), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<h1>Prueba de la cita CITA-1</h1>")),
                () -> assertTrue(html.contains("TAC con contraste (TAC) · Citada el 19/11/2026 10:00 · SALA&lt;1&gt;")),
                () -> assertTrue(html.contains("action=\"/realizacion/registrar\"")),
                () -> assertTrue(html.contains("type=\"datetime-local\" value=\"2026-11-19T10:25\"")),
                () -> assertTrue(html.contains("&lt;b&gt;nota&lt;/b&gt;</textarea>")),
                () -> assertTrue(html.contains("name=\"preparacion\" type=\"checkbox\" value=\"si\" style=\"width:auto\" checked")),
                () -> assertTrue(html.contains("preparación previa del paciente: Ayuno &lt;6h&gt;")),
                () -> assertTrue(html.contains("name=\"consentimiento\" type=\"checkbox\" value=\"si\" style=\"width:auto\">")),
                () -> assertFalse(html.contains("<b>")));
    }

    @Test
    @DisplayName("Una prueba sin requisitos no muestra casillas")
    void formularioSinRequisitos() {
        // Ejecutar
        String html = VistaRealizacionHtml.detalle(FormularioRealizacion.soloCita("MED-1", "CITA-1"),
                cita("", false, EstadoCita.REPROGRAMADA, null), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Registrar realización")),
                () -> assertFalse(html.contains("type=\"checkbox\"")));
    }

    @Test
    @DisplayName("Una cita realizada muestra lo registrado y el aviso, sin formulario")
    void citaRealizada() {
        // Preparar
        RegistroRealizacion registro = new RegistroRealizacion("CITA-1", "SOL-1", "MED-1",
                LocalDateTime.of(2026, 11, 19, 10, 25), null, true, false);
        // Ejecutar
        String html = VistaRealizacionHtml.detalle(FORMULARIO, cita("", false, EstadoCita.REALIZADA, registro),
                "Realización registrada correctamente", null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("role=\"status\">Realización registrada correctamente")),
                () -> assertTrue(html.contains("<li>Fecha y hora: 19/11/2026 10:25</li>")),
                () -> assertTrue(html.contains("<li>Observaciones: ninguna</li>")),
                () -> assertTrue(html.contains("Preparación confirmada: sí · Consentimiento confirmado: no")),
                () -> assertFalse(html.contains("<form")));
    }

    @Test
    @DisplayName("Las observaciones registradas se escapan")
    void observacionesRegistradas() {
        // Preparar
        RegistroRealizacion registro = new RegistroRealizacion("CITA-1", "SOL-1", "MED-1", CITADA,
                "<script>alert(1)</script>", true, true);
        // Ejecutar
        String html = VistaRealizacionHtml.detalle(FORMULARIO, cita("", false, EstadoCita.REALIZADA, registro), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertFalse(html.contains("<script>")));
    }

    @Test
    @DisplayName("Una cita cancelada no muestra formulario y explica por qué")
    void citaCancelada() {
        // Ejecutar
        String html = VistaRealizacionHtml.detalle(FORMULARIO, cita("", false, EstadoCita.CANCELADA, null), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No se puede registrar la realización de una cita en estado CANCELADA")),
                () -> assertFalse(html.contains("<form")));
    }

    @Test
    @DisplayName("Un error al registrar se muestra encima del formulario; uno al abrir, solo con el enlace para volver")
    void errores() {
        // Ejecutar
        String alRegistrar = VistaRealizacionHtml.detalle(FORMULARIO, cita("", true, EstadoCita.PROGRAMADA, null),
                null, RespuestaRealizacion.error(TipoError.VALIDACION, "Confirme el consentimiento"));
        String permisos = VistaRealizacionHtml.detalle(FORMULARIO,
                RespuestaRealizacion.error(TipoError.PERMISOS, "No"), null, null);
        String conflicto = VistaRealizacionHtml.detalle(FORMULARIO,
                RespuestaRealizacion.error(TipoError.CONFLICTO, "Ya registrada"), null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(alRegistrar.contains("<strong>Revise los datos:</strong> Confirme el consentimiento")),
                () -> assertTrue(alRegistrar.contains("action=\"/realizacion/registrar\"")),
                () -> assertTrue(permisos.contains("<strong>Sin permisos:</strong> No")),
                () -> assertTrue(permisos.contains("<a href=\"/realizacion\">Abrir otra cita</a>")),
                () -> assertTrue(conflicto.contains("No se puede realizar la operación")));
    }

    @Test
    @DisplayName("El enlace a una cita codifica los parámetros")
    void enlaceCita() {
        // Ejecutar y comprobar
        assertEquals("/realizacion?idMedico=MED+1&amp;idCita=CITA-1", VistaRealizacionHtml.enlaceCita("MED 1", "CITA-1"));
    }
}
