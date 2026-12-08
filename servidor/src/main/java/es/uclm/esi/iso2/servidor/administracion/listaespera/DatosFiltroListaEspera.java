package es.uclm.esi.iso2.servidor.administracion.listaespera;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Criterios opcionales para filtrar la consulta de la lista de espera (CU28).
 */
public record DatosFiltroListaEspera(
        String idPaciente,
        String codigoTipoPrueba,
        Prioridad prioridad
) {
    public static DatosFiltroListaEspera sinFiltros() {
        return new DatosFiltroListaEspera(null, null, null);
    }
}
