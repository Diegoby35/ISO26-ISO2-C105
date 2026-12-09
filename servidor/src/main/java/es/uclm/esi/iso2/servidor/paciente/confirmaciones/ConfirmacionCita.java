package es.uclm.esi.iso2.servidor.paciente.confirmaciones;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;

/**
 * Confirmación de una cita por su paciente (CU02, D-45). No cambia el estado de la {@link Cita} compartida: se
 * guarda aparte, con la fecha y hora que el paciente confirmó.
 *
 * @param idCita        cita confirmada
 * @param idPaciente    paciente que la confirma (el dueño de la cita)
 * @param fechaHoraCita fecha y hora de la cita en el momento de confirmarla
 * @param confirmadaEn  momento de la confirmación
 */
public record ConfirmacionCita(
        String idCita,
        String idPaciente,
        LocalDateTime fechaHoraCita,
        LocalDateTime confirmadaEn) {

    public ConfirmacionCita {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        Objects.requireNonNull(fechaHoraCita, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(confirmadaEn, "El momento de la confirmación es obligatorio");
    }

    /**
     * Una confirmación vale mientras la cita siga pendiente (programada o reprogramada) y a la misma hora que se
     * confirmó. Si se reprograma (CU25), se cancela (CU04, CU26) o se realiza (CU20), deja de valer y el paciente
     * tiene que confirmar la cita nueva.
     *
     * @param cita cita actual del repositorio compartido
     * @return true si esta confirmación es de esa cita y sigue valiendo
     */
    public boolean vigentePara(Cita cita) {
        return cita != null
                && idCita.equals(cita.getId())
                && (cita.getEstado() == EstadoCita.PROGRAMADA || cita.getEstado() == EstadoCita.REPROGRAMADA)
                && fechaHoraCita.equals(cita.getFechaHora());
    }
}
