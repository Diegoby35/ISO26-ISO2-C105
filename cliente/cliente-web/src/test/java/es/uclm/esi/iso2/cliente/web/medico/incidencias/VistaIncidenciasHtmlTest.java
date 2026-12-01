package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.cliente.web.medico.incidencias.RespuestaIncidencias.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPrueba;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

@DisplayName("CU21 cliente - Vista de las incidencias de una prueba")
class VistaIncidenciasHtmlTest {

    private static final LocalDateTime CITADA = LocalDateTime.of(2026, 11, 29, 9, 0);
    private static final String PELIGROSO = "<script>alert(1)</script>";

    private static ResultadoIncidencias prueba(boolean admite, String motivo, List<IncidenciaPrueba> incidencias) {
        return new ResultadoIncidencias("CITA-1", "SOL-1", CITADA, "SALA-1", "ECO-ABD", "Ecografía abdominal",
                EstadoCita.REALIZADA, admite, motivo, incidencias, null, "CLAVE-<1>");
    }

    private static String detalle(ResultadoIncidencias prueba, FormularioIncidencia formulario) {
        return VistaIncidenciasHtml.detalle(formulario, RespuestaIncidencias.correcta(prueba), null, null);
    }

    @Test
    @DisplayName("El formulario para abrir una prueba pide el médico y la cita con GET a /incidencias")
    void abrirPrueba() {
        // Ejecutar
        String html = VistaIncidenciasHtml.abrirPrueba("MED-1", PELIGROSO);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/incidencias\">")),
                () -> assertTrue(html.contains("name=\"idMedico\"")),
                () -> assertTrue(html.contains("&lt;script&gt;")),
                () -> assertFalse(html.contains(PELIGROSO)));
    }

    @Test
    @DisplayName("Si el servidor la admite, muestra los datos de la prueba y el formulario POST con tipos y gravedades")
    void conFormulario() {
        // Ejecutar
        String html = detalle(prueba(true, null, List.of()), new FormularioIncidencia("MED-1", "CITA-1", "PACIENTE",
                "MODERADA", "Lo escrito", null));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("Ecografía abdominal (ECO-ABD) · Citada el 29/11/2026 09:00")),
                () -> assertTrue(html.contains("Solicitud: SOL-1")),
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/incidencias/registrar\">")),
                () -> assertTrue(html.contains("<option value=\"PACIENTE\" selected>Del paciente</option>")),
                () -> assertTrue(html.contains("<option value=\"MODERADA\" selected>Moderada</option>")),
                () -> assertTrue(html.contains("<option value=\"TECNICA\">Técnica</option>")),
                () -> assertTrue(html.contains("<option value=\"CRITICA\">Crítica</option>")),
                () -> assertTrue(html.contains("name=\"claveEnvio\" value=\"CLAVE-&lt;1&gt;\"")),
                () -> assertTrue(html.contains(">Lo escrito</textarea>")),
                () -> assertTrue(html.contains("Esta prueba no tiene incidencias registradas.")));
    }

    @Test
    @DisplayName("Si el servidor no la admite, no hay formulario y se muestra su motivo, escapado")
    void sinFormulario() {
        // Ejecutar
        String html = detalle(prueba(false, "Cancelada " + PELIGROSO, List.of()), FormularioIncidencia.soloPrueba("MED-1", "CITA-1"));
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains("action=\"/incidencias/registrar\"")),
                () -> assertTrue(html.contains("Cancelada &lt;script&gt;")),
                () -> assertFalse(html.contains(PELIGROSO)));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(TipoIncidencia.class)
    @DisplayName("La tabla muestra cada incidencia con su fecha, autor, tipo, gravedad y descripción escapada")
    void tabla(TipoIncidencia tipo) {
        // Preparar
        IncidenciaPrueba incidencia = new IncidenciaPrueba("INC-1", "CITA-1", "MED-2", CITADA.plusMinutes(30), tipo,
                GravedadIncidencia.GRAVE, PELIGROSO);
        // Ejecutar
        String html = detalle(prueba(true, null, List.of(incidencia)), FormularioIncidencia.soloPrueba("MED-1", "CITA-1"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<td>29/11/2026 09:30</td><td>MED-2</td>")),
                () -> assertTrue(html.contains("<td>Grave</td>")),
                () -> assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;")),
                () -> assertFalse(html.contains(PELIGROSO)));
    }

    @Test
    @DisplayName("El aviso y el error de la acción aparecen encima del formulario")
    void avisoYError() {
        // Ejecutar
        String html = VistaIncidenciasHtml.detalle(FormularioIncidencia.soloPrueba("MED-1", "CITA-1"),
                RespuestaIncidencias.correcta(prueba(true, null, List.of())), "Incidencia registrada correctamente",
                RespuestaIncidencias.error(TipoError.VALIDACION, "Describa la incidencia"));
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("role=\"status\">Incidencia registrada correctamente")),
                () -> assertTrue(html.contains("<strong>Revise los datos:</strong> Describa la incidencia")));
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(TipoError.class)
    @DisplayName("Si no se pudo abrir la prueba, muestra solo el error con su título y un enlace para volver")
    void error(TipoError tipo) {
        // Ejecutar
        String html = VistaIncidenciasHtml.detalle(FormularioIncidencia.soloPrueba("MED-1", "X"),
                RespuestaIncidencias.error(tipo, "Mensaje"), null, null);
        // Comprobar
        String titulo = switch (tipo) {
            case PERMISOS -> "Sin permisos";
            case VALIDACION -> "Revise los datos";
            case CONFLICTO -> "No se puede realizar la operación";
        };
        assertAll(
                () -> assertTrue(html.contains("<strong>" + titulo + ":</strong> Mensaje")),
                () -> assertTrue(html.contains("<a href=\"/incidencias\">Abrir otra prueba</a>")));
    }

    @Test
    @DisplayName("El enlace a una prueba codifica los parámetros")
    void enlace() {
        // Ejecutar y comprobar
        assertEquals("/incidencias?idMedico=MED-1&amp;idCita=CITA+1", VistaIncidenciasHtml.enlacePrueba("MED-1", "CITA 1"));
    }
}
