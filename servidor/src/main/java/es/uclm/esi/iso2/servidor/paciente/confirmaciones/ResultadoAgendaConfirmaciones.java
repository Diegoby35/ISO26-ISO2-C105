package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.util.List;
import java.util.Objects;

/**
 * Agenda del paciente en el CU02: sus citas pendientes (programadas o reprogramadas y todavía por llegar), de la
 * más próxima a la más lejana, cada una con su confirmación.
 *
 * @param idPaciente paciente
 * @param citas      citas pendientes, confirmadas o no
 */
public record ResultadoAgendaConfirmaciones(String idPaciente, List<CitaConfirmable> citas) {

    public ResultadoAgendaConfirmaciones {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        citas = List.copyOf(citas);
    }

    /** @return las citas que todavía puede confirmar */
    public List<CitaConfirmable> porConfirmar() {
        return citas.stream().filter(cita -> !cita.confirmada()).toList();
    }

    /** @return las citas que ya ha confirmado */
    public List<CitaConfirmable> confirmadas() {
        return citas.stream().filter(CitaConfirmable::confirmada).toList();
    }
}
