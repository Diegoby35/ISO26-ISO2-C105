package es.uclm.esi.iso2.cliente.web;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import com.sun.net.httpserver.HttpServer;

import es.uclm.esi.iso2.cliente.web.administracion.agendas.AgendaDiariaControlador;
import es.uclm.esi.iso2.cliente.web.administracion.agendas.AgendaDiariaHttp;
import es.uclm.esi.iso2.cliente.web.administracion.bajas.BajasControlador;
import es.uclm.esi.iso2.cliente.web.administracion.bajas.BajasHttp;
import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.CancelacionesControlador;
import es.uclm.esi.iso2.cliente.web.administracion.cancelaciones.CancelacionesHttp;
import es.uclm.esi.iso2.cliente.web.administracion.citas.CitasControlador;
import es.uclm.esi.iso2.cliente.web.administracion.citas.CitasHttp;
import es.uclm.esi.iso2.cliente.web.administracion.huecos.HuecosAgendaControlador;
import es.uclm.esi.iso2.cliente.web.administracion.huecos.HuecosAgendaHttp;
import es.uclm.esi.iso2.cliente.web.administracion.incidencias.IncidenciasAdmisionControlador;
import es.uclm.esi.iso2.cliente.web.administracion.incidencias.IncidenciasAdmisionHttp;
import es.uclm.esi.iso2.cliente.web.administracion.informes.InformesOperativosControlador;
import es.uclm.esi.iso2.cliente.web.administracion.informes.InformesOperativosHttp;
import es.uclm.esi.iso2.cliente.web.administracion.listaespera.ListaEsperaControlador;
import es.uclm.esi.iso2.cliente.web.administracion.listaespera.ListaEsperaHttp;
import es.uclm.esi.iso2.cliente.web.administracion.pacientes.PacientesControlador;
import es.uclm.esi.iso2.cliente.web.administracion.pacientes.PacientesHttp;
import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.SeguimientoCitasControlador;
import es.uclm.esi.iso2.cliente.web.administracion.seguimiento.SeguimientoCitasHttp;
import es.uclm.esi.iso2.cliente.web.administrador.actividad.ActividadControlador;
import es.uclm.esi.iso2.cliente.web.administrador.actividad.ActividadHttp;
import es.uclm.esi.iso2.cliente.web.administrador.auditoria.AuditoriaControlador;
import es.uclm.esi.iso2.cliente.web.administrador.auditoria.AuditoriaHttp;
import es.uclm.esi.iso2.cliente.web.administrador.configuracion.ConfiguracionControlador;
import es.uclm.esi.iso2.cliente.web.administrador.configuracion.ConfiguracionHttp;
import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.EstadisticasGlobalesControlador;
import es.uclm.esi.iso2.cliente.web.administrador.estadisticas.EstadisticasGlobalesHttp;
import es.uclm.esi.iso2.cliente.web.administrador.integraciones.IntegracionesControlador;
import es.uclm.esi.iso2.cliente.web.administrador.integraciones.IntegracionesHttp;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoControlador;
import es.uclm.esi.iso2.cliente.web.administrador.reportes.ReportesUsoHttp;
import es.uclm.esi.iso2.cliente.web.administrador.roles.RolesControlador;
import es.uclm.esi.iso2.cliente.web.administrador.roles.RolesHttp;
import es.uclm.esi.iso2.cliente.web.comun.AtencionHttp;
import es.uclm.esi.iso2.cliente.web.comun.PaginaHtml;
import es.uclm.esi.iso2.cliente.web.inicio.InicioHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasControlador;
import es.uclm.esi.iso2.cliente.web.medico.agendas.AgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.agendas.ConsultaAgendasControlador;
import es.uclm.esi.iso2.cliente.web.medico.agendas.ConsultaAgendasHttp;
import es.uclm.esi.iso2.cliente.web.medico.consultainformes.ConsultaInformesControlador;
import es.uclm.esi.iso2.cliente.web.medico.consultainformes.ConsultaInformesHttp;
import es.uclm.esi.iso2.cliente.web.medico.estadisticas.EstadisticasSolicitudesControlador;
import es.uclm.esi.iso2.cliente.web.medico.estadisticas.EstadisticasSolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.incidencias.IncidenciasControlador;
import es.uclm.esi.iso2.cliente.web.medico.incidencias.IncidenciasHttp;
import es.uclm.esi.iso2.cliente.web.medico.informes.InformesControlador;
import es.uclm.esi.iso2.cliente.web.medico.informes.InformesHttp;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.RealizacionControlador;
import es.uclm.esi.iso2.cliente.web.medico.realizacion.RealizacionHttp;
import es.uclm.esi.iso2.cliente.web.medico.seguimiento.SeguimientoControlador;
import es.uclm.esi.iso2.cliente.web.medico.seguimiento.SeguimientoHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.ConsultaSolicitudesControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.ConsultaSolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.GestionSolicitudesControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.GestionSolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudPruebaControlador;
import es.uclm.esi.iso2.cliente.web.medico.solicitudes.SolicitudesHttp;
import es.uclm.esi.iso2.cliente.web.paciente.notificaciones.NotificacionesControlador;
import es.uclm.esi.iso2.cliente.web.paciente.notificaciones.NotificacionesHttp;
import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.CancelacionesPacienteControlador;
import es.uclm.esi.iso2.cliente.web.paciente.cancelaciones.CancelacionesPacienteHttp;
import es.uclm.esi.iso2.cliente.web.paciente.citas.CitasPacienteControlador;
import es.uclm.esi.iso2.cliente.web.paciente.citas.CitasPacienteHttp;
import es.uclm.esi.iso2.cliente.web.paciente.encuestas.EncuestasControlador;
import es.uclm.esi.iso2.cliente.web.paciente.encuestas.EncuestasHttp;
import es.uclm.esi.iso2.cliente.web.paciente.cambios.CambiosCitasControlador;
import es.uclm.esi.iso2.cliente.web.paciente.cambios.CambiosCitasHttp;
import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.ConfirmacionCitasControlador;
import es.uclm.esi.iso2.cliente.web.paciente.confirmaciones.ConfirmacionCitasHttp;
import es.uclm.esi.iso2.cliente.web.paciente.historial.HistorialPruebasControlador;
import es.uclm.esi.iso2.cliente.web.paciente.historial.HistorialPruebasHttp;
import es.uclm.esi.iso2.cliente.web.paciente.informes.AvisosInformesControlador;
import es.uclm.esi.iso2.cliente.web.paciente.informes.AvisosInformesHttp;
import es.uclm.esi.iso2.cliente.web.paciente.incidencias.IncidenciasPacienteControlador;
import es.uclm.esi.iso2.cliente.web.paciente.incidencias.IncidenciasPacienteHttp;
import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.PlanSeguimientoControlador;
import es.uclm.esi.iso2.cliente.web.paciente.seguimiento.PlanSeguimientoHttp;
import es.uclm.esi.iso2.servidor.FabricaGestionRoles;
import es.uclm.esi.iso2.servidor.administracion.agendas.FabricaGestionAgendaDiaria;
import es.uclm.esi.iso2.servidor.administracion.bajas.FabricaBajaPacientes;
import es.uclm.esi.iso2.servidor.administracion.cancelaciones.FabricaCancelacionCitas;
import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.administracion.huecos.FabricaGestionHuecosAgenda;
import es.uclm.esi.iso2.servidor.administracion.incidencias.FabricaGestionIncidenciasPaciente;
import es.uclm.esi.iso2.servidor.administracion.informes.FabricaInformesOperativos;
import es.uclm.esi.iso2.servidor.administracion.listaespera.FabricaGestionListaEspera;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.FabricaGeneracionCitasSeguimiento;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.IGeneracionCitasSeguimientoService;
import es.uclm.esi.iso2.servidor.administracion.seguimiento.TemporizadorGeneracionSeguimiento;
import es.uclm.esi.iso2.servidor.actividad.EventoSistemaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.actividad.IEventoSistemaRepository;
import es.uclm.esi.iso2.servidor.actividad.IRegistroActividad;
import es.uclm.esi.iso2.servidor.actividad.RegistroActividad;
import es.uclm.esi.iso2.servidor.administrador.integraciones.FabricaIntegraciones;
import es.uclm.esi.iso2.servidor.administrador.reportes.FabricaReportesUso;
import es.uclm.esi.iso2.servidor.administrador.estadisticas.FabricaEstadisticasGlobales;
import es.uclm.esi.iso2.servidor.integracion.ConexionesRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.IConexionesRepository;
import es.uclm.esi.iso2.servidor.integracion.MonitorIntegraciones;
import es.uclm.esi.iso2.servidor.integracion.SistemasHospitalariosSimulados;
import es.uclm.esi.iso2.servidor.administrador.actividad.FabricaAuditoriaSistema;
import es.uclm.esi.iso2.servidor.administrador.auditoria.FabricaAuditoriaAccesos;
import es.uclm.esi.iso2.servidor.administrador.configuracion.FabricaConfiguracionSistema;
import es.uclm.esi.iso2.servidor.agenda.AgendaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.IAgendaRepository;
import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.IAccesoClinicoRepository;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.integracion.BajaPacientesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.CancelacionCitasPacienteServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.ConfirmacionCitasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.EncuestaSatisfaccionServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.SolicitudCambioCitasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.ConsultaCitasPacienteServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.CancelacionCitasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.ConsultaInformesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.ConsultaSolicitudesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.CreacionInformesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GeneracionCitasSeguimientoServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionCitasAdminServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionHuecosAgendaServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionListaEsperaServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionPacientesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionSolicitudesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.NotificacionRecordatoriosServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.AvisosInformesServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.ComunicacionIncidenciasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.GestionIncidenciasPacienteServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.HistorialPruebasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.PlanSeguimientoServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.PrescripcionSeguimientoServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.RegistroIncidenciasServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.RegistroRealizacionServiceAuditado;
import es.uclm.esi.iso2.servidor.auditoria.integracion.SolicitudPruebasServiceAuditado;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebasEditable;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.ICancelacionRepository;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacionEditables;
import es.uclm.esi.iso2.servidor.configuracion.ParametrosCitacionEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.IIncidenciaPacienteRepository;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.informe.IInformeRepository;
import es.uclm.esi.iso2.servidor.informe.InformeRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.listaespera.IListaEsperaRepository;
import es.uclm.esi.iso2.servidor.listaespera.ListaEsperaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsIntegrado;
import es.uclm.esi.iso2.servidor.integracion.pacs.RisPacsSimulado;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaConsultaAgendas;
import es.uclm.esi.iso2.servidor.medico.agendas.FabricaGestionAgendas;
import es.uclm.esi.iso2.servidor.medico.consultainformes.FabricaConsultaInformes;
import es.uclm.esi.iso2.servidor.medico.estadisticas.FabricaEstadisticasSolicitudes;
import es.uclm.esi.iso2.servidor.medico.incidencias.FabricaRegistroIncidencias;
import es.uclm.esi.iso2.servidor.medico.informes.FabricaCreacionInformes;
import es.uclm.esi.iso2.servidor.medico.realizacion.FabricaRegistroRealizacion;
import es.uclm.esi.iso2.servidor.medico.seguimiento.FabricaPrescripcionSeguimiento;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaConsultaSolicitudes;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaGestionSolicitudes;
import es.uclm.esi.iso2.servidor.medico.solicitudes.FabricaSolicitudPruebas;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.FabricaNotificacionRecordatorios;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.NotificacionRecordatoriosServiceImpl;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.TemporizadorRecordatoriosCitas;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.FabricaCancelacionCitasPaciente;
import es.uclm.esi.iso2.servidor.paciente.citas.FabricaConsultaCitasPaciente;
import es.uclm.esi.iso2.servidor.paciente.encuestas.EncuestaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.encuestas.FabricaEncuestaSatisfaccion;
import es.uclm.esi.iso2.servidor.paciente.cambios.FabricaSolicitudCambioCitas;
import es.uclm.esi.iso2.servidor.paciente.cambios.SolicitudCambioRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.ConfirmacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.FabricaConfirmacionCitas;
import es.uclm.esi.iso2.servidor.paciente.confirmaciones.IConfirmacionCitaRepository;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;
import es.uclm.esi.iso2.servidor.paciente.informes.FabricaAvisosInformes;
import es.uclm.esi.iso2.servidor.paciente.informes.IAvisosInformesService;
import es.uclm.esi.iso2.servidor.paciente.informes.TemporizadorAvisosInformes;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;
import es.uclm.esi.iso2.servidor.paciente.seguimiento.FabricaPlanSeguimiento;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.necesidadcita.NecesidadCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.AvisoAdmisionSimulado;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.seguimiento.IPrescripcionSeguimientoRepository;
import es.uclm.esi.iso2.servidor.seguimiento.PrescripcionSeguimientoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.EventoAgendaMedicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.agenda.medico.IEventoAgendaMedicoRepository;

