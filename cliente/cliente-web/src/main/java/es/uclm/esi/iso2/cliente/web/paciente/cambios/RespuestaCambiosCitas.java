package es.uclm.esi.iso2.cliente.web.paciente.cambios;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoAgendaCambios;
import es.uclm.esi.iso2.servidor.paciente.cambios.ResultadoSolicitudCambio;

/**
 * Resultado o error que el controlador del CU03 devuelve a la vista.
 *
 * @param agenda       agenda del paciente, si se ha consultado
 * @param solicitud    solicitud registrada, si se ha pedido un cambio
 * @param error        tipo de error, o null si todo ha ido bien
 * @param mensajeError mensaje del servidor
 */
public record RespuestaCambiosCitas(
        ResultadoAgendaCambios agenda,
        ResultadoSolicitudCambio solicitud,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaCambiosCitas conAgenda(ResultadoAgendaCambios agenda) {
        return new RespuestaCambiosCitas(Objects.requireNonNull(agenda), null, null, null);
    }

    public static RespuestaCambiosCitas conSolicitud(ResultadoSolicitudCambio solicitud) {
        return new RespuestaCambiosCitas(null, Objects.requireNonNull(solicitud), null, null);
    }

    public static RespuestaCambiosCitas error(TipoError tipo, String mensaje) {
        return new RespuestaCambiosCitas(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
