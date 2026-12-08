package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.integracion.NotificacionRecordatoriosServiceAuditado;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.notificacion.EnvioNotificacionesSimulado;
import es.uclm.esi.iso2.servidor.notificacion.IEnvioNotificaciones;
import es.uclm.esi.iso2.servidor.notificacion.INotificacionCitaRepository;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

import java.time.Clock;

/**
 * Fábrica para ensamblar el servicio del CU05 con o sin auditoría clínica (D-22, D-43). Sin repositorio de
 * notificaciones usa uno en memoria; sin envío, el simulado ({@link EnvioNotificacionesSimulado}, D-04); sin reloj,
 * el del sistema.
 */
public final class FabricaNotificacionRecordatorios {

    private FabricaNotificacionRecordatorios() {
    }

    /** Servicio con el envío simulado. */
    public static INotificacionRecordatoriosService crear(
            ICitaRepository citaRepository,
            IPacienteRepository pacienteRepository,
            ISolicitudRepository solicitudRepository,
            ICatalogoPruebas catalogoPruebas,
            INotificacionCitaRepository notificacionRepository,
            Clock clock) {
        return crear(citaRepository, pacienteRepository, solicitudRepository, catalogoPruebas,
                notificacionRepository, null, clock);
    }

    /** Servicio con el envío indicado (por ejemplo, el adaptador real de mensajería). */
    public static INotificacionRecordatoriosService crear(
            ICitaRepository citaRepository,
            IPacienteRepository pacienteRepository,
            ISolicitudRepository solicitudRepository,
            ICatalogoPruebas catalogoPruebas,
            INotificacionCitaRepository notificacionRepository,
            IEnvioNotificaciones envio,
            Clock clock) {
        INotificacionCitaRepository repoNotif = notificacionRepository != null
                ? notificacionRepository
                : new NotificacionCitaRepositoryEnMemoria();
        IEnvioNotificaciones envioEfectivo = envio != null ? envio : new EnvioNotificacionesSimulado();
        Clock reloj = clock != null ? clock : Clock.systemDefaultZone();
        return new NotificacionRecordatoriosServiceImpl(
                citaRepository, pacienteRepository, solicitudRepository, catalogoPruebas, repoNotif,
                envioEfectivo, reloj);
    }

    /** Servicio con el envío simulado, envuelto en el decorador de auditoría. */
    public static INotificacionRecordatoriosService crearAuditado(
            ICitaRepository citaRepository,
            IPacienteRepository pacienteRepository,
            ISolicitudRepository solicitudRepository,
            ICatalogoPruebas catalogoPruebas,
            INotificacionCitaRepository notificacionRepository,
            IAuditoriaClinica auditoria,
            Clock clock) {
        INotificacionRecordatoriosService base = crear(
                citaRepository, pacienteRepository, solicitudRepository, catalogoPruebas, notificacionRepository, clock);
        return new NotificacionRecordatoriosServiceAuditado(base, auditoria);
    }
}
