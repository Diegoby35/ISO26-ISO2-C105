package es.uclm.esi.iso2.cliente.web.paciente.encuestas;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoEncuestas;
import es.uclm.esi.iso2.servidor.paciente.encuestas.ResultadoRespuestaEncuesta;

/**
 * Resultado o error que el controlador del CU09 devuelve a la vista.
 *
 * @param encuestas    pruebas del paciente con su encuesta, si se han consultado
 * @param respuesta    respuesta registrada, si se ha respondido
 * @param error        tipo de error, o null si todo ha ido bien
 * @param mensajeError mensaje del servidor
 */
public record RespuestaEncuestas(
        ResultadoEncuestas encuestas,
        ResultadoRespuestaEncuesta respuesta,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaEncuestas conEncuestas(ResultadoEncuestas encuestas) {
        return new RespuestaEncuestas(Objects.requireNonNull(encuestas), null, null, null);
    }

    public static RespuestaEncuestas conRespuesta(ResultadoRespuestaEncuesta respuesta) {
        return new RespuestaEncuestas(null, Objects.requireNonNull(respuesta), null, null);
    }

    public static RespuestaEncuestas error(TipoError tipo, String mensaje) {
        return new RespuestaEncuestas(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
