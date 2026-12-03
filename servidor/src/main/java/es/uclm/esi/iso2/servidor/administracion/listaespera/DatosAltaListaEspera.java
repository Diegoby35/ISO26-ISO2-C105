package es.uclm.esi.iso2.servidor.administracion.listaespera;

import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Datos de entrada para incluir una solicitud diagnóstica en la lista de espera (CU28).
 */
public record DatosAltaListaEspera(
        String idPaciente,
        String idSolicitud,
        Prioridad prioridad,
        String observaciones
) {}
