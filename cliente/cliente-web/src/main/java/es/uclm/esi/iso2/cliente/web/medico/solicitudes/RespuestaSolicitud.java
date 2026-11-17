package es.uclm.esi.iso2.cliente.web.medico.solicitudes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.solicitudes.ResultadoSolicitud;

/**
 * Lo que el controlador devuelve a la vista: la confirmación del servidor o un error comprensible.
 *
 * @param resultado confirmación del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaSolicitud(ResultadoSolicitud resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos de los de datos, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION
    }

    public static RespuestaSolicitud correcta(ResultadoSolicitud resultado) {
        return new RespuestaSolicitud(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaSolicitud error(TipoError tipo, String mensaje) {
        return new RespuestaSolicitud(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
