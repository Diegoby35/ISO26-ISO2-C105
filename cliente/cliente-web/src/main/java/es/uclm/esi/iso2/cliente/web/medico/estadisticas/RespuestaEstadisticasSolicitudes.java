package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;

/**
 * Resultado o error que el controlador del CU22 devuelve a la vista.
 */
public record RespuestaEstadisticasSolicitudes(ResultadoEstadisticasSolicitudes estadisticas, TipoError error,
                                               String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaEstadisticasSolicitudes correcta(ResultadoEstadisticasSolicitudes estadisticas) {
        return new RespuestaEstadisticasSolicitudes(Objects.requireNonNull(estadisticas), null, null);
    }

    public static RespuestaEstadisticasSolicitudes error(TipoError tipo, String mensaje) {
        return new RespuestaEstadisticasSolicitudes(null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
