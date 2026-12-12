package es.uclm.esi.iso2.cliente.web.administracion.informes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.CargaMedico;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.IncidenciaOperativa;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.OcupacionAgenda;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenCancelaciones;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenCitas;
import es.uclm.esi.iso2.servidor.administracion.informes.ResultadoInformeOperativo.ResumenEsperas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;

/** Informe operativo fijo para las pruebas del cliente del CU31. */
final class InformeDePrueba {

    static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    static final LocalDate HASTA = LocalDate.of(2026, 12, 9);

    private InformeDePrueba() {
    }

    static ResultadoInformeOperativo informe() {
        return informe("MED-1", "SALA-ECO-1");
    }

    static ResultadoInformeOperativo informe(String medico, String sala) {
        return new ResultadoInformeOperativo(DESDE, HASTA, null, null, LocalDateTime.of(2026, 12, 9, 10, 0),
                new ResumenCitas(2, 3, 1), List.of(new CargaMedico(medico, 1, 2, 1, 4)),
                List.of(new OcupacionAgenda("AG-1", sala, Modalidad.ECOGRAFIA, "MED-2", HASTA, 4, 1, 2)),
                new ResumenCancelaciones(1, 0, 0),
                new ResumenEsperas(2, 5.5, 9, Map.of(Prioridad.URGENTE, 1, Prioridad.ORDINARIA, 1), 3, 7.25),
                List.of(new IncidenciaOperativa(HASTA.atTime(9, 10), sala, TipoIncidencia.TECNICA,
                        GravedadIncidencia.LEVE)));
    }

    static ResultadoInformeOperativo vacio() {
        return new ResultadoInformeOperativo(DESDE, HASTA, "MED-9", "TAC-ABD", LocalDateTime.of(2026, 12, 9, 10, 0),
                new ResumenCitas(0, 0, 0), List.of(), List.of(), new ResumenCancelaciones(0, 0, 0),
                new ResumenEsperas(0, 0, 0, Map.of(), 0, 0), List.of());
    }
}
