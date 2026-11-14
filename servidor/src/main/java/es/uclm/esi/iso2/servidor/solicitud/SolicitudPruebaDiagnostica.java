package es.uclm.esi.iso2.servidor.solicitud;

import java.time.LocalDateTime;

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
}
