package es.uclm.esi.iso2.servidor.administracion.cancelaciones;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;

/**
 * Cancelación registrada de una cita (CU26), con un aviso para mostrar tras cancelar.
 */
public record ResultadoCancelacion(
        String idCancelacion,
        String idCita,
        String idPaciente,
        LocalDateTime fechaHoraCita,
        LocalDateTime fechaHoraCancelacion,
        String idUsuario,
        OrigenCancelacion origen,
        String motivo,
        String aviso) {

    static ResultadoCancelacion desde(CancelacionCita cancelacion, String aviso) {
        return new ResultadoCancelacion(cancelacion.id(), cancelacion.idCita(), cancelacion.idPaciente(),
                cancelacion.fechaHoraCita(), cancelacion.fechaHoraCancelacion(), cancelacion.idUsuario(),
                cancelacion.origen(), cancelacion.motivo(), aviso);
    }
}
