package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.citas.FabricaGestionCitasAdmin;
import es.uclm.esi.iso2.servidor.administracion.citas.IGestionCitasAdminService;
import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EnvioNotificacionesSimulado;
import es.uclm.esi.iso2.servidor.notificacion.EnvioNotificacionesSimulado.EnvioRealizado;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Integración del CU05 con el CU25 (D-43): los dos servicios comparten las citas, como en
 * {@code AplicacionClienteWeb}. El CU25 reprograma una cita manteniendo su identificador y cambiando solo la fecha
 * (D-12); el recordatorio lleva la fecha de la cita en su identificador, así que la nueva fecha tiene un recordatorio
 * nuevo y el de la fecha anterior no se envía.
 */
@DisplayName("CU05 + CU25 - Una cita reprogramada recibe un recordatorio nuevo con la nueva fecha")
class RecordatoriosConReprogramacionTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** Hoy, 01/12/2026, a las 10:00. La cita de ejemplo del CU25 (CITA-EJ-2, de PAC-1) es el 03/12 a las 12:00. */
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 1).atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
    private static final String ADMINISTRATIVO = FabricaGestionCitasAdmin.ADMINISTRATIVO_EJEMPLO;
    private static final String PACIENTE = "PAC-1";
    private static final String CITA = "CITA-EJ-2";
    private static final LocalDateTime FECHA_ANTERIOR = LocalDateTime.of(2026, 12, 3, 12, 0);
    private static final LocalDateTime FECHA_NUEVA = LocalDateTime.of(2026, 12, 4, 12, 0);
    /** Antelación que cubre la fecha anterior y la nueva. */
    private static final int CUATRO_DIAS = 4 * 24;
    private static final String RECORDATORIO_ANTERIOR =
            NotificacionRecordatoriosServiceImpl.identificador(CITA, FECHA_ANTERIOR, CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
    private static final String RECORDATORIO_NUEVO =
            NotificacionRecordatoriosServiceImpl.identificador(CITA, FECHA_NUEVA, CUATRO_DIAS, CanalNotificacion.APP_MOVIL);

    private NotificacionCitaRepositoryEnMemoria notificaciones;
    private EnvioNotificacionesSimulado envio;
    private IGestionCitasAdminService citasAdmin;
    private INotificacionRecordatoriosService recordatorios;

    @BeforeEach
    void setUp() {
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        citasAdmin = FabricaGestionCitasAdmin.crearConDatosDeEjemplo(citas, RELOJ);
        notificaciones = new NotificacionCitaRepositoryEnMemoria();
        envio = new EnvioNotificacionesSimulado();
        recordatorios = FabricaNotificacionRecordatorios.crear(citas, FabricaGestionPacientes.repositorioDeEjemplo(),
                new SolicitudRepositoryEnMemoria(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(), notificaciones, envio,
                RELOJ);
    }

    private List<EnvioRealizado> enviosDe(String idNotificacion) {
        return envio.envios().stream().filter(e -> e.notificacion().idNotificacion().equals(idNotificacion)).toList();
    }

    private EstadoNotificacion estado(String idNotificacion) {
        return notificaciones.buscarPorId(idNotificacion).orElseThrow().estado();
    }

    @Test
    @DisplayName("el identificador del recordatorio cambia con la fecha de la cita")
    void identificadorConFecha() {
        assertAll(
                () -> assertEquals("NOTIF-CITA-EJ-2-202612031200-96H-APP_MOVIL", RECORDATORIO_ANTERIOR),
                () -> assertNotEquals(RECORDATORIO_ANTERIOR, RECORDATORIO_NUEVO));
    }

    @Test
    @DisplayName("recordatorio ya enviado: tras reprogramar llega uno nuevo con la nueva fecha y el anterior no se reenvía")
    void reprogramadaConRecordatorioEnviado() {
        // Preparar: el sistema envía el recordatorio de la fecha anterior
        recordatorios.procesarRecordatoriosPendientes(CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
        assertEquals(1, enviosDe(RECORDATORIO_ANTERIOR).size());
        // Ejecutar: el administrativo reprograma la cita (CU25) y el sistema vuelve a pasar
        citasAdmin.reprogramarCita(ADMINISTRATIVO, CITA, FECHA_NUEVA);
        ResultadoProgramacionRecordatorios res =
                recordatorios.procesarRecordatoriosPendientes(CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
        // Comprobar
        List<ResultadoNotificacionCita> buzon = recordatorios.recibirRecordatorios(PACIENTE, PACIENTE);
        assertAll(
                () -> assertEquals(1, res.notificacionesRemitidas()),
                () -> assertEquals(1, enviosDe(RECORDATORIO_NUEVO).size()),
                () -> assertEquals(FECHA_NUEVA, enviosDe(RECORDATORIO_NUEVO).get(0).notificacion().fechaHoraCita()),
                () -> assertEquals(1, enviosDe(RECORDATORIO_ANTERIOR).size()),
                () -> assertEquals(EstadoNotificacion.ENVIADA, estado(RECORDATORIO_ANTERIOR)),
                () -> assertTrue(buzon.stream().anyMatch(r -> r.idNotificacion().equals(RECORDATORIO_NUEVO)
                        && r.fechaHoraCita().equals(FECHA_NUEVA))),
                () -> assertTrue(buzon.stream().anyMatch(r -> r.idNotificacion().equals(RECORDATORIO_ANTERIOR)),
                        "el enviado con la fecha anterior se queda en el buzón como historial"));
    }

    @Test
    @DisplayName("recordatorio programado sin enviar: tras reprogramar se anula y se envía el de la nueva fecha")
    void reprogramadaConRecordatorioProgramado() {
        // Preparar: el recordatorio de la fecha anterior está programado, pero aún no se ha enviado
        recordatorios.programarRecordatorioSegunAntelacion(CITA, CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
        // Ejecutar
        citasAdmin.reprogramarCita(ADMINISTRATIVO, CITA, FECHA_NUEVA);
        recordatorios.procesarRecordatoriosPendientes(CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
        // Comprobar
        assertAll(
                () -> assertTrue(enviosDe(RECORDATORIO_ANTERIOR).isEmpty()),
                () -> assertEquals(EstadoNotificacion.CANCELADA, estado(RECORDATORIO_ANTERIOR)),
                () -> assertEquals(1, enviosDe(RECORDATORIO_NUEVO).size()),
                () -> assertEquals(FECHA_NUEVA, enviosDe(RECORDATORIO_NUEVO).get(0).notificacion().fechaHoraCita()),
                () -> assertTrue(recordatorios.recibirRecordatorios(PACIENTE, PACIENTE).stream()
                        .noneMatch(r -> r.idNotificacion().equals(RECORDATORIO_ANTERIOR))));
    }

    @Test
    @DisplayName("ERR: remitir a mano el recordatorio de la fecha anterior lo anula sin enviarlo")
    void remitirElAnterior() {
        // Preparar
        recordatorios.programarRecordatorioSegunAntelacion(CITA, CUATRO_DIAS, CanalNotificacion.APP_MOVIL);
        citasAdmin.reprogramarCita(ADMINISTRATIVO, CITA, FECHA_NUEVA);
        // Ejecutar
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> recordatorios.remitirNotificacionAlCanal(RECORDATORIO_ANTERIOR));
        // Comprobar
        assertAll(
                () -> assertEquals(NotificacionRecordatoriosServiceImpl.CITA_REPROGRAMADA, ex.getMessage()),
                () -> assertEquals(EstadoNotificacion.CANCELADA, estado(RECORDATORIO_ANTERIOR)),
                () -> assertTrue(envio.envios().isEmpty()));
    }
}
