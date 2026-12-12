package es.uclm.esi.iso2.cliente.web.administrador.integraciones;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.integraciones.ResultadoIntegraciones;

/**
 * Lo que el controlador devuelve a la vista: la situación que devuelve el servidor o un error comprensible.
 *
 * @param resultado resultado del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrador; null si fue correcta
 */
public record RespuestaIntegraciones(ResultadoIntegraciones resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos y de datos, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION
    }

    public static RespuestaIntegraciones correcta(ResultadoIntegraciones resultado) {
        return new RespuestaIntegraciones(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaIntegraciones error(TipoError tipo, String mensaje) {
        return new RespuestaIntegraciones(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
