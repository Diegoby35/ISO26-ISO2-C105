package es.uclm.esi.iso2.cliente.web.administracion.huecos;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoAsignacionHueco;
import es.uclm.esi.iso2.servidor.administracion.huecos.ResultadoHuecosAgenda;

/**
 * Resultado o error devuelto a la vista por el controlador del CU30.
 */
public record RespuestaHuecosAgenda(
        ResultadoHuecosAgenda consulta,
        ResultadoAsignacionHueco asignacion,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaHuecosAgenda conConsulta(ResultadoHuecosAgenda consulta) {
        return new RespuestaHuecosAgenda(Objects.requireNonNull(consulta), null, null, null);
    }

    public static RespuestaHuecosAgenda conAsignacion(ResultadoAsignacionHueco asignacion) {
        return new RespuestaHuecosAgenda(null, Objects.requireNonNull(asignacion), null, null);
    }

    public static RespuestaHuecosAgenda error(TipoError tipo, String mensaje) {
        return new RespuestaHuecosAgenda(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
