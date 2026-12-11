package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.incidencias.RespuestaIncidenciasPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.CitaIncidencia;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciasPaciente;

/** Tests de las páginas HTML del CU08 (paciente), con resultados construidos a mano. */
@DisplayName("CU08 cliente - Vista de la comunicación de incidencias (paciente)")
class VistaIncidenciasPacienteHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 8, 12, 40);
    private static final FormularioIncidenciaPaciente VACIO = FormularioIncidenciaPaciente.vacio(null);

    private static RespuestaIncidenciasPaciente consulta(List<CitaIncidencia> citas,
                                                         List<ResultadoIncidenciaPaciente> incidencias) {
        return RespuestaIncidenciasPaciente.conConsulta(new ResultadoIncidenciasPaciente("PAC-3", citas, incidencias,
                "CLAVE-1"));
    }

    @Nested
    @DisplayName("Formulario y tablas")
    class Contenido {

        @Test
        @DisplayName("CE: una opción por cita (con su estado) y por tipo, la clave de envío oculta y un enlace por cita")
        void formulario() {
            // Preparar
            List<CitaIncidencia> citas = List.of(
                    new CitaIncidencia("C-1", FECHA, TipoCita.PRUEBA_DIAGNOSTICA, "Sala o equipo SALA-RX-1",
                            EstadoCita.REALIZADA),
                    new CitaIncidencia("C-2", FECHA.plusDays(1), TipoCita.CONSULTA, "Consulta del médico MED-2",
                            EstadoCita.PROGRAMADA),
                    new CitaIncidencia("C-3", FECHA.plusDays(2), TipoCita.CONSULTA, "Consulta del médico MED-2",
                            EstadoCita.REPROGRAMADA),
                    new CitaIncidencia("C-4", FECHA.plusDays(3), TipoCita.CONSULTA, "Consulta del médico MED-2",
                            EstadoCita.CANCELADA));
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("PAC-3", consulta(citas, List.of()),
                    new FormularioIncidenciaPaciente("C-2", "RETRASO", "", ""), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<option value=\"C-1\">08/12/2026 12:40 · Prueba diagnóstica · "
                            + "Sala o equipo SALA-RX-1 (Realizada)</option>")),
                    () -> assertTrue(html.contains("<option value=\"C-2\" selected>")),
                    () -> assertTrue(html.contains("(Reprogramada)")),
                    () -> assertTrue(html.contains("(Cancelada)")),
                    () -> assertTrue(html.contains("<option value=\"RETRASO\" selected>Retraso o espera</option>")),
                    () -> assertTrue(html.contains("<option value=\"INSTALACIONES\">Instalaciones o accesibilidad</option>")),
                    () -> assertTrue(html.contains("name=\"claveEnvio\" value=\"CLAVE-1\"")),
                    () -> assertTrue(html.contains("href=\"/incidencias-paciente?idPaciente=PAC-3&amp;idCita=C-1#comunicar\"")),
                    () -> assertTrue(html.contains("No ha comunicado ninguna incidencia.")),
                    () -> assertTrue(html.contains("Mis citas (4)")));
        }

        @Test
        @DisplayName("CE: sin citas no hay formulario")
        void sinCitas() {
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("PAC-3", consulta(List.of(), List.of()), VACIO, null,
                    null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No tiene citas sobre las que comunicar una incidencia.")),
                    () -> assertTrue(html.contains("<p>No tiene citas.</p>")),
                    () -> assertFalse(html.contains("<form method=\"post\"")));
        }

        @Test
        @DisplayName("CE: las incidencias muestran su estado; la abierta, pendiente, y la cerrada, la respuesta con su fecha")
        void incidencias() {
            // Preparar
            List<ResultadoIncidenciaPaciente> incidencias = List.of(
                    new ResultadoIncidenciaPaciente("I-1", "C-1", FECHA, TipoIncidenciaPaciente.ATENCION, "Abierta",
                            FECHA.plusDays(1), EstadoIncidencia.ABIERTA, null, null, null),
                    new ResultadoIncidenciaPaciente("I-2", "C-X", null, TipoIncidenciaPaciente.OTRA, "Sin cita",
                            FECHA.plusDays(1), EstadoIncidencia.CERRADA, "Resuelta", FECHA.plusDays(2), null));
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("PAC-3", consulta(List.of(), incidencias), VACIO, null,
                    null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>09/12/2026 12:40</td><td>08/12/2026 12:40</td>"
                            + "<td>Atención recibida</td><td>Abierta</td><td>Abierta</td><td>Pendiente de revisar</td>")),
                    () -> assertTrue(html.contains("<td>Cita no disponible</td>")),
                    () -> assertTrue(html.contains("<td>Cerrada</td><td>Resuelta (10/12/2026 12:40)</td>")),
                    () -> assertTrue(html.contains("Mis incidencias (2)")));
        }

        @Test
        @DisplayName("ERR: escapa los datos del paciente y del servidor")
        void escapa() {
            // Preparar
            List<CitaIncidencia> citas = List.of(new CitaIncidencia("C\"<1>", FECHA, TipoCita.CONSULTA, "<lugar>",
                    EstadoCita.PROGRAMADA));
            List<ResultadoIncidenciaPaciente> incidencias = List.of(new ResultadoIncidenciaPaciente("I-1", "C-1",
                    FECHA, TipoIncidenciaPaciente.OTRA, "<script>", FECHA, EstadoIncidencia.CERRADA, "<b>", FECHA,
                    null));
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("PAC-3",
                    RespuestaIncidenciasPaciente.conConsulta(new ResultadoIncidenciasPaciente("<PAC>", citas,
                            incidencias, "\"K\"")),
                    new FormularioIncidenciaPaciente("", "", "</textarea>", ""), "<aviso>", null);
            // Comprobar
            assertAll(
                    () -> assertFalse(html.contains("<script>")),
                    () -> assertFalse(html.contains("<lugar>")),
                    () -> assertFalse(html.contains("<b>")),
                    () -> assertFalse(html.contains("<PAC>")),
                    () -> assertFalse(html.contains("<aviso>")),
                    () -> assertTrue(html.contains("&lt;/textarea&gt;</textarea>")),
                    () -> assertTrue(html.contains("value=\"C&quot;&lt;1&gt;\"")),
                    () -> assertTrue(html.contains("value=\"&quot;K&quot;\"")));
        }
    }

    @Nested
    @DisplayName("Avisos y errores")
    class Mensajes {

        @Test
        @DisplayName("CE: el aviso tras comunicar y el error de la acción se muestran sobre la página")
        void avisoYError() {
            // Ejecutar
            String conAviso = VistaIncidenciasPacienteHtml.pagina("PAC-3", consulta(List.of(), List.of()), VACIO,
                    "Comunicada", null);
            String conError = VistaIncidenciasPacienteHtml.pagina("PAC-3", consulta(List.of(), List.of()), VACIO,
                    " ", RespuestaIncidenciasPaciente.error(TipoError.CONFLICTO, "Dos veces"));
            // Comprobar
            assertAll(
                    () -> assertTrue(conAviso.contains("role=\"status\">Comunicada")),
                    () -> assertFalse(conError.contains("role=\"status\"")),
                    () -> assertTrue(conError.contains("No se puede realizar la operación:</strong> Dos veces")));
        }

        @Test
        @DisplayName("ERR: si no se puede consultar por permisos, solo el error y el enlace al acceso")
        void errorPermisos() {
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("X",
                    RespuestaIncidenciasPaciente.error(TipoError.PERMISOS, "No es paciente"), VACIO, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos:</strong> No es paciente")),
                    () -> assertTrue(html.contains("Volver al acceso")),
                    () -> assertFalse(html.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("ERR: con otro error de consulta, el error y el formulario de acceso")
        void otroError() {
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.pagina("X",
                    RespuestaIncidenciasPaciente.error(TipoError.VALIDACION, "Mal"), VACIO, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise los datos:</strong> Mal")),
                    () -> assertTrue(html.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("CE: el acceso pide el paciente")
        void acceso() {
            // Ejecutar
            String html = VistaIncidenciasPacienteHtml.acceso();
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains(VistaIncidenciasPacienteHtml.TITULO)),
                    () -> assertTrue(html.contains("Ver mis incidencias")));
        }
    }
}