/**
 * Arranca el cliente web con el servidor HTTP que trae el JDK (sin dependencias) y registra la ruta de
 * cada caso de uso. Los servicios se obtienen de las fábricas del servidor: la comunicación es simulada (D-13).
 *
 * <p>Uso: {@code mvn -pl cliente/cliente-web -am install} y después ejecutar esta clase (opcionalmente con
 * el puerto como primer argumento); abrir http://localhost:8080/ para ver el menú por actor.
 */
public final class AplicacionClienteWeb {

    static final int PUERTO_POR_DEFECTO = 8080;
    /** Cada cuánto evalúa el temporizador del CU13 las prescripciones de seguimiento. */
    static final Duration PERIODO_GENERACION_SEGUIMIENTO = Duration.ofHours(1);
    /** Cada cuánto procesa el temporizador del CU05 los recordatorios de las citas próximas. */
    static final Duration PERIODO_RECORDATORIOS_CITAS = Duration.ofHours(1);
    /** Cada cuánto avisa el temporizador del CU06 de los informes recién firmados. */
    static final Duration PERIODO_AVISOS_INFORMES = Duration.ofMinutes(1);

    private static HttpServer servidorEnMarcha;
    /** Temporizadores (CU13, CU05 y CU06) de la última aplicación arrancada; {@link #detener()} los para con el servidor. */
    private static Temporizadores temporizadoresEnMarcha;

