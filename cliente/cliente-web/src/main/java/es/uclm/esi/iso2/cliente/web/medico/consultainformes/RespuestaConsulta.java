package es.uclm.esi.iso2.cliente.web.medico.consultainformes;

import java.util.Objects;

/**
 * Respuesta del servidor a una operación del CU19, tal y como la usa la vista: o el resultado, o el tipo de error
 * con su mensaje.
 *
 * @param <T>       tipo del resultado
 * @param resultado resultado de la operación; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje del servidor; null si fue correcta
 */
public record RespuestaConsulta<T>(T resultado, TipoError tipoError, String mensaje) {

    /** Tipos de error que distingue la vista. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static <T> RespuestaConsulta<T> correcta(T resultado) {
        return new RespuestaConsulta<>(Objects.requireNonNull(resultado), null, null);
    }

    public static <T> RespuestaConsulta<T> error(TipoError tipo, String mensaje) {
        return new RespuestaConsulta<>(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
