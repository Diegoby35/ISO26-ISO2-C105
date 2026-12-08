package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.RespuestaCancelacionesPaciente.TipoError;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoCitaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

@DisplayName("CU04 cliente - Vista de la cancelación de citas por el paciente")
class VistaCancelacionesPacienteHtmlTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 12, 10, 12, 0);
    private static final String PELIGROSO = "<script>alert(1)</script>";

    private static RespuestaCancelacionesPaciente agenda(List<ResultadoCitaPaciente> pendientes,
                                                         List<ResultadoSolicitudCancelacion> canceladas) {
        return RespuestaCancelacionesPaciente.conAgenda(new ResultadoAgendaPaciente("PAC-3", pendientes, canceladas));
    }

    private static final ResultadoCitaPaciente CONSULTA = new ResultadoCitaPaciente("CITA-1", TipoCita.CONSULTA, FECHA,
            "MED-1", null, EstadoCita.PROGRAMADA);
    private static final ResultadoCitaPaciente PRUEBA = new ResultadoCitaPaciente("CITA-2",
            TipoCita.PRUEBA_DIAGNOSTICA, FECHA.plusDays(2), null, "TAC-1", EstadoCita.REPROGRAMADA);

    @Test
    @DisplayName("CE: el acceso tiene el formulario GET con el paciente rellenado")
    void acceso() {
        // Ejecutar
        String html = VistaCancelacionesPacienteHtml.acceso("PAC-3");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"get\" action=\"/cancelar-citas\">")),
                () -> assertTrue(html.contains("<label for=\"idPaciente\">")),
                () -> assertTrue(html.contains("value=\"PAC-3\"")));
    }

    @Test
    @DisplayName("CE: cada cita pendiente tiene su formulario POST con la cita, el paciente y el motivo")
    void pendientes() {
        // Ejecutar
        String html = VistaCancelacionesPacienteHtml.agenda("PAC-3", agenda(List.of(CONSULTA, PRUEBA), List.of()),
                null, null, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("<form method=\"post\" action=\"/cancelar-citas/solicitar\">")),
                () -> assertTrue(html.contains("name=\"idCita\" value=\"CITA-2\"")),
                () -> assertTrue(html.contains("name=\"idPaciente\" value=\"PAC-3\"")),
                () -> assertTrue(html.contains("<label for=\"motivo-2\">")),
                () -> assertTrue(html.contains("<td>10/12/2026 12:00</td><td>Consulta</td><td>MED-1</td>")),
                () -> assertTrue(html.contains("<td>Prueba diagnóstica</td><td>TAC-1</td><td>reprogramada</td>")),
                () -> assertTrue(html.contains("No tiene citas canceladas")));
    }

    @Test
    @DisplayName("CE: las canceladas salen como solicitudes finalizadas; las del centro sin motivo")
    void canceladas() {
        // Ejecutar
        String html = VistaCancelacionesPacienteHtml.agenda("PAC-3", agenda(List.of(), List.of(
                new ResultadoSolicitudCancelacion("CAN-1", "CITA-1", FECHA, FECHA.minusDays(1),
                        OrigenCancelacion.PACIENTE, "Viaje", null),
                new ResultadoSolicitudCancelacion("CAN-2", "CITA-2", FECHA, FECHA.minusDays(2),
                        OrigenCancelacion.ADMINISTRATIVO, null, null))), "Su cita ha quedado cancelada", null, null,
                null);
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No tiene citas pendientes")),
                () -> assertTrue(html.contains("<td>Usted</td><td>Viaje</td><td>Finalizada</td>")),
                () -> assertTrue(html.contains("<td>El centro</td><td>-</td><td>Finalizada</td>")),
                () -> assertTrue(html.contains("<p class=\"aviso\" role=\"status\">Su cita ha quedado cancelada</p>")));
    }

    @Test
    @DisplayName("ERR: un error al cancelar se muestra y conserva el motivo escrito en su cita, no en las demás")
    void errorConservaMotivo() {
        // Ejecutar
        String html = VistaCancelacionesPacienteHtml.agenda("PAC-3", agenda(List.of(CONSULTA, PRUEBA), List.of()),
                null, RespuestaCancelacionesPaciente.error(TipoError.CONFLICTO, "Ya pasó"), "CITA-2", "Mi motivo");
        // Comprobar
        assertAll(
                () -> assertTrue(html.contains("No se puede realizar la operación")),
                () -> assertTrue(html.contains("id=\"motivo-2\" name=\"motivo\" type=\"text\" value=\"Mi motivo\"")),
                () -> assertTrue(html.contains("id=\"motivo-1\" name=\"motivo\" type=\"text\" value=\"\"")));
    }

    @Test
    @DisplayName("ERR: si falla la agenda, muestra el error y el acceso para volver a intentarlo")
    void errorAgenda() {
        // Ejecutar
        String permisos = VistaCancelacionesPacienteHtml.agenda("ADMVO-1",
                RespuestaCancelacionesPaciente.error(TipoError.PERMISOS, "Solo pacientes"), null, null, null, null);
        String validacion = VistaCancelacionesPacienteHtml.agenda("PAC-3",
                RespuestaCancelacionesPaciente.error(TipoError.VALIDACION, "Falta"), null, null, null, null);
        // Comprobar
        assertAll(
                () -> assertTrue(permisos.contains("<p class=\"error\" role=\"alert\"><strong>Sin permisos:")),
                () -> assertTrue(permisos.contains("value=\"ADMVO-1\"")),
                () -> assertTrue(validacion.contains("Revise los datos")));
    }

    @Test
    @DisplayName("ERR: escapa el texto que viene del servidor y del usuario")
    void escapa() {
        // Ejecutar
        String html = VistaCancelacionesPacienteHtml.agenda(PELIGROSO, RespuestaCancelacionesPaciente.conAgenda(
                new ResultadoAgendaPaciente(PELIGROSO, List.of(new ResultadoCitaPaciente(PELIGROSO, TipoCita.CONSULTA,
                        FECHA, PELIGROSO, null, EstadoCita.PROGRAMADA)), List.of(new ResultadoSolicitudCancelacion(
                        "CAN-1", PELIGROSO, FECHA, FECHA, OrigenCancelacion.PACIENTE, PELIGROSO, null)))),
                PELIGROSO, RespuestaCancelacionesPaciente.error(TipoError.CONFLICTO, PELIGROSO), PELIGROSO, PELIGROSO);
        // Comprobar
        assertAll(
                () -> assertFalse(html.contains(PELIGROSO)),
                () -> assertTrue(html.contains("&lt;script&gt;")));
    }
}
