package es.uclm.esi.iso2.cliente.web.administrador.estadisticas;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.estadisticas.ResultadoEstadisticasGlobales;

/** Resultado agregado para la vista del CU37, o un error comprensible para el administrador. */
public record RespuestaEstadisticasGlobales(ResultadoEstadisticasGlobales resultado, TipoError tipoError,
                                            String mensaje) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaEstadisticasGlobales correcta(ResultadoEstadisticasGlobales resultado) {
        return new RespuestaEstadisticasGlobales(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaEstadisticasGlobales error(TipoError tipo, String mensaje) {
        return new RespuestaEstadisticasGlobales(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
