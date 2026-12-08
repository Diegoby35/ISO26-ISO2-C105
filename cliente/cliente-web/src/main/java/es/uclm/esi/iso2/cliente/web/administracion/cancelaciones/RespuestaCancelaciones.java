package es.uclm.esi.iso2.cliente.web.administracion.cancelaciones;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCancelacion;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.ResultadoCitasPaciente;

/**
 * Resultado o error que el controlador del CU26 devuelve a la vista.
 */
public record RespuestaCancelaciones(
        ResultadoCitasPaciente citas,
        ResultadoCancelacion cancelacion,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaCancelaciones conCitas(ResultadoCitasPaciente citas) {
        return new RespuestaCancelaciones(Objects.requireNonNull(citas), null, null, null);
    }

    public static RespuestaCancelaciones conCancelacion(ResultadoCancelacion cancelacion) {
        return new RespuestaCancelaciones(null, Objects.requireNonNull(cancelacion), null, null);
    }

    public static RespuestaCancelaciones error(TipoError tipo, String mensaje) {
        return new RespuestaCancelaciones(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
