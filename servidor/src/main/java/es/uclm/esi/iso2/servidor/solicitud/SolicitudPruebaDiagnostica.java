package es.uclm.esi.iso2.servidor.solicitud;

import java.time.LocalDateTime;
import java.util.Objects;

/** Solicitud registrada, vinculada al paciente, al médico prescriptor y al tipo de prueba. */
public record SolicitudPruebaDiagnostica(
        String idSolicitud,
        String idPaciente,
        String idMedicoPrescriptor,
        String codigoTipoPrueba,
        String indicacionClinica,
        String justificacion,
        Prioridad prioridad,
        LocalDateTime fechaSolicitud,
        EstadoSolicitud estado) {

    /**
     * Copia de la solicitud con otro estado, para los casos de uso que la hacen avanzar
     * (citación, realización, informe, cancelación) sin reconstruir el record a mano.
     */
    public SolicitudPruebaDiagnostica conEstado(EstadoSolicitud nuevoEstado) {
        return new SolicitudPruebaDiagnostica(idSolicitud, idPaciente, idMedicoPrescriptor, codigoTipoPrueba,
                indicacionClinica, justificacion, prioridad, fechaSolicitud, Objects.requireNonNull(nuevoEstado));
    }
}
