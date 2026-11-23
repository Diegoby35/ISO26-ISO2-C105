package es.uclm.esi.iso2.cliente.web.medico.realizacion;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.realizacion.ResultadoRealizacion;

/**
 * Lo que el controlador del CU20 devuelve a la vista: la cita con su realización que devuelve el servidor
 * o un error comprensible.
 *
 * @param resultado cita devuelta por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaRealizacion(ResultadoRealizacion resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaRealizacion correcta(ResultadoRealizacion resultado) {
        return new RespuestaRealizacion(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaRealizacion error(TipoError tipo, String mensaje) {
        return new RespuestaRealizacion(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
