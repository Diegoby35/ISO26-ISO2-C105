package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Hueco libre futuro en una agenda de realización, con las entradas elegibles para ese horario (CU30).
 */
public record HuecoDisponible(
        String idAgenda,
        String idSalaOEquipo,
        Modalidad modalidad,
        LocalDate fecha,
        LocalTime hora,
        int minutosPorHueco,
        boolean liberadoPorCancelacion,
        List<EntradaEsperandoHueco> entradasSugeridas) {

    public HuecoDisponible {
        entradasSugeridas = entradasSugeridas == null ? List.of() : List.copyOf(entradasSugeridas);
    }
}
