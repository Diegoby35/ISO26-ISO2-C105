package es.uclm.esi.iso2.cliente.web.paciente.notificaciones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.FabricaNotificacionRecordatorios;
import es.uclm.esi.iso2.servidor.paciente.notificaciones.INotificacionRecordatoriosService;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Datos de prueba del CU05 en el cliente: el paciente de ejemplo (PAC-3) tiene una consulta mañana y PAC-1 otra,
 * y el sistema ya les ha enviado el recordatorio por la app (como haría el temporizador).
 */
final class DatosNotificaciones {

    static final String PACIENTE = FabricaHistorialPruebas.PACIENTE_EJEMPLO;
    static final String CITA = "CITA-CU05-1";
    static final String CITA_AJENA = "CITA-CU05-2";
    static final String NOTIFICACION = "NOTIF-" + CITA + "-202612080600-24H-APP_MOVIL";
    static final String NOTIFICACION_AJENA = "NOTIF-" + CITA_AJENA + "-202612080700-24H-APP_MOVIL";

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 10, 0);

    private DatosNotificaciones() {
    }

    /** Servicio con los recordatorios ya enviados. */
    static INotificacionRecordatoriosService servicioConRecordatoriosEnviados() {
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        citas.guardar(new Cita(CITA, PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.plusHours(20)));
        citas.guardar(new Cita(CITA_AJENA, "PAC-1", TipoCita.CONSULTA, "MED-1", null, AHORA.plusHours(21)));
        INotificacionRecordatoriosService servicio = FabricaNotificacionRecordatorios.crear(citas,
                FabricaGestionPacientes.repositorioDeEjemplo(), new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), null, Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA));
        servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        return servicio;
    }
}
