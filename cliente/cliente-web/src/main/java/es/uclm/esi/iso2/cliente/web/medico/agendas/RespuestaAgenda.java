package es.uclm.esi.iso2.cliente.web.medico.agendas;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.medico.agendas.ResultadoAgenda;

/**
 * Lo que el controlador devuelve a la vista: la agenda que devuelve el servidor o un error comprensible.
 *
 * @param agenda    agenda devuelta por el servidor; null si hubo error
 * @param tipoError tipo de error; null si fue correcta
 * @param mensaje   mensaje para el médico; null si fue correcta
 */
public record RespuestaAgenda(ResultadoAgenda agenda, TipoError tipoError, String mensaje) {

    /** Distingue los errores de permisos, de datos y de estado, para que la vista los presente distinto. */
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaAgenda correcta(ResultadoAgenda agenda) {
        return new RespuestaAgenda(Objects.requireNonNull(agenda), null, null);
    }

    public static RespuestaAgenda error(TipoError tipo, String mensaje) {
        return new RespuestaAgenda(null, Objects.requireNonNull(tipo), mensaje);
    }

    public boolean esCorrecta() {
        return agenda != null;
    }
}
