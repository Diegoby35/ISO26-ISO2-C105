package es.uclm.esi.iso2.servidor.administracion.incidencias;

import java.util.List;

/**
 * Bandeja de incidencias de Admisión (CU08).
 *
 * @param abiertas incidencias abiertas, de la más antigua a la más reciente (orden de atención)
 * @param cerradas incidencias cerradas, de la cerrada más recientemente a la más antigua
 */
public record ResultadoBandejaIncidencias(List<IncidenciaAdmision> abiertas, List<IncidenciaAdmision> cerradas) {

    public ResultadoBandejaIncidencias {
        abiertas = List.copyOf(abiertas);
        cerradas = List.copyOf(cerradas);
    }
}
