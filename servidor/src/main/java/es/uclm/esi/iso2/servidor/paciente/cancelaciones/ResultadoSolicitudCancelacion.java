package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import java.time.LocalDateTime;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;

/**
 * Solicitud de cancelación finalizada, tal como la ve el paciente (CU04, D-40). Las solicitudes se resuelven en
 * el momento, así que todas están finalizadas: la cita ya está cancelada.
 *
 * @param idCancelacion        registro de la cancelación
 * @param idCita               cita cancelada
 * @param fechaHoraCita        fecha y hora que tenía la cita
 * @param fechaHoraCancelacion cuándo se canceló
 * @param origen               si la canceló el propio paciente o el personal administrativo (CU26)
 * @param motivo               motivo, solo si la canceló el paciente; null si la canceló el administrativo
 * @param aviso                confirmación para el paciente tras solicitarla, o null en la agenda
 */
public record ResultadoSolicitudCancelacion(
        String idCancelacion,
        String idCita,
        LocalDateTime fechaHoraCita,
        LocalDateTime fechaHoraCancelacion,
        OrigenCancelacion origen,
        String motivo,
        String aviso) {

    public ResultadoSolicitudCancelacion {
        Objects.requireNonNull(idCancelacion, "La cancelación es obligatoria");
        Objects.requireNonNull(idCita, "La cita es obligatoria");
        Objects.requireNonNull(origen, "El origen es obligatorio");
    }

    /**
     * El motivo que escribió el administrativo es una nota interna del CU26 y no se envía al paciente (D-05).
     */
    static ResultadoSolicitudCancelacion desde(CancelacionCita cancelacion, String aviso) {
        return new ResultadoSolicitudCancelacion(cancelacion.id(), cancelacion.idCita(), cancelacion.fechaHoraCita(),
                cancelacion.fechaHoraCancelacion(), cancelacion.origen(),
                cancelacion.origen() == OrigenCancelacion.PACIENTE ? cancelacion.motivo() : null, aviso);
    }
}
