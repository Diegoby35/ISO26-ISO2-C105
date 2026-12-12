package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.RespuestaConfirmacionCitas.TipoError;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.CitaConfirmable;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoAgendaConfirmaciones;

/** Tests del HTML del CU02 con resultados construidos a mano. */
@DisplayName("CU02 cliente - Vista de la confirmación de citas")
class VistaConfirmacionCitasHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 17, 16, 45);
    private static final String SCRIPT = "<script>alert(1)</script>";

    private static CitaConfirmable cita(String id, LocalDateTime confirmadaEn) {
        return new CitaConfirmable(id, FECHA, TipoCita.PRUEBA_DIAGNOSTICA, "Sala o equipo SALA-1", EstadoCita.PROGRAMADA,
                confirmadaEn);
    }

    private static String agenda(List<CitaConfirmable> citas, String aviso, RespuestaConfirmacionCitas error) {
        return VistaConfirmacionCitasHtml.agenda("PAC-3",
                RespuestaConfirmacionCitas.conAgenda(new ResultadoAgendaConfirmaciones("PAC-3", citas)), aviso, error);
    }

    @Nested
    @DisplayName("CA1 - Confirmar desde la agenda")
    class Confirmar {

        @Test
        @DisplayName("CE: las citas sin confirmar llevan casilla y el formulario envía al paciente por POST")
        void casillas() {
            // Ejecutar
            String html = agenda(List.of(cita("C-1", null), cita("C-2", null)), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/confirmar-citas/confirmar\">")),
                    () -> assertTrue(html.contains("<input type=\"hidden\" name=\"idPaciente\" value=\"PAC-3\">")),
                    () -> assertTrue(html.contains("id=\"cita-001\" name=\"cita-001\" value=\"C-1\"")),
                    () -> assertTrue(html.contains("id=\"cita-002\" name=\"cita-002\" value=\"C-2\"")),
                    () -> assertTrue(html.contains("aria-label=\"Confirmar la cita del 17/12/2026 16:45\"")),
                    () -> assertTrue(html.contains("Confirmar las citas marcadas")),
                    () -> assertTrue(html.contains("href=\"/mis-citas?idPaciente=PAC-3\"")));
        }

        @Test
        @DisplayName("VL: sin citas pendientes no hay tabla ni botón")
        void sinCitas() {
            // Ejecutar
            String html = agenda(List.of(), "  ", null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No tiene citas pendientes.")),
                    () -> assertFalse(html.contains("<table>")),
                    () -> assertFalse(html.contains("class=\"aviso\"")));
        }

        @Test
        @DisplayName("CE: el enlace del menú lleva al paciente codificado en la URL")
        void enlace() {
            // Ejecutar y comprobar
            assertEquals("/confirmar-citas?idPaciente=PAC+3", VistaConfirmacionCitasHtml.enlaceConfirmarCitas("PAC 3"));
        }
    }

    @Nested
    @DisplayName("CA3 - Estado actualizado de la cita")
    class Estado {

        @Test
        @DisplayName("CE: una cita confirmada sale con su fecha de confirmación y sin casilla; si todas lo están, no hay botón")
        void confirmada() {
            // Ejecutar
            String html = agenda(List.of(cita("C-1", LocalDateTime.of(2026, 12, 8, 10, 0))), "Hecho", null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<td>-</td><td>17/12/2026</td><td>16:45</td>")),
                    () -> assertTrue(html.contains("<td>Prueba diagnóstica</td><td>Confirmada el 08/12/2026 10:00</td>")),
                    () -> assertTrue(html.contains("Ya tiene todas sus citas pendientes confirmadas.")),
                    () -> assertTrue(html.contains("<p class=\"aviso\" role=\"status\">Hecho</p>")),
                    () -> assertFalse(html.contains("<form method=\"post\"")));
        }

        @Test
        @DisplayName("CE: una cita reprogramada pendiente lo indica; una consulta sale como «Consulta»")
        void reprogramada() {
            // Preparar
            CitaConfirmable reprogramada = new CitaConfirmable("C-1", FECHA, TipoCita.CONSULTA, "Consulta del médico MED-1",
                    EstadoCita.REPROGRAMADA, null);
            // Ejecutar
            String html = agenda(List.of(reprogramada), null, null);
            // Comprobar
            assertTrue(html.contains("<td>Consulta</td><td>Pendiente de confirmar (reprogramada)</td>"));
        }
    }

    @Nested
    @DisplayName("Errores y seguridad")
    class Errores {

        @Test
        @DisplayName("ERR: sin permisos solo muestra el error y el enlace al acceso")
        void sinPermisos() {
            // Ejecutar
            String html = VistaConfirmacionCitasHtml.agenda("MED-1",
                    RespuestaConfirmacionCitas.error(TipoError.PERMISOS, "No es paciente"), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Sin permisos")),
                    () -> assertTrue(html.contains("Volver al acceso")),
                    () -> assertFalse(html.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("ERR: otro error al consultar muestra el mensaje y el formulario de acceso")
        void otroError() {
            // Ejecutar
            String html = VistaConfirmacionCitasHtml.agenda("PAC-3",
                    RespuestaConfirmacionCitas.error(TipoError.VALIDACION, "Dato raro"), null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("Revise la selección")),
                    () -> assertTrue(html.contains("name=\"idPaciente\"")));
        }

        @Test
        @DisplayName("ERR: el error al confirmar se muestra encima de la agenda, con su título")
        void errorAlConfirmar() {
            // Ejecutar
            String html = agenda(List.of(cita("C-1", null)), null,
                    RespuestaConfirmacionCitas.error(TipoError.CONFLICTO, "Ya estaba confirmada"));
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<strong>No se ha podido confirmar:</strong> Ya estaba confirmada")),
                    () -> assertTrue(html.contains("name=\"cita-001\"")));
        }

        @Test
        @DisplayName("ERR: un error correcto (sin error) al confirmar no pinta nada")
        void errorAccionCorrecto() {
            // Ejecutar
            String html = agenda(List.of(cita("C-1", null)), null,
                    RespuestaConfirmacionCitas.conAgenda(new ResultadoAgendaConfirmaciones("PAC-3", List.of())));
            // Comprobar
            assertFalse(html.contains("class=\"error\""));
        }

        @Test
        @DisplayName("ERR: los datos externos se escapan (identificador, lugar y paciente)")
        void escapa() {
            // Preparar
            CitaConfirmable maliciosa = new CitaConfirmable(SCRIPT, FECHA, TipoCita.CONSULTA, SCRIPT,
                    EstadoCita.PROGRAMADA, null);
            // Ejecutar
            String html = VistaConfirmacionCitasHtml.agenda(SCRIPT, RespuestaConfirmacionCitas.conAgenda(
                    new ResultadoAgendaConfirmaciones(SCRIPT, List.of(maliciosa))), SCRIPT, null);
            // Comprobar
            assertAll(
                    () -> assertFalse(html.contains(SCRIPT)),
                    () -> assertTrue(html.contains("&lt;script&gt;")));
        }
    }
}
