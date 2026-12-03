package es.uclm.esi.iso2.servidor.administrador.actividad;

import java.time.LocalDate;
import java.util.List;

import es.uclm.esi.iso2.servidor.actividad.EventoSistema;
import es.uclm.esi.iso2.servidor.actividad.ResultadoEvento;
import es.uclm.esi.iso2.servidor.actividad.TipoEventoSistema;

/**
 * Resultado de la consulta de la auditoría del sistema: los eventos que cumplen los filtros, del más
 * reciente al más antiguo. La lista no se puede modificar.
 *
 * @param idUsuario usuario del filtro, sin espacios, o null
 * @param desde     primer día del filtro, o null
 * @param hasta     último día del filtro, o null
 * @param tipo      tipo de evento del filtro, o null
 * @param eventos   eventos encontrados
 */
public record ResultadoActividad(String idUsuario, LocalDate desde, LocalDate hasta, TipoEventoSistema tipo,
                                 List<EventoSistema> eventos) {

    public ResultadoActividad {
        eventos = List.copyOf(eventos);
    }

    /** Número de eventos denegados, para destacarlos en la pantalla. */
    public long eventosDenegados() {
        return contar(ResultadoEvento.DENEGADO);
    }

    /** Número de eventos fallidos, para destacarlos en la pantalla. */
    public long eventosFallidos() {
        return contar(ResultadoEvento.FALLIDO);
    }

    private long contar(ResultadoEvento resultado) {
        return eventos.stream().filter(e -> e.resultado() == resultado).count();
    }
}
