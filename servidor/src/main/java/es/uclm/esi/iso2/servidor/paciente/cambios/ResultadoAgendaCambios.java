package es.uclm.esi.iso2.servidor.paciente.cambios;

import java.util.List;
import java.util.Objects;

/**
 * Agenda del paciente en el CU03: sus citas pendientes, de la más próxima a la más lejana, y sus solicitudes de
 * cambio, de la más reciente a la más antigua.
 *
 * @param idPaciente  paciente
 * @param citas       citas programadas o reprogramadas que todavía no han llegado
 * @param solicitudes solicitudes de cambio del paciente, con su estado
 */
public record ResultadoAgendaCambios(
        String idPaciente,
        List<CitaCambiable> citas,
        List<ResultadoSolicitudCambio> solicitudes) {

    public ResultadoAgendaCambios {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        citas = List.copyOf(citas);
        solicitudes = List.copyOf(solicitudes);
    }
}
