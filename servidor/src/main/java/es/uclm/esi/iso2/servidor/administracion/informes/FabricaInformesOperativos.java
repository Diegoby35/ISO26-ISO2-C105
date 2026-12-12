package es.uclm.esi.iso2.servidor.administracion.informes;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.agenda.AgendaRealizacion;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.GravedadIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidencia;
import es.uclm.esi.iso2.servidor.listaespera.EntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.EstadoEntradaListaEspera;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Monta el servicio del CU31 (D-46). Es el punto de entrada de los clientes mientras la comunicación sea
 * simulada (D-13).
 *
 * <p>El CU31 no crea datos propios cuando se integra con los demás: agrega los de los otros casos de uso
 * ({@link #crear}). Para usarlo solo, {@link #crearConDatosDeEjemplo()} crea un día de ejemplo: consultas de dos
 * médicos (pendiente, atendida y cancelada por el paciente), pruebas de ecografía (pendiente, realizada con una
 * incidencia y cancelada por el administrativo), una agenda de ecografía con un hueco bloqueado y una solicitud
 * sin citar en la lista de espera.</p>
 */
public final class FabricaInformesOperativos {

    public static final String ADMINISTRATIVO_EJEMPLO = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;

    private FabricaInformesOperativos() {
    }

    /** Servicio sobre los repositorios compartidos de la aplicación, sin añadir datos. */
    public static IInformesOperativosService crear(ICitaRepository citas, IAgendaRepository agendas,
                                                   IRealizacionRepository realizaciones,
                                                   ICancelacionRepository cancelaciones,
                                                   IListaEsperaRepository listaEspera,
                                                   ISolicitudRepository solicitudes, IIncidenciaRepository incidencias,
                                                   ICatalogoPruebas catalogo, Clock reloj) {
        return new InformesOperativosServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO_EJEMPLO)), citas, agendas,
                realizaciones, cancelaciones, listaEspera, solicitudes, incidencias, catalogo, reloj);
    }

    public static IInformesOperativosService crearConDatosDeEjemplo() {
        return crearConDatosDeEjemplo(Clock.systemDefaultZone());
    }

    /** Servicio solo, con su propio día de ejemplo alrededor de la fecha del reloj. */
    public static IInformesOperativosService crearConDatosDeEjemplo(Clock reloj) {
        LocalDate hoy = LocalDate.now(reloj);
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        AgendaRepositoryEnMemoria agendas = new AgendaRepositoryEnMemoria();
        RealizacionRepositoryEnMemoria realizaciones = new RealizacionRepositoryEnMemoria();
        CancelacionRepositoryEnMemoria cancelaciones = new CancelacionRepositoryEnMemoria();
        ListaEsperaRepositoryEnMemoria listaEspera = new ListaEsperaRepositoryEnMemoria();
        SolicitudRepositoryEnMemoria solicitudes = new SolicitudRepositoryEnMemoria();
        IncidenciaRepositoryEnMemoria incidencias = new IncidenciaRepositoryEnMemoria();

        citas.guardar(new Cita("CITA-CU31-1", "PAC-1", TipoCita.CONSULTA, "MED-1", null,
                hoy.minusDays(2).atTime(9, 0), EstadoCita.REALIZADA));
        citas.guardar(new Cita("CITA-CU31-2", "PAC-2", TipoCita.CONSULTA, "MED-1", null, hoy.plusDays(1).atTime(9, 0)));
        citas.guardar(new Cita("CITA-CU31-3", "PAC-3", TipoCita.CONSULTA, "MED-2", null,
                hoy.minusDays(1).atTime(12, 0), EstadoCita.CANCELADA));
        cancelaciones.anadir(new CancelacionCita("CAN-CU31-1", "CITA-CU31-3", "PAC-3", hoy.minusDays(1).atTime(12, 0),
                hoy.minusDays(3).atTime(18, 0), "PAC-3", OrigenCancelacion.PACIENTE, "No puede ir"));

        solicitudes.guardar(solicitud("SOL-CU31-1", "PAC-1", "ECO-ABD", hoy.minusDays(8), EstadoSolicitud.CITADA));
        citas.guardar(new Cita("CITA-CU31-4", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                hoy.atTime(9, 0), EstadoCita.PROGRAMADA, "SOL-CU31-1"));
        solicitudes.guardar(solicitud("SOL-CU31-2", "PAC-2", "ECO-ABD", hoy.minusDays(10), EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita("CITA-CU31-5", "PAC-2", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                hoy.minusDays(3).atTime(10, 0), EstadoCita.REALIZADA, "SOL-CU31-2"));
        realizaciones.guardar(new RegistroRealizacion("CITA-CU31-5", "SOL-CU31-2", "MED-2",
                hoy.minusDays(3).atTime(10, 10), null, false, false));
        incidencias.anadir("CITA-CU31-5", "MED-2", hoy.minusDays(3).atTime(10, 20), TipoIncidencia.TECNICA,
                GravedadIncidencia.LEVE, "Descripción interna que admisión no ve");
        solicitudes.guardar(solicitud("SOL-CU31-3", "PAC-3", "ECO-ABD", hoy.minusDays(6), EstadoSolicitud.CITADA));
        citas.guardar(new Cita("CITA-CU31-6", "PAC-3", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-ECO-1",
                hoy.plusDays(2).atTime(9, 30), EstadoCita.CANCELADA, "SOL-CU31-3"));
        cancelaciones.anadir(new CancelacionCita("CAN-CU31-2", "CITA-CU31-6", "PAC-3", hoy.plusDays(2).atTime(9, 30),
                hoy.minusDays(1).atTime(9, 0), ADMINISTRATIVO_EJEMPLO, OrigenCancelacion.ADMINISTRATIVO,
                "Sala en mantenimiento"));

        AgendaRealizacion agenda = new AgendaRealizacion("AG-CU31-1", "SALA-ECO-1", Modalidad.ECOGRAFIA, "MED-2", hoy,
                LocalTime.of(9, 0), LocalTime.of(11, 0), 30);
        agenda.bloquear(LocalTime.of(10, 30), "Mantenimiento del ecógrafo");
        agendas.guardar(agenda);

        solicitudes.guardar(solicitud("SOL-CU31-4", "PAC-2", "TAC-ABD", hoy.minusDays(12), EstadoSolicitud.PENDIENTE));
        listaEspera.guardar(new EntradaListaEspera("LE-CU31-1", "PAC-2", "SOL-CU31-4", "TAC-ABD", Prioridad.ORDINARIA,
                null, hoy.minusDays(10).atTime(9, 0), EstadoEntradaListaEspera.ACTIVA));

        return crear(citas, agendas, realizaciones, cancelaciones, listaEspera, solicitudes, incidencias,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), reloj);
    }

    private static SolicitudPruebaDiagnostica solicitud(String id, String paciente, String tipo, LocalDate dia,
                                                        EstadoSolicitud estado) {
        return new SolicitudPruebaDiagnostica(id, paciente, "MED-1", tipo, "Indicación de ejemplo",
                "Justificación de ejemplo", Prioridad.ORDINARIA, dia.atTime(9, 0), estado);
    }
}
