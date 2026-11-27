package es.uclm.esi.iso2.cliente.web.administracion.agendas;

import java.util.List;
import java.util.Objects;

import es.uclm.esi.iso2.servidor.administracion.agendas.ResultadoEventoAgenda;

/**
 * Resultado o error devuelto a la vista por el controlador del CU27.
 */
public record RespuestaAgendaDiaria(
        List<ResultadoEventoAgenda> eventos,
        ResultadoEventoAgenda evento,
        TipoError error,
        String mensajeError
) {
    public enum TipoError {
        PERMISOS,
        VALIDACION,
        CONFLICTO
    }

    public static RespuestaAgendaDiaria lista(List<ResultadoEventoAgenda> eventos) {
        return new RespuestaAgendaDiaria(Objects.requireNonNull(eventos), null, null, null);
    }

    public static RespuestaAgendaDiaria detalle(ResultadoEventoAgenda evento) {
        return new RespuestaAgendaDiaria(null, Objects.requireNonNull(evento), null, null);
    }

    public static RespuestaAgendaDiaria error(TipoError tipo, String mensaje) {
        return new RespuestaAgendaDiaria(null, null, Objects.requireNonNull(tipo), mensaje == null ? "" : mensaje);
    }

    public boolean esCorrecta() {
        return error == null;
    }
}
