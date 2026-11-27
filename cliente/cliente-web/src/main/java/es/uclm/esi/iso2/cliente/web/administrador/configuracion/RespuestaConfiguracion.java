package es.uclm.esi.iso2.cliente.web.administrador.configuracion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.configuracion.ResultadoConfiguracion;

/**
 * Lo que el controlador devuelve a la vista: la configuración que devuelve el servidor o un error comprensible.
 *
 * @param resultado resultado del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrador; null si fue correcta
 */
public record RespuestaConfiguracion(ResultadoConfiguracion resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaConfiguracion correcta(ResultadoConfiguracion resultado) {
        return new RespuestaConfiguracion(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaConfiguracion error(TipoError tipo, String mensaje) {
        return new RespuestaConfiguracion(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
