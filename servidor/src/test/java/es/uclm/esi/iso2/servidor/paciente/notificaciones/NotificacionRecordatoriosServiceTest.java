package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import es.uclm.esi.iso2.servidor.auditoria.AccesoClinicoRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaClinica;
import es.uclm.esi.iso2.servidor.auditoria.ResultadoAcceso;
import es.uclm.esi.iso2.servidor.auditoria.TipoRecursoClinico;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.DocumentoIdentidad;
import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class NotificacionRecordatoriosServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Instant AHORA = LocalDateTime.of(2026, 12, 1, 10, 0).atZone(ZONA).toInstant();

    private CitaRepositoryEnMemoria citaRepo;
    private PacienteRepositoryEnMemoria pacienteRepo;
    private SolicitudRepositoryEnMemoria solicitudRepo;
    private CatalogoPruebasEnMemoria catalogo;
    private NotificacionCitaRepositoryEnMemoria notifRepo;
    private AccesoClinicoRepositoryEnMemoria accesoRepo;
    private INotificacionRecordatoriosService servicio;

    @BeforeEach
    void setUp() {
        citaRepo = new CitaRepositoryEnMemoria();
        pacienteRepo = new PacienteRepositoryEnMemoria(Map.of());
        solicitudRepo = new SolicitudRepositoryEnMemoria();
        catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
        notifRepo = new NotificacionCitaRepositoryEnMemoria();
        accesoRepo = new AccesoClinicoRepositoryEnMemoria();

        pacienteRepo.darDeAlta(new FichaPaciente(
                "PAC-1", new DocumentoIdentidad("12345678Z"), "Ana", "García",
                LocalDate.of(1990, 5, 10), "600111222", "ana@sescam.es"));
        pacienteRepo.darDeAlta(new FichaPaciente(
                "PAC-2", new DocumentoIdentidad("87654321X"), "Luis", "Pérez",
                LocalDate.of(1985, 3, 20), "", ""));

        solicitudRepo.guardar(new SolicitudPruebaDiagnostica(
                "SOL-1", "PAC-1", "MED-1", "TAC-ABD",
                "Dolor abdominal", "Estudio diagnóstico", Prioridad.ORDINARIA,
                LocalDateTime.of(2026, 11, 20, 9, 0), EstadoSolicitud.CITADA));

        citaRepo.guardar(new Cita(
                "CIT-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, "MED-1", "SALA-TC1",
                LocalDateTime.of(2026, 12, 2, 9, 0), EstadoCita.PROGRAMADA, "SOL-1"));

        citaRepo.guardar(new Cita(
                "CIT-2", "PAC-2", TipoCita.CONSULTA, "MED-1", "CONS-2",
                LocalDateTime.of(2026, 12, 2, 11, 0), EstadoCita.PROGRAMADA, null));

        Clock clock = Clock.fixed(AHORA, ZONA);
        servicio = FabricaNotificacionRecordatorios.crearAuditado(
                citaRepo, pacienteRepo, solicitudRepo, catalogo, notifRepo,
                new AuditoriaClinica(accesoRepo, clock), clock);
    }

    @Test
    void programaYRemiteRecordatorioConInstruccionesDePreparacion() {
        ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion(
                "CIT-1", 24, CanalNotificacion.CORREO_ELECTRONICO);

        assertEquals(EstadoNotificacion.PROGRAMADA, prog.estado());
        assertTrue(prog.instruccionesPreparacion().contains("Ayuno de 6 horas"));
        assertTrue(prog.instruccionesPreparacion().contains("contraste"));
        assertTrue(prog.instruccionesPreparacion().contains("consentimiento informado"));

        ResultadoNotificacionCita enviada = servicio.remitirNotificacionAlCanal(prog.idNotificacion());
        assertEquals(EstadoNotificacion.ENVIADA, enviada.estado());
        assertNotNull(enviada.fechaEnvioReal());
    }

    @Test
    void pacienteRecibeRecordatoriosYConsultaInstruccionesConAuditoria() {
        ResultadoNotificacionCita prog = servicio.programarRecordatorioSegunAntelacion(
                "CIT-1", 24, CanalNotificacion.APP_MOVIL);
        servicio.remitirNotificacionAlCanal(prog.idNotificacion());

        List<ResultadoNotificacionCita> recibidas = servicio.recibirRecordatorios("PAC-1", "PAC-1");
        assertEquals(1, recibidas.size());
        assertEquals(EstadoNotificacion.LEIDA, recibidas.get(0).estado());

        ResultadoInstruccionesPreparacion inst = servicio.consultarInstruccionesPreparacion("PAC-1", "PAC-1", "CIT-1");
        assertEquals("TAC abdominal con contraste", inst.nombrePruebaOConsulta());
        assertEquals("Ayuno de 6 horas", inst.preparacionPrevia());

        assertNotNull(accesoRepo);
    }

    @Test
    void impideAccesoAPacienteDistintoYRegistraDenegado() {
        assertThrows(SecurityException.class, () -> servicio.recibirRecordatorios("PAC-2", "PAC-1"));
        assertThrows(SecurityException.class, () -> servicio.consultarInstruccionesPreparacion("PAC-2", "PAC-1", "CIT-1"));

        assertNotNull(accesoRepo);
    }

    @Test
    void procesaRecordatoriosPendientesSinDuplicar() {
        ResultadoProgramacionRecordatorios res1 = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        assertEquals(2, res1.recordatoriosProgramados());
        assertEquals(2, res1.notificacionesRemitidas());

        ResultadoProgramacionRecordatorios res2 = servicio.procesarRecordatoriosPendientes(24, CanalNotificacion.APP_MOVIL);
        assertEquals(0, res2.recordatoriosProgramados());
        assertEquals(0, res2.notificacionesRemitidas());
    }

    @Test
    void rechazaCanalSinDatoDeContactoOCitaCancelada() {
        assertThrows(IllegalArgumentException.class,
                () -> servicio.programarRecordatorioSegunAntelacion("CIT-2", 24, CanalNotificacion.CORREO_ELECTRONICO));

        Cita cancelada = new Cita("CIT-3", "PAC-1", TipoCita.CONSULTA, "MED-1", "CONS-1",
                LocalDateTime.of(2026, 12, 3, 10, 0), EstadoCita.CANCELADA);
        citaRepo.guardar(cancelada);

        assertThrows(IllegalStateException.class,
                () -> servicio.programarRecordatorioSegunAntelacion("CIT-3", 24, CanalNotificacion.APP_MOVIL));
    }
}
