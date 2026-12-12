package es.uclm.esi.iso2.cliente.web.paciente.incidencias;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.ResultadoIncidenciasPaciente;

/**
 * Resultado o error que el controlador del CU08 (paciente) devuelve a la vista.
 *
 * @param consulta     citas e incidencias del paciente, si se han consultado
 * @param incidencia   incidencia comunicada, si se ha comunicado una
 * @param error        tipo de error, o null si todo ha ido bien
 * @param mensajeError mensaje del servidor
 */
public record RespuestaIncidenciasPaciente(
        ResultadoIncidenciasPaciente consulta,
        ResultadoIncidenciaPaciente incidencia,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaIncidenciasPaciente conConsulta(ResultadoIncidenciasPaciente consulta) {
        return new RespuestaIncidenciasPaciente(Objects.requireNonNull(consulta), null, null, null);
    }

    public static RespuestaIncidenciasPaciente conIncidencia(ResultadoIncidenciaPaciente incidencia) {
        return new RespuestaIncidenciasPaciente(null, Objects.requireNonNull(incidencia), null, null);
    }

    public static RespuestaIncidenciasPaciente error(TipoError tipo, String mensaje) {
        return new RespuestaIncidenciasPaciente(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
