package es.uclm.esi.iso2.cliente.web.paciente.cancelaciones;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoAgendaPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ResultadoSolicitudCancelacion;

/**
 * Resultado o error que el controlador del CU04 devuelve a la vista.
 */
public record RespuestaCancelacionesPaciente(
        ResultadoAgendaPaciente agenda,
        ResultadoSolicitudCancelacion solicitud,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaCancelacionesPaciente conAgenda(ResultadoAgendaPaciente agenda) {
        return new RespuestaCancelacionesPaciente(Objects.requireNonNull(agenda), null, null, null);
    }

    public static RespuestaCancelacionesPaciente conSolicitud(ResultadoSolicitudCancelacion solicitud) {
        return new RespuestaCancelacionesPaciente(null, Objects.requireNonNull(solicitud), null, null);
    }

    public static RespuestaCancelacionesPaciente error(TipoError tipo, String mensaje) {
        return new RespuestaCancelacionesPaciente(null, null, Objects.requireNonNull(tipo),
                mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
