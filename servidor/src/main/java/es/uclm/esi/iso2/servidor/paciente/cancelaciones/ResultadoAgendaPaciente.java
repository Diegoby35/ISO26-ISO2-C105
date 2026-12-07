package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import java.util.List;
import java.util.Objects;

/**
 * Agenda del paciente para el CU04: citas pendientes que puede cancelar y solicitudes de cancelación ya
 * finalizadas.
 *
 * @param idPaciente   paciente
 * @param pendientes   citas programadas o reprogramadas futuras, de la más próxima a la más lejana
 * @param canceladas   citas canceladas (por él o por el administrativo), de la más reciente a la más antigua
 */
public record ResultadoAgendaPaciente(
        String idPaciente,
        List<ResultadoCitaPaciente> pendientes,
        List<ResultadoSolicitudCancelacion> canceladas) {

    public ResultadoAgendaPaciente {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        pendientes = List.copyOf(pendientes);
        canceladas = List.copyOf(canceladas);
    }
}
