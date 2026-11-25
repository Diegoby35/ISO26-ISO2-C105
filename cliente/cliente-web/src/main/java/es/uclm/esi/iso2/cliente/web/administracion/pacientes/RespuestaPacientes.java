package es.uclm.esi.iso2.cliente.web.administracion.pacientes;

import java.util.Objects;

/**
 * Lo que el controlador devuelve a la vista: el resultado del servidor o un error comprensible.
 *
 * @param <T>       resultado de la operación (el listado o la ficha de un paciente)
 * @param resultado resultado del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrativo; null si fue correcta
 */
public record RespuestaPacientes<T>(T resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static <T> RespuestaPacientes<T> correcta(T resultado) {
        return new RespuestaPacientes<>(Objects.requireNonNull(resultado), null, null);
    }

    public static <T> RespuestaPacientes<T> error(TipoError tipo, String mensaje) {
        return new RespuestaPacientes<>(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
