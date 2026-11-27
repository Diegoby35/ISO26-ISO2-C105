package es.uclm.esi.iso2.cliente.web.medico.informes;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.informes.ResultadoInforme;

/**
 * Lo que el controlador del CU18 devuelve a la vista: la prueba con su informe que devuelve el servidor o
 * un error comprensible.
 *
 * @param resultado prueba devuelta por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaInforme(ResultadoInforme resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaInforme correcta(ResultadoInforme resultado) {
        return new RespuestaInforme(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaInforme error(TipoError tipo, String mensaje) {
        return new RespuestaInforme(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
