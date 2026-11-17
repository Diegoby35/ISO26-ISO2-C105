package es.uclm.esi.iso2.cliente.web.administracion.citas;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.citas.ResultadoCita;

/**
 * Lo que el controlador devuelve a la vista: las citas que devuelve el servidor (una tras una operación,
 * varias al consultar el historial) o un error comprensible.
 *
 * @param citas     citas devueltas por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrativo; null si fue correcta
 */
public record RespuestaCitas(List<ResultadoCita> citas, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    /** Resultado de una operación sobre una cita. */
    public static RespuestaCitas correcta(ResultadoCita cita) {
        return new RespuestaCitas(List.of(Objects.requireNonNull(cita)), null, null);
    }

    /** Resultado de una consulta de varias citas (puede estar vacía). */
    public static RespuestaCitas correcta(List<ResultadoCita> citas) {
        return new RespuestaCitas(List.copyOf(citas), null, null);
    }

    public static RespuestaCitas error(TipoError tipo, String mensaje) {
        return new RespuestaCitas(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return citas != null;
    }
}
