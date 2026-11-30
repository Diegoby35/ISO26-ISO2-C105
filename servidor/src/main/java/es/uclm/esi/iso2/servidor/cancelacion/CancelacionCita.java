package es.uclm.esi.iso2.servidor.cancelacion;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Registro de la cancelación de una cita (D-32). La cita no se borra (D-12): pasa a {@code CANCELADA} y este
 * registro guarda quién la canceló, cuándo, desde dónde y por qué, para la trazabilidad y para el CU04.
 *
 * @param id                   identificador del registro de cancelación
 * @param idCita               cita cancelada
 * @param idPaciente           paciente de la cita
 * @param fechaHoraCita        fecha y hora que tenía la cita cancelada
 * @param fechaHoraCancelacion momento en el que se canceló
 * @param idUsuario            usuario que la canceló (administrativo o paciente)
 * @param origen               quién la canceló
 * @param motivo               motivo indicado, obligatorio
 */
public record CancelacionCita(
        String id,
        String idCita,
        String idPaciente,
        LocalDateTime fechaHoraCita,
        LocalDateTime fechaHoraCancelacion,
        String idUsuario,
        OrigenCancelacion origen,
        String motivo) {

    public CancelacionCita {
        id = obligatorio(id, "El identificador de la cancelación es obligatorio");
        idCita = obligatorio(idCita, "El identificador de la cita es obligatorio");
        idPaciente = obligatorio(idPaciente, "El identificador del paciente es obligatorio");
        idUsuario = obligatorio(idUsuario, "El usuario que cancela es obligatorio");
        motivo = obligatorio(motivo, "El motivo de la cancelación es obligatorio");
        Objects.requireNonNull(fechaHoraCita, "La fecha de la cita es obligatoria");
        Objects.requireNonNull(fechaHoraCancelacion, "La fecha de la cancelación es obligatoria");
        Objects.requireNonNull(origen, "El origen de la cancelación es obligatorio");
    }

    private static String obligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.strip();
    }
}
