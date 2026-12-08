package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;

/**
 * Cita activa y futura de un paciente que el administrativo puede cancelar (CU26). Solo lleva datos de
 * planificación, sin información clínica (D-05).
 */
public record ResultadoCitaCancelable(
        String idCita,
        String idPaciente,
        TipoCita tipo,
        LocalDateTime fechaHora,
        String idDoctor,
        String idSalaOEquipo,
        EstadoCita estado) {

    static ResultadoCitaCancelable desde(Cita cita) {
        return new ResultadoCitaCancelable(cita.getId(), cita.getIdPaciente(), cita.getTipo(), cita.getFechaHora(),
                cita.getIdDoctor(), cita.getIdSalaOEquipo(), cita.getEstado());
    }
}
