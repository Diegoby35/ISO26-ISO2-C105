package es.uclm.esi.iso2.servidor.auditoria;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Traza inmutable de un acceso a datos clínicos de un paciente (CU35, D-20). Es un {@code record}: una
 * vez creada no se puede modificar, y el repositorio no ofrece forma de borrarla.
 *
 * @param id          identificador de la traza
 * @param fechaHora   momento del acceso
 * @param casoDeUso   caso de uso desde el que se accedió (por ejemplo, "CU11")
 * @param idUsuario   usuario que hizo la petición; "(desconocido)" si no se indicó
 * @param idPaciente  paciente cuyos datos se tocaron; null si no se pudo saber (petición rechazada)
 * @param recurso     tipo de dato clínico
 * @param idRecurso   identificador del dato (solicitud, cita…); null si no llegó a existir o se desconoce
 * @param operacion   qué se hizo con el dato
 * @param resultado   si el acceso se permitió o se denegó por permisos
 */
public record AccesoClinico(
        String id,
        LocalDateTime fechaHora,
        String casoDeUso,
        String idUsuario,
        String idPaciente,
        TipoRecursoClinico recurso,
        String idRecurso,
        OperacionClinica operacion,
        ResultadoAcceso resultado) {

    /** Texto que se guarda cuando la petición no indicaba usuario. */
    public static final String USUARIO_DESCONOCIDO = "(desconocido)";

    public AccesoClinico {
        Objects.requireNonNull(id, "El identificador de la traza es obligatorio");
        Objects.requireNonNull(fechaHora, "La fecha y hora de la traza es obligatoria");
        Objects.requireNonNull(casoDeUso, "El caso de uso de la traza es obligatorio");
        Objects.requireNonNull(recurso, "El tipo de recurso es obligatorio");
        Objects.requireNonNull(operacion, "La operación es obligatoria");
        Objects.requireNonNull(resultado, "El resultado del acceso es obligatorio");
        idUsuario = (idUsuario == null || idUsuario.isBlank()) ? USUARIO_DESCONOCIDO : idUsuario.strip();
        idPaciente = (idPaciente == null || idPaciente.isBlank()) ? null : idPaciente.strip();
        idRecurso = (idRecurso == null || idRecurso.isBlank()) ? null : idRecurso.strip();
    }

    public boolean denegado() {
        return resultado == ResultadoAcceso.DENEGADO;
    }
}
