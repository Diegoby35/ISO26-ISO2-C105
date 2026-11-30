package es.uclm.esi.iso2.servidor.administracion.listaespera;

import java.time.LocalDateTime;

import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/**
 * DTO de salida inmutable con los datos de una entrada en lista de espera (CU28).
 */
public record ResultadoEntradaListaEspera(
        String idEntrada,
        String idPaciente,
        String idSolicitud,
        String codigoTipoPrueba,
        Prioridad prioridad,
        String observaciones,
        LocalDateTime fechaInclusion,
        EstadoEntradaListaEspera estado,
        boolean retirable,
        String aviso
) {
    public static ResultadoEntradaListaEspera desde(EntradaListaEspera entrada, String aviso) {
        return new ResultadoEntradaListaEspera(
                entrada.idEntrada(),
                entrada.idPaciente(),
                entrada.idSolicitud(),
                entrada.codigoTipoPrueba(),
                entrada.prioridad(),
                entrada.observaciones(),
                entrada.fechaInclusion(),
                entrada.estado(),
                entrada.estaActiva(),
                aviso
        );
    }
}
