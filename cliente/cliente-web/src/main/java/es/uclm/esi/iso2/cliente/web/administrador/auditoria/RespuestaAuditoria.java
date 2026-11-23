package es.uclm.esi.iso2.cliente.web.administrador.auditoria;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administrador.auditoria.ResultadoAuditoria;

/**
 * Lo que el controlador devuelve a la vista: las trazas que devuelve el servidor o un error comprensible.
 *
 * @param resultado resultado del servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el administrador; null si fue correcta
 */
public record RespuestaAuditoria(ResultadoAuditoria resultado, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaAuditoria correcta(ResultadoAuditoria resultado) {
        return new RespuestaAuditoria(Objects.requireNonNull(resultado), null, null);
    }

    public static RespuestaAuditoria error(TipoError tipo, String mensaje) {
        return new RespuestaAuditoria(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return resultado != null;
    }
}
