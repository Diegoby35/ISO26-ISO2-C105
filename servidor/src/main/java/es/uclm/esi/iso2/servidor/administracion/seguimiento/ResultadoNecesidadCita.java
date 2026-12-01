package es.uclm.esi.iso2.servidor.administracion.seguimiento;

import java.time.LocalDate;
import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.necesidadcita.EstadoNecesidadCita;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCita;

/**
 * Una necesidad de cita de seguimiento tal y como la ve admisión (CU13). No trae el motivo clínico ni las
 * observaciones de la prescripción: admisión solo necesita saber qué prueba y de quién (D-05).
 */
public record ResultadoNecesidadCita(
        String idNecesidad,
        String idPrescripcion,
        String idPaciente,
        String codigoTipoPrueba,
        int numeroRevision,
        LocalDate fechaPrevista,
        LocalDateTime fechaGeneracion,
        EstadoNecesidadCita estado) {

    static ResultadoNecesidadCita desde(NecesidadCita n) {
        return new ResultadoNecesidadCita(n.idNecesidad(), n.idPrescripcion(), n.idPaciente(),
                n.codigoTipoPrueba(), n.numeroRevision(), n.fechaPrevista(), n.fechaGeneracion(), n.estado());
    }
}
