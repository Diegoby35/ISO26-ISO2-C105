package es.uclm.esi.iso2.cliente.web.medico.estadisticas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.EsperaPorPrioridad;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenAdherencia;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.ResumenSolicitudes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.ResultadoEstadisticasSolicitudes.UsoTipoPrueba;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/** Estadísticas fijas para los tests del cliente del CU22, sin pasar por el servidor. */
final class EstadisticasDePrueba {

    private EstadisticasDePrueba() {
    }

    static ResultadoEstadisticasSolicitudes estadisticas() {
        return estadisticas(List.of(new UsoTipoPrueba("TAC-ABD", "TAC abdominal", Modalidad.TAC, 3, 2, 1),
                new UsoTipoPrueba("=RETIRADA", "=RETIRADA", null, 1, 0, 0)), null, null);
    }

    static ResultadoEstadisticasSolicitudes estadisticas(List<UsoTipoPrueba> uso, String tipo, Prioridad prioridad) {
        return new ResultadoEstadisticasSolicitudes(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 9), tipo,
                prioridad, LocalDateTime.of(2026, 12, 9, 10, 30), new ResumenSolicitudes(1, 2, 3, 4, 5),
                List.of(new EsperaPorPrioridad(Prioridad.URGENTE, 4, 3, 1.5, 2, 2.25, 1, 3.0, 3),
                        new EsperaPorPrioridad(Prioridad.PREFERENTE, 0, 0, 0, 0, 0, 0, 0, 0),
                        new EsperaPorPrioridad(Prioridad.ORDINARIA, 11, 5, 12.0, 4, 20.0, 2, 7.5, 10)),
                uso, new ResumenAdherencia(2, 4, 3));
    }
}