    /**
     * Temporizadores que arranca {@link #registrarRutas(HttpServer, Clock)}: el de generación de citas de
     * seguimiento (CU13, D-34), el de recordatorios de citas (CU05, D-43) y el de avisos de informes (CU06, D-49).
     * Se paran juntos.
     */
    record Temporizadores(TemporizadorGeneracionSeguimiento seguimiento, TemporizadorRecordatoriosCitas recordatorios,
                          TemporizadorAvisosInformes avisosInformes) {

        void detener() {
            seguimiento.detener();
            recordatorios.detener();
            avisosInformes.detener();
        }
    }

    private AplicacionClienteWeb() {
    }

    public static void main(String[] args) throws IOException {
        servidorEnMarcha = iniciar(puerto(args), Clock.systemDefaultZone());
        System.out.println("Cliente web en http://localhost:" + servidorEnMarcha.getAddress().getPort()
                + PaginaHtml.RUTA_INICIO);
    }

    /** Para el servidor arrancado por {@link #main(String[])}, si lo hay, y los temporizadores del CU13, CU05 y CU06. */
    static synchronized void detener() {
        if (servidorEnMarcha != null) {
            servidorEnMarcha.stop(0);
            servidorEnMarcha = null;
        }
        if (temporizadoresEnMarcha != null) {
            temporizadoresEnMarcha.detener();
            temporizadoresEnMarcha = null;
        }
    }

    /** Temporizadores de la última aplicación arrancada, o null si se pararon (para los tests). */
    static synchronized Temporizadores temporizadoresEnMarcha() {
        return temporizadoresEnMarcha;
    }

    /** Puerto indicado en el primer argumento o, si no hay, el puerto por defecto. */
    static int puerto(String[] args) {
        return args.length > 0 ? Integer.parseInt(args[0]) : PUERTO_POR_DEFECTO;
    }

