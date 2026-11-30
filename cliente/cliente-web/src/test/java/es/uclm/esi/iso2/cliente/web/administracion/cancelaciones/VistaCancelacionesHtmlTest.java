package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.RespuestaCancelaciones.TipoError;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitaCancelable;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

@DisplayName("CU26 cliente - Vista HTML de la cancelación de citas")
class VistaCancelacionesHtmlTest {

    private static final String PELIGROSO = "<script>alert(1)</script>";
    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 3, 9, 30);

    private static ResultadoCitaCancelable cita(String id) {
        return new ResultadoCitaCancelable(id, "PAC-2", TipoCita.CONSULTA, FECHA, "MED-2", null, EstadoCita.PROGRAMADA);
    }

    private static RespuestaCancelaciones citas(List<ResultadoCitaCancelable> cancelables,
                                                List<ResultadoCancelacion> cancelaciones) {
        return RespuestaCancelaciones.conCitas(new ResultadoCitasPaciente("PAC-2", cancelables, cancelaciones));
    }

    @Nested
    @DisplayName("Acceso")
    class Acceso {

        @Test
        @DisplayName("CE: pide administrativo y paciente con un formulario GET y conserva lo escrito, escapado")
        void formulario() {
            // Ejecutar
            String html = VistaCancelacionesHtml.acceso("ADMVO-1", PELIGROSO);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"get\" action=\"/cancelaciones\">")),
                    () -> assertTrue(html.contains("name=\"idAdministrativo\" type=\"text\" value=\"ADMVO-1\"")),
                    () -> assertTrue(html.contains("name=\"idPaciente\"")),
                    () -> assertTrue(html.contains("Ver citas del paciente")),
                    () -> assertFalse(html.contains(PELIGROSO)));
        }

        @Test
        @DisplayName("CE: el enlace para el menú lleva el administrativo y el paciente")
        void enlace() {
            // Ejecutar y comprobar
            assertEquals("/cancelaciones?idAdministrativo=ADMVO-1&amp;idPaciente=PAC-2",
                    VistaCancelacionesHtml.enlaceCancelaciones("ADMVO-1", "PAC-2"));
        }
    }

    @Nested
    @DisplayName("Citas del paciente")
    class Citas {

        @Test
        @DisplayName("CE: cada cita cancelable tiene su formulario POST con motivo y la fecha se ve en formato español")
        void citasCancelables() {
            // Ejecutar
            String html = VistaCancelacionesHtml.citas("ADMVO-1", citas(List.of(cita("CITA-1"), cita("CITA-2")), List.of()),
                    null, null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("<form method=\"post\" action=\"/cancelaciones/cancelar\">")),
                    () -> assertTrue(html.contains("name=\"idCita\" value=\"CITA-1\"")),
                    () -> assertTrue(html.contains("name=\"idCita\" value=\"CITA-2\"")),
                    () -> assertTrue(html.contains("id=\"motivo-1\"")),
                    () -> assertTrue(html.contains("id=\"motivo-2\"")),
                    () -> assertTrue(html.contains("03/12/2026 09:30")),
                    () -> assertTrue(html.contains("El paciente no tiene citas canceladas.")));
        }

        @Test
        @DisplayName("CE: muestra el aviso tras cancelar y el historial con quién, cuándo y por qué")
        void historial() {
            // Preparar
            ResultadoCancelacion cancelacion = new ResultadoCancelacion("CAN-1", "CITA-9", "PAC-2", FECHA,
                    FECHA.minusDays(3), "ADMVO-1", OrigenCancelacion.ADMINISTRATIVO, PELIGROSO, null);
            // Ejecutar
            String html = VistaCancelacionesHtml.citas("ADMVO-1", citas(List.of(), List.of(cancelacion)),
                    "Cita CITA-9 cancelada", null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("role=\"status\">Cita CITA-9 cancelada")),
                    () -> assertTrue(html.contains("El paciente no tiene citas pendientes que se puedan cancelar.")),
                    () -> assertTrue(html.contains("<td>CITA-9</td>")),
                    () -> assertTrue(html.contains("30/11/2026 09:30")),
                    () -> assertTrue(html.contains("ADMVO-1 (administrativo)")),
                    () -> assertTrue(html.contains("&lt;script&gt;")),
                    () -> assertFalse(html.contains(PELIGROSO)));
        }

        @Test
        @DisplayName("ERR: si falla la cancelación se muestra el error y se conserva el motivo escrito en esa cita")
        void errorConservaMotivo() {
            // Preparar
            RespuestaCancelaciones error = RespuestaCancelaciones.error(TipoError.CONFLICTO, "La cita ya ha pasado");
            // Ejecutar
            String html = VistaCancelacionesHtml.citas("ADMVO-1", citas(List.of(cita("CITA-1"), cita("CITA-2")), List.of()),
                    null, error, "CITA-2", "Motivo escrito");
            // Comprobar
            assertAll(
                    () -> assertTrue(html.contains("No se puede realizar la operación:</strong> La cita ya ha pasado")),
                    () -> assertTrue(html.contains("id=\"motivo-2\" name=\"motivo\" type=\"text\" value=\"Motivo escrito\"")),
                    () -> assertTrue(html.contains("id=\"motivo-1\" name=\"motivo\" type=\"text\" value=\"\"")));
        }

        @Test
        @DisplayName("ERR: si la consulta falla se muestra el error con su título y un enlace para volver")
        void errorDeConsulta() {
            // Ejecutar
            String permisos = VistaCancelacionesHtml.citas("MED-1",
                    RespuestaCancelaciones.error(TipoError.PERMISOS, "Acceso denegado"), null, null, null, null);
            String validacion = VistaCancelacionesHtml.citas("ADMVO-1",
                    RespuestaCancelaciones.error(TipoError.VALIDACION, "Falta el paciente"), null, null, null, null);
            // Comprobar
            assertAll(
                    () -> assertTrue(permisos.contains("Sin permisos:</strong> Acceso denegado")),
                    () -> assertTrue(permisos.contains("Volver al acceso")),
                    () -> assertTrue(validacion.contains("Revise los datos")),
                    () -> assertFalse(permisos.contains("<table>")));
        }
    }
}
