package es.uclm.esi.iso2.cliente.web.paciente.confirmaciones;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoAgendaConfirmaciones;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ResultadoConfirmacion;

/**
 * Resultado o error que el controlador del CU02 devuelve a la vista.
 *
 * @param agenda       agenda del paciente, si se ha consultado
 * @param confirmacion resultado de confirmar, si se ha confirmado
 * @param error        tipo de error, o null si todo ha ido bien
 * @param mensajeError mensaje del servidor
 */
public record RespuestaConfirmacionCitas(
        ResultadoAgendaConfirmaciones agenda,
        ResultadoConfirmacion confirmacion,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaConfirmacionCitas conAgenda(ResultadoAgendaConfirmaciones agenda) {
        return new RespuestaConfirmacionCitas(Objects.requireNonNull(agenda), null, null, null);
    }

    public static RespuestaConfirmacionCitas conConfirmacion(ResultadoConfirmacion confirmacion) {
        return new RespuestaConfirmacionCitas(null, Objects.requireNonNull(confirmacion), null, null);
    }

    public static RespuestaConfirmacionCitas error(TipoError tipo, String mensaje) {
        return new RespuestaConfirmacionCitas(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
