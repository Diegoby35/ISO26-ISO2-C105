package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.LocalDate;
import java.time.LocalTime;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Hueco libre futuro en una agenda de realización, indicando si procede de una cancelación (CU30).
 */
public record HuecoDisponible(
        String idAgenda,
        String idSalaOEquipo,
        Modalidad modalidad,
        LocalDate fecha,
        LocalTime hora,
        int minutosPorHueco,
        boolean liberadoPorCancelacion) {
}
