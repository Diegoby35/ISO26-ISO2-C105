package es.uclm.esi.iso2.servidor.medico.agendas;

import java.time.LocalDate;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;

/**
 * Filtros que envía el cliente para consultar las agendas de realización (CU17, D-18).
 * Todos son opcionales: un campo vacío (null o en blanco) no filtra.
 *
 * @param desde            primera fecha que se consulta; si es null, hoy
 * @param hasta            última fecha que se consulta; si es null, sin límite
 * @param modalidad        modalidad de imagen de la sala o equipo
 * @param codigoTipoPrueba código del tipo de prueba del catálogo; se traduce a su modalidad
 * @param idSalaOEquipo    sala o equipo concreto
 */
public record DatosConsultaAgendas(
        LocalDate desde,
        LocalDate hasta,
        Modalidad modalidad,
        String codigoTipoPrueba,
        String idSalaOEquipo) {

    /** Consulta sin ningún filtro: todas las agendas disponibles de hoy en adelante. */
    public static DatosConsultaAgendas sinFiltros() {
        return new DatosConsultaAgendas(null, null, null, null, null);
    }
}
