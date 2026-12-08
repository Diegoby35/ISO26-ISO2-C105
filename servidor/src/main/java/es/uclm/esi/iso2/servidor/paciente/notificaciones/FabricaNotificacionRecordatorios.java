package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.integracion.NotificacionRecordatoriosServiceAuditado;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.notificacion.INotificacionCitaRepository;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;

import java.time.Clock;

/** Fábrica para ensamblar el servicio del CU05 con o sin auditoría clínica (D-22). */
public final class FabricaNotificacionRecordatorios {

    private FabricaNotificacionRecordatorios() {
    }

    public static INotificacionRecordatoriosService crear(
            ICitaRepository citaRepository,
            IPacienteRepository pacienteRepository,
            ISolicitudRepository solicitudRepository,
            ICatalogoPruebas catalogoPruebas,
            INotificacionCitaRepository notificacionRepository,
            Clock clock) {
        INotificacionCitaRepository repoNotif = notificacionRepository != null
                ? notificacionRepository
                : new NotificacionCitaRepositoryEnMemoria();
        Clock reloj = clock != null ? clock : Clock.systemDefaultZone();
        return new NotificacionRecordatoriosServiceImpl(
                citaRepository, pacienteRepository, solicitudRepository, catalogoPruebas, repoNotif, reloj);
    }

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