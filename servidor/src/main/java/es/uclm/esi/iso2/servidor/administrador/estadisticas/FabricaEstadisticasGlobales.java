package es.uclm.esi.iso2.servidor.administrador.estadisticas;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import es.uclm.esi.iso2.servidor.Rol;
import es.uclm.esi.iso2.servidor.administrador.auditoria.ControlAccesoAdministradorEnMemoria;
import es.uclm.esi.iso2.servidor.administrador.auditoria.IControlAccesoAdministrador;
import es.uclm.esi.iso2.servidor.administrador.reportes.FabricaReportesUso;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/** Ensambla el servicio CU37 sobre los repositorios compartidos, sin crear datos en la aplicación. */
public final class FabricaEstadisticasGlobales {

    public static final String ADMINISTRADOR_EJEMPLO = FabricaReportesUso.ADMINISTRADOR_EJEMPLO;

    private FabricaEstadisticasGlobales() {
    }

    public static IEstadisticasGlobalesService crear(ISolicitudRepository solicitudes, ICitaRepository citas,
                                                     ICatalogoPruebas catalogo, Clock reloj) {
        IControlAccesoAdministrador controlAcceso =
                new ControlAccesoAdministradorEnMemoria(Set.of(ADMINISTRADOR_EJEMPLO));
        return new EstadisticasGlobalesServiceImpl(controlAcceso, solicitudes, citas, catalogo,
                FabricaReportesUso.rolesDeEjemplo(), reloj);
    }

    public static IEstadisticasGlobalesService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(Clock.systemDefaultZone());
    }

    public static IEstadisticasGlobalesService crearConDatosDeEjemplo(Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU37-1", "PAC-1", "MED-1", "RX-TORAX",
                "Indicación ficticia", "Justificación ficticia", Prioridad.ORDINARIA,
                hoy.minusMonths(1).atTime(9, 0), EstadoSolicitud.REALIZADA));
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU37-2", "PAC-2", "MED-2", "TAC-ABD",
                "Indicación ficticia", "Justificación ficticia", Prioridad.PREFERENTE,
                hoy.minusDays(4).atTime(10, 0), EstadoSolicitud.PENDIENTE));
        solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-CU37-3", "PAC-3", "MED-1", "ECO-ABD",
                "Indicación ficticia", "Justificación ficticia", Prioridad.URGENTE,
                hoy.minusDays(2).atTime(11, 0), EstadoSolicitud.CANCELADA));
        citas.guardar(new Cita("CITA-CU37-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                hoy.minusMonths(1).atTime(10, 0), EstadoCita.REALIZADA, "SOL-CU37-1"));
        citas.guardar(new Cita("CITA-CU37-2", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1",
                hoy.plusDays(2).atTime(10, 0), EstadoCita.PROGRAMADA, "SOL-CU37-2"));
        return crear(solicitudes, citas, CatalogoPruebasEnMemoria.conDatosDeEjemplo(), reloj);
    }
}
