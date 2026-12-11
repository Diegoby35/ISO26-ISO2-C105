package es.uclm.esi.iso2.cliente.web.administracion.incidencias;

import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.incidencias.IncidenciaAdmision;
import es.uclm.esi.iso2.servidor.administracion.incidencias.ResultadoBandejaIncidencias;

/**
 * Resultado o error que el controlador del CU08 (Admisión) devuelve a la vista.
 *
 * @param bandeja      incidencias abiertas y cerradas, si se han consultado
 * @param cerrada      incidencia cerrada, si se ha cerrado una
 * @param error        tipo de error, o null si todo ha ido bien
 * @param mensajeError mensaje del servidor
 */
public record RespuestaIncidenciasAdmision(
        ResultadoBandejaIncidencias bandeja,
        IncidenciaAdmision cerrada,
        TipoError error,
        String mensajeError) {

    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaIncidenciasAdmision conBandeja(ResultadoBandejaIncidencias bandeja) {
        return new RespuestaIncidenciasAdmision(Objects.requireNonNull(bandeja), null, null, null);
    }

    public static RespuestaIncidenciasAdmision conCerrada(IncidenciaAdmision cerrada) {
        return new RespuestaIncidenciasAdmision(null, Objects.requireNonNull(cerrada), null, null);
    }

    public static RespuestaIncidenciasAdmision error(TipoError tipo, String mensaje) {
        return new RespuestaIncidenciasAdmision(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
