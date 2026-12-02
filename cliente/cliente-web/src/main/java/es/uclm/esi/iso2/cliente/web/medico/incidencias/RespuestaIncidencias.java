package es.uclm.esi.iso2.cliente.web.medico.incidencias;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.incidencias.ResultadoIncidencias;

/**
 * Lo que el controlador del CU21 devuelve a la vista: la prueba con sus incidencias que devuelve el servidor o
 * un error comprensible.
 *
 * @param resultado prueba devuelta por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaIncidencias(ResultadoIncidencias resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaIncidencias correcta(ResultadoIncidencias resultado) {
        return new RespuestaIncidencias(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaIncidencias error(TipoError tipo, String mensaje) {
        return new RespuestaIncidencias(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
