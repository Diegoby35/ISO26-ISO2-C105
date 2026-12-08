package es.uclm.esi.iso2.cliente.web.administrador.actividad;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.actividad.ResultadoActividad;

/**
 * Lo que el controlador devuelve a la vista: los eventos que devuelve el servidor o un error comprensible.
 *
 * @param resultado resultado del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrador; null si fue correcta
 */
public record RespuestaActividad(ResultadoActividad resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaActividad correcta(ResultadoActividad resultado) {
        return new RespuestaActividad(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaActividad error(TipoError tipo, String mensaje) {
        return new RespuestaActividad(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