    /**
     * Crea el servidor HTTP en localhost, registra todas las rutas y lo arranca. Con el puerto 0 el
     * sistema elige uno libre; el reloj fija el "hoy" de los datos de ejemplo.
     */
    static HttpServer iniciar(int puerto, Clock reloj) throws IOException {
        HttpServer servidor = HttpServer.create(new InetSocketAddress("localhost", puerto), 0);
        Temporizadores temporizadores = registrarRutas(servidor, reloj);
        servidor.start();
        guardarTemporizadores(temporizadores);
        return servidor;
    }

    /** Guarda los temporizadores para pararlos en {@link #detener()}; si había otros anteriores, los para. */
    private static synchronized void guardarTemporizadores(Temporizadores temporizadores) {
        if (temporizadoresEnMarcha != null) {
            temporizadoresEnMarcha.detener();
        }
        temporizadoresEnMarcha = temporizadores;
    }

    /**
     * Registra la ruta de cada caso de uso: una línea por caso de uso (D-17). Las citas se comparten entre
     * el CU16 y el CU25, para que una cita programada por el administrativo ocupe el hueco de la agenda, y
     * las agendas entre el CU16 y el CU17, para que la consulta muestre los huecos que bloquea el médico, y
     * las solicitudes entre el CU11, el CU14 y el CU15, para que el médico vea y gestione las que acaba de crear. El
     * CU20 usa las mismas citas y solicitudes, así que una prueba que registra el médico aparece realizada
     * en el CU25 y en el CU14. El CU18 informa las pruebas que registra el CU20, con las mismas citas,
     * solicitudes y realizaciones; los informes se crean una sola vez y los leen el CU19 y el CU06
     * (D-23). El CU19 lee esos mismos informes y pide las imágenes a un RIS/PACS simulado (D-42). Los servicios que tocan datos clínicos (CU11, CU14, CU15, CU18, CU20 y CU25) se
     * montan envueltos en su decorador de auditoría, que deja la traza en el registro de accesos que consulta
     * el administrador (CU35, D-22). El catálogo de tipos de prueba y el horario de citación se crean una
     * sola vez y se pasan a todos los casos de uso que los usan, para que lo que configura el administrador
     * en el CU32 se aplique al momento (D-25). Las fichas de paciente del CU23 son también el registro de
     * pacientes del CU11 y del CU18, y sus accesos se auditan como los demás (D-21). El CU12 usa el mismo
     * catálogo y registro de pacientes, y sus prescripciones se auditan con su decorador (D-28). El CU13 lee esas
     * mismas prescripciones: se evalúan con un temporizador y, a mano, con el botón de la pantalla (D-34). El
     * CU21 usa las mismas citas, solicitudes y catálogo que el CU20, para registrar incidencias de las pruebas
     * que realiza el médico, y se audita con su decorador (D-35). El CU24 da de baja sobre las mismas fichas que
     * el CU23, así que el paciente deja de salir en su listado al momento, y se audita con su decorador (D-37). El
     * CU07 muestra al paciente las pruebas que registra el CU20 y el informe vigente que firma el CU18, con las
     * mismas citas, solicitudes, realizaciones, informes, fichas y catálogo, y se audita con su decorador (D-39). El
     * CU04 cancela sobre las mismas citas y el mismo registro de cancelaciones que el CU26, así que el administrativo
     * ve las cancelaciones del paciente y el hueco queda libre para el CU25, y se audita con su decorador (D-40). El
     * CU01 muestra al paciente todas sus citas (las que programa el CU25, cancelan el CU04 y el CU26 y realiza el
     * CU20), con las mismas citas, solicitudes, fichas y catálogo, y se audita con su decorador (D-41). El CU05
     * saca los recordatorios de esas mismas citas, fichas, solicitudes y catálogo: un temporizador los programa y
     * remite (envío simulado, D-04) y el paciente los consulta en su buzón y los marca como leídos, auditado con su
     * decorador (D-43). El CU10 muestra al paciente su plan de seguimiento sobre las mismas prescripciones del CU12 y
     * del CU13, con el mismo catálogo y fichas, sin modificarlas, y se audita con su decorador (D-44). El CU02
     * confirma esas mismas citas sin cambiar su estado: guarda las confirmaciones en un registro que comparte con el
     * CU01, para que la consulta de citas las muestre como confirmadas, y se audita con su decorador (D-45). El CU03
     * registra las peticiones de cambio de esas mismas citas, sin cambiarlas, en su propio registro para que las
     * gestione Admisión, y se audita con su decorador (D-48). El CU06 avisa al paciente de los informes que firma el
     * CU18 (y de los ya firmados de los datos de ejemplo), sobre los mismos informes, solicitudes, catálogo y fichas:
     * un temporizador envía los avisos (envío simulado, D-04) y el paciente los consulta, abre el informe en el
     * detalle del CU07 y los marca como leídos, auditado con su decorador (D-49).
     * El CU36 guarda la configuración de las conexiones con el SSO, la HCE, Admisión y el RIS/PACS (sistemas
     * simulados, D-04): el CU19 pide las imágenes a través de su adaptador del RIS/PACS, que solo llama al sistema
     * si la conexión está activa, y los cambios y los fallos de conexión quedan en el mismo registro de eventos que
     * consulta el administrador en el CU34 (D-50).
     * El CU22 solo lee las solicitudes, citas, realizaciones, prescripciones y catálogo compartidos para calcular
     * las estadísticas del médico, sin datos de pacientes, así que no se audita (D-51).
     * El CU09 deja al paciente valorar las pruebas que se le han realizado (las que registra el CU20 y ve en el CU07),
     * con las mismas citas, solicitudes, realizaciones, fichas y catálogo, y guarda las respuestas en su propio
     * registro, una por prueba; se audita con su decorador (D-57).
     *
     * @return los temporizadores del CU13, del CU05 y del CU06, ya en marcha, para que quien arranca el servidor los
     *         pare con él
     */
    static Temporizadores registrarRutas(HttpServer servidor, Clock reloj) {
        ICitaRepository citas = new CitaRepositoryEnMemoria();
        IAgendaRepository agendas = new AgendaRepositoryEnMemoria();
        ISolicitudRepository solicitudes = new SolicitudRepositoryEnMemoria();
        IRealizacionRepository realizaciones = new RealizacionRepositoryEnMemoria();
        IInformeRepository informes = new InformeRepositoryEnMemoria();
        IAccesoClinicoRepository accesos = new AccesoClinicoRepositoryEnMemoria();
        IAuditoriaClinica auditoria = new AuditoriaClinica(accesos, reloj);
        ICatalogoPruebasEditable catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        IPacienteRepository pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        IParametrosCitacionEditables parametrosCitacion = new ParametrosCitacionEnMemoria(HorarioCitacion.deEjemplo());
        IEventoAgendaMedicoRepository eventosAgendaMedico = new EventoAgendaMedicoRepositoryEnMemoria();
        IListaEsperaRepository listaEspera = new ListaEsperaRepositoryEnMemoria();
        IPrescripcionSeguimientoRepository prescripciones = new PrescripcionSeguimientoRepositoryEnMemoria();
        ICancelacionRepository cancelaciones = new CancelacionRepositoryEnMemoria();
        IIncidenciaRepository incidencias = new IncidenciaRepositoryEnMemoria();
        IConfirmacionCitaRepository confirmaciones = new ConfirmacionCitaRepositoryEnMemoria();
        // CU34 y CU36: un solo registro de eventos del sistema; el CU36 deja en él los cambios y los fallos
        IEventoSistemaRepository eventosSistema = new EventoSistemaRepositoryEnMemoria();
        IRegistroActividad registroActividad = new RegistroActividad(eventosSistema, reloj);
        // CU36: configuración de las conexiones, monitor de fallos y sistemas del hospital simulados (D-04)
        IConexionesRepository conexiones = new ConexionesRepositoryEnMemoria();
        MonitorIntegraciones monitorIntegraciones = new MonitorIntegraciones(registroActividad, reloj);
        RisPacsSimulado pacsHospital = new RisPacsSimulado();
        FabricaConsultaInformes.estudiosDeEjemplo(pacsHospital, LocalDate.now(reloj));
        servidor.createContext(PaginaHtml.RUTA_INICIO, InicioHttp::atender);
        // CU01 - Consulta de citas programadas por el paciente, sobre las citas compartidas y auditada; muestra las
        // confirmaciones del CU02
        registrar(servidor, CitasPacienteHttp.RUTA_MIS_CITAS, new CitasPacienteControlador(
                new ConsultaCitasPacienteServiceAuditado(FabricaConsultaCitasPaciente.crearConDatosDeEjemplo(citas,
                        solicitudes, pacientes, catalogo, confirmaciones, reloj), auditoria)), CitasPacienteHttp::atender);
        // CU02 - Confirmación de citas por el paciente, sobre las citas compartidas, con las confirmaciones del CU01
        registrar(servidor, ConfirmacionCitasHttp.RUTA_CONFIRMAR_CITAS, new ConfirmacionCitasControlador(
                new ConfirmacionCitasServiceAuditado(FabricaConfirmacionCitas.crearConDatosDeEjemplo(citas,
                        confirmaciones, pacientes, reloj), auditoria, citas)), ConfirmacionCitasHttp::atender);
        // CU03 - Solicitud de cambio de citas por el paciente, sobre las citas compartidas, sin cambiarlas
        registrar(servidor, CambiosCitasHttp.RUTA_CAMBIAR_CITAS, new CambiosCitasControlador(
                new SolicitudCambioCitasServiceAuditado(FabricaSolicitudCambioCitas.crearConDatosDeEjemplo(citas,
                        new SolicitudCambioRepositoryEnMemoria(), pacientes, reloj), auditoria, citas)),
                CambiosCitasHttp::atender);
        // CU05 - Recepción de notificaciones y recordatorios de citas, sobre las citas compartidas y auditada
        INotificacionRecordatoriosService notificaciones = new NotificacionRecordatoriosServiceAuditado(
                FabricaNotificacionRecordatorios.crear(citas, pacientes, solicitudes, catalogo,
                        new NotificacionCitaRepositoryEnMemoria(), reloj), auditoria);
        registrar(servidor, NotificacionesHttp.RUTA_NOTIFICACIONES, new NotificacionesControlador(notificaciones),
                NotificacionesHttp::atender);
        TemporizadorRecordatoriosCitas recordatorios = arrancarRecordatoriosCitas(notificaciones);
        // CU04 - Solicitud de cancelación de citas por el paciente, con las mismas citas y cancelaciones que el CU26
        registrar(servidor, CancelacionesPacienteHttp.RUTA_CANCELAR_CITAS, new CancelacionesPacienteControlador(
                new CancelacionCitasPacienteServiceAuditado(FabricaCancelacionCitasPaciente.crearConDatosDeEjemplo(
                        citas, cancelaciones, pacientes, reloj), auditoria, citas)), CancelacionesPacienteHttp::atender);
        // CU07 - Consulta del historial de pruebas realizadas por el paciente, sobre los datos compartidos y auditada
        registrar(servidor, HistorialPruebasHttp.RUTA_HISTORIAL_PRUEBAS, new HistorialPruebasControlador(
                new HistorialPruebasServiceAuditado(FabricaHistorialPruebas.crearConDatosDeEjemplo(citas, solicitudes,
                        realizaciones, informes, pacientes, catalogo, reloj), auditoria, citas)),
                HistorialPruebasHttp::atender);
        // CU06 - Notificación de disponibilidad de informes, sobre los informes del CU18 y abiertos en el CU07; auditada
        IAvisosInformesService avisosInformes = new AvisosInformesServiceAuditado(FabricaAvisosInformes.crear(informes,
                solicitudes, catalogo, pacientes, reloj), auditoria);
        registrar(servidor, AvisosInformesHttp.RUTA_AVISOS_INFORMES, new AvisosInformesControlador(avisosInformes),
                AvisosInformesHttp::atender);
        // CU08 - Comunicar incidencias: el paciente las comunica sobre las citas compartidas y Admisión las ve y
        // las cierra; las dos partes comparten el registro de incidencias y quedan auditadas
        IIncidenciaPacienteRepository incidenciasPacientes = new IncidenciaPacienteRepositoryEnMemoria();
        registrar(servidor, IncidenciasPacienteHttp.RUTA_INCIDENCIAS_PACIENTE, new IncidenciasPacienteControlador(
                new ComunicacionIncidenciasServiceAuditado(FabricaComunicacionIncidencias.crearConDatosDeEjemplo(
                        citas, incidenciasPacientes, pacientes, new AvisoAdmisionSimulado(), reloj), auditoria,
                        citas)), IncidenciasPacienteHttp::atender);
        registrar(servidor, IncidenciasAdmisionHttp.RUTA_INCIDENCIAS_ADMISION, new IncidenciasAdmisionControlador(
                new GestionIncidenciasPacienteServiceAuditado(FabricaGestionIncidenciasPaciente.crearConDatosDeEjemplo(
                        citas, incidenciasPacientes, reloj), auditoria, incidenciasPacientes)),
                IncidenciasAdmisionHttp::atender);
        // CU09 - Encuesta de satisfacción de las pruebas realizadas, sobre los datos compartidos y auditada
        registrar(servidor, EncuestasHttp.RUTA_ENCUESTAS, new EncuestasControlador(
                new EncuestaSatisfaccionServiceAuditado(FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(citas,
                        solicitudes, realizaciones, new EncuestaRepositoryEnMemoria(), pacientes, catalogo, reloj),
                        auditoria, citas)), EncuestasHttp::atender);
        // CU10 - Acceso a información sobre pruebas de seguimiento, sobre las prescripciones del CU12 y auditado
        registrar(servidor, PlanSeguimientoHttp.RUTA_PLAN_SEGUIMIENTO, new PlanSeguimientoControlador(
                new PlanSeguimientoServiceAuditado(FabricaPlanSeguimiento.crearConDatosDeEjemplo(prescripciones,
                        catalogo, pacientes, reloj), auditoria)), PlanSeguimientoHttp::atender);
        // CU11 - Solicitud de pruebas diagnósticas
        registrar(servidor, SolicitudesHttp.RUTA_SOLICITUDES, new SolicitudPruebaControlador(new SolicitudPruebasServiceAuditado(
                FabricaSolicitudPruebas.crearConDatosDeEjemplo(solicitudes, catalogo, pacientes), auditoria)), SolicitudesHttp::atender);
        // CU12 - Prescripción de pruebas de seguimiento
        registrar(servidor, SeguimientoHttp.RUTA_SEGUIMIENTO, new SeguimientoControlador(new PrescripcionSeguimientoServiceAuditado(
                FabricaPrescripcionSeguimiento.crearConDatosDeEjemplo(prescripciones,
                        catalogo, pacientes, reloj), auditoria)), SeguimientoHttp::atender);
        // CU13 - Generación automática de citas de seguimiento (temporizador del servidor y consulta de admisión)
        IGeneracionCitasSeguimientoService generacionSeguimiento = new GeneracionCitasSeguimientoServiceAuditado(
                FabricaGeneracionCitasSeguimiento.crearConDatosDeEjemplo(prescripciones,
                        new NecesidadCitaRepositoryEnMemoria(), catalogo, pacientes, reloj), auditoria);
        registrar(servidor, SeguimientoCitasHttp.RUTA_SEGUIMIENTO_CITAS,
                new SeguimientoCitasControlador(generacionSeguimiento), SeguimientoCitasHttp::atender);
        TemporizadorGeneracionSeguimiento temporizador = arrancarGeneracionSeguimiento(generacionSeguimiento);
        // CU14 - Gestión de solicitudes de pruebas
        registrar(servidor, GestionSolicitudesHttp.RUTA_MIS_SOLICITUDES, new GestionSolicitudesControlador(new GestionSolicitudesServiceAuditado(
                FabricaGestionSolicitudes.crearConDatosDeEjemplo(solicitudes, reloj, catalogo), auditoria, solicitudes)), GestionSolicitudesHttp::atender);
        // CU15 - Consulta de solicitudes de pruebas, sobre el repositorio compartido y auditada como lectura clínica
        registrar(servidor, ConsultaSolicitudesHttp.RUTA_CONSULTA_SOLICITUDES,
                new ConsultaSolicitudesControlador(new ConsultaSolicitudesServiceAuditado(
                        FabricaConsultaSolicitudes.crearConDatosDeEjemplo(solicitudes), auditoria)),
                ConsultaSolicitudesHttp::atender);
        // CU16 - Gestión de agendas de realización disponibles
        registrar(servidor, AgendasHttp.RUTA_AGENDAS, new AgendasControlador(FabricaGestionAgendas
                .crearConDatosDeEjemplo(agendas, citas, reloj)), AgendasHttp::atender);
        // CU17 - Consulta de agendas de realización disponibles
        registrar(servidor, ConsultaAgendasHttp.RUTA_CONSULTA_AGENDAS, new ConsultaAgendasControlador(
                FabricaConsultaAgendas.crearConDatosDeEjemplo(agendas, citas, reloj, catalogo)), ConsultaAgendasHttp::atender);
        // CU20 - Registro de realización de la prueba
        registrar(servidor, RealizacionHttp.RUTA_REALIZACION, new RealizacionControlador(new RegistroRealizacionServiceAuditado(
                FabricaRegistroRealizacion.crearConDatosDeEjemplo(citas, solicitudes, realizaciones, reloj, catalogo),
                auditoria, citas)), RealizacionHttp::atender);
        // CU21 - Registro de incidencias de la prueba
        registrar(servidor, IncidenciasHttp.RUTA_INCIDENCIAS, new IncidenciasControlador(new RegistroIncidenciasServiceAuditado(
                FabricaRegistroIncidencias.crearConDatosDeEjemplo(citas, solicitudes, incidencias,
                        reloj, catalogo), auditoria, citas)), IncidenciasHttp::atender);
        // CU18 - Creación de informes de las pruebas
        registrar(servidor, InformesHttp.RUTA_INFORMES, new InformesControlador(new CreacionInformesServiceAuditado(
                FabricaCreacionInformes.crearConDatosDeEjemplo(citas, solicitudes, realizaciones, informes,
                        pacientes, reloj, catalogo),
                auditoria, citas, informes)), InformesHttp::atender);
        // CU19 - Consulta de informes e imágenes, a través del adaptador del RIS/PACS del CU36 (D-42, D-50)
        registrar(servidor, ConsultaInformesHttp.RUTA_CONSULTA_INFORMES, new ConsultaInformesControlador(
                new ConsultaInformesServiceAuditado(FabricaConsultaInformes.crearConDatosDeEjemplo(citas, solicitudes,
                        realizaciones, informes, pacientes, reloj, catalogo,
                        new RisPacsIntegrado(pacsHospital, conexiones, monitorIntegraciones)), auditoria, citas)),
                ConsultaInformesHttp::atender);
        // CU22 - Estadísticas de solicitudes del médico: solo lee los datos compartidos, sin datos de pacientes (D-51)
        registrar(servidor, EstadisticasSolicitudesHttp.RUTA_ESTADISTICAS, new EstadisticasSolicitudesControlador(
                FabricaEstadisticasSolicitudes.crear(solicitudes, citas, realizaciones, prescripciones, catalogo, reloj)),
                EstadisticasSolicitudesHttp::atender);
        // CU23 - Dar de alta y modificar datos de los pacientes
        registrar(servidor, PacientesHttp.RUTA_PACIENTES, new PacientesControlador(new GestionPacientesServiceAuditado(
                FabricaGestionPacientes.crear(pacientes, reloj), auditoria)), PacientesHttp::atender);
        // CU24 - Baja de un paciente, sobre las mismas fichas que el CU23 y auditada
        registrar(servidor, BajasHttp.RUTA_BAJAS, new BajasControlador(new BajaPacientesServiceAuditado(
                FabricaBajaPacientes.crear(pacientes, reloj), auditoria)), BajasHttp::atender);
        // CU25 - Creación y reprogramación de citas por el administrativo
        registrar(servidor, CitasHttp.RUTA_CITAS, new CitasControlador(new GestionCitasAdminServiceAuditado(FabricaGestionCitasAdmin
                .crearConDatosDeEjemplo(citas, reloj, parametrosCitacion, eventosAgendaMedico), auditoria, citas)), CitasHttp::atender);
        // CU26 - Cancelación de una cita por el administrativo, sobre las citas compartidas y auditada
        registrar(servidor, CancelacionesHttp.RUTA_CANCELACIONES, new CancelacionesControlador(new CancelacionCitasServiceAuditado(
                FabricaCancelacionCitas.crearConDatosDeEjemplo(citas, cancelaciones, reloj),
                auditoria, citas)), CancelacionesHttp::atender);
        // CU27 - Gestión de agenda diaria de los médicos
        registrar(servidor, AgendaDiariaHttp.RUTA_AGENDA_DIARIA,
                new AgendaDiariaControlador(FabricaGestionAgendaDiaria.crearConDatosDeEjemplo(
                        eventosAgendaMedico, reloj, citas, parametrosCitacion)), AgendaDiariaHttp::atender);
        // CU28 - Gestión de la lista de espera
        registrar(servidor, ListaEsperaHttp.RUTA_LISTA_ESPERA,
                new ListaEsperaControlador(new GestionListaEsperaServiceAuditado(
                        FabricaGestionListaEspera.crearConDatosDeEjemplo(listaEspera, solicitudes, pacientes, reloj),
                        auditoria, listaEspera)), ListaEsperaHttp::atender);
        // CU30 - Gestión de huecos disponibles en agenda, sobre agendas, citas y lista de espera compartidas
        registrar(servidor, HuecosAgendaHttp.RUTA_HUECOS,
                new HuecosAgendaControlador(new GestionHuecosAgendaServiceAuditado(
                        FabricaGestionHuecosAgenda.crearConDatosDeEjemplo(
                                agendas, citas, listaEspera, solicitudes, catalogo, reloj),
                        auditoria, listaEspera)), HuecosAgendaHttp::atender);
        // CU31 - Informes operativos: solo lee los datos de los demás casos de uso, sin añadir datos propios (D-46)
        registrar(servidor, InformesOperativosHttp.RUTA_INFORMES, new InformesOperativosControlador(
                FabricaInformesOperativos.crear(citas, agendas, realizaciones, cancelaciones, listaEspera, solicitudes,
                        incidencias, catalogo, reloj)), InformesOperativosHttp::atender);
        // CU32 - Configurar parámetros del sistema
        registrar(servidor, ConfiguracionHttp.RUTA_CONFIGURACION, new ConfiguracionControlador(
                FabricaConfiguracionSistema.crearConDatosDeEjemplo(catalogo, parametrosCitacion)), ConfiguracionHttp::atender);
        // CU33 - Gestión de roles y permisos
        registrar(servidor, RolesHttp.RUTA_ROLES,
                new RolesControlador(FabricaGestionRoles.crearConDatosDeEjemplo()), RolesHttp::atender);
        // CU34 - Auditoría de actividades del sistema
        registrar(servidor, ActividadHttp.RUTA_ACTIVIDAD, new ActividadControlador(FabricaAuditoriaSistema
                .crearConDatosDeEjemplo(eventosSistema, reloj)), ActividadHttp::atender);
        // CU35 - Auditoría de accesos a datos clínicos
        registrar(servidor, AuditoriaHttp.RUTA_AUDITORIA, new AuditoriaControlador(
                FabricaAuditoriaAccesos.crearConDatosDeEjemplo(accesos, reloj)), AuditoriaHttp::atender);
        // CU36 - Integración con los sistemas hospitalarios, con el mismo registro de eventos que el CU34
        registrar(servidor, IntegracionesHttp.RUTA_INTEGRACIONES, new IntegracionesControlador(
                FabricaIntegraciones.crearConDatosDeEjemplo(conexiones, new SistemasHospitalariosSimulados(),
                        monitorIntegraciones, registroActividad)), IntegracionesHttp::atender);
        // CU37 - Estadísticas globales, sobre las solicitudes y citas compartidas con los demás casos de uso
        registrar(servidor, EstadisticasGlobalesHttp.RUTA_ESTADISTICAS, new EstadisticasGlobalesControlador(
                FabricaEstadisticasGlobales.crear(solicitudes, citas, catalogo, reloj)),
                EstadisticasGlobalesHttp::atender);
        // CU38 - Reportes de uso: lee los mismos registros que el CU34 y el CU35 y deja en el del CU34 cada generación
        registrar(servidor, ReportesUsoHttp.RUTA_REPORTES, new ReportesUsoControlador(FabricaReportesUso
                .crearConDatosDeEjemplo(eventosSistema, accesos, registroActividad, reloj), reloj),
                ReportesUsoHttp::atender);
        // El temporizador del CU06 se arranca al final, cuando ya están todos los informes de los datos de ejemplo
        return new Temporizadores(temporizador, recordatorios, arrancarAvisosInformes(avisosInformes));
    }

