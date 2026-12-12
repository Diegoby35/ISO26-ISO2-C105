package es.uclm.esi.iso2.servidor.medico.estadisticas;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Filtros del CU22 (D-51). El periodo es obligatorio y se aplica a la fecha de la solicitud (los dos días
 * incluidos); el tipo de prueba y la prioridad son opcionales: null significa "todos".
 */
public record DatosFiltroEstadisticas(LocalDate desde, LocalDate hasta, String codigoTipoPrueba, Prioridad prioridad) {
}
