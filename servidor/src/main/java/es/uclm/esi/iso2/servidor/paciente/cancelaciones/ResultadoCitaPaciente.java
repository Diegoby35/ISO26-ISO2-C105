package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Cita pendiente en la agenda del paciente (CU04). Solo lleva datos de planificación que el paciente necesita
 * para acudir: tipo, fecha, médico o sala y estado. Ninguna información clínica (D-05).
 *
 * @param idCita        cita
 * @param tipo          consulta o prueba diagnóstica
 * @param fechaHora     fecha y hora de la cita
 * @param idDoctor      médico de la consulta, o null
 * @param idSalaOEquipo sala o equipo de la prueba, o null
 * @param estado        programada o reprogramada
 */
public record ResultadoCitaPaciente(
        String idCita,
        TipoCita tipo,
        LocalDateTime fechaHora,
        String idDoctor,
        String idSalaOEquipo,
        EstadoCita estado) {

    public ResultadoCitaPaciente {
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(tipo, "El tipo de cita es obligatorio");
        Objects.requireNonNull(fechaHora, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(estado, "El estado de la cita es obligatorio");
    }

    static ResultadoCitaPaciente desde(Cita cita) {
        return new ResultadoCitaPaciente(cita.getId(), cita.getTipo(), cita.getFechaHora(), cita.getIdDoctor(),
                cita.getIdSalaOEquipo(), cita.getEstado());
    }
}