    /**
     * Avisa ahora de los informes ya firmados y después cada {@link #PERIODO_AVISOS_INFORMES} (CU06). La primera
     * pasada se hace antes de abrir el servidor para que los avisos de los datos de ejemplo ya estén al entrar.
     */
    private static TemporizadorAvisosInformes arrancarAvisosInformes(IAvisosInformesService servicio) {
        TemporizadorAvisosInformes temporizador = new TemporizadorAvisosInformes(servicio, CanalNotificacion.APP_MOVIL);
        temporizador.ejecutarUnaVez();
        long periodo = PERIODO_AVISOS_INFORMES.toMillis();
        temporizador.iniciar(periodo, periodo, TimeUnit.MILLISECONDS);
        return temporizador;
    }

    /** Procesa los recordatorios cada {@link #PERIODO_RECORDATORIOS_CITAS}, la primera vez pasado un periodo (CU05). */
    private static TemporizadorRecordatoriosCitas arrancarRecordatoriosCitas(INotificacionRecordatoriosService servicio) {
        TemporizadorRecordatoriosCitas temporizador = new TemporizadorRecordatoriosCitas(servicio,
                NotificacionRecordatoriosServiceImpl.ANTELACION_HORAS_POR_DEFECTO, CanalNotificacion.APP_MOVIL);
        long periodo = PERIODO_RECORDATORIOS_CITAS.toMillis();
        temporizador.iniciar(periodo, periodo, TimeUnit.MILLISECONDS);
        return temporizador;
    }

    /** Evalúa las prescripciones cada {@link #PERIODO_GENERACION_SEGUIMIENTO}, la primera vez pasado un periodo (CU13). */
    private static TemporizadorGeneracionSeguimiento arrancarGeneracionSeguimiento(
            IGeneracionCitasSeguimientoService servicio) {
        TemporizadorGeneracionSeguimiento temporizador = new TemporizadorGeneracionSeguimiento(servicio);
        temporizador.iniciar(PERIODO_GENERACION_SEGUIMIENTO);
        return temporizador;
    }

    private static <C> void registrar(HttpServer servidor, String ruta, C controlador, AtencionHttp<C> atencion) {
        servidor.createContext(ruta, intercambio -> atencion.atender(intercambio, controlador));
    }
}
