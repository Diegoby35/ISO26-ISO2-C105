package es.uclm.esi.iso2.servidor.administracion.huecos;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * Entrada activa de lista de espera elegible para asignación manual a un hueco (CU30).
 */
public record EntradaEsperandoHueco(
        String idEntrada,
        String idPaciente,
        String idSolicitud,
        String codigoTipoPrueba,
        Modalidad modalidad,
        Prioridad prioridad,
        LocalDateTime fechaInclusion,
        String observaciones) {
}
