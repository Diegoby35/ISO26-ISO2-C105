package es.uclm.esi.iso2.servidor.paciente.notificaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.notificacion.CanalNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.EnvioNotificacionesSimulado;
import es.uclm.esi.iso2.servidor.notificacion.EstadoNotificacion;
import es.uclm.esi.iso2.servidor.notificacion.NotificacionCitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.DatosSolicitudCancelacion;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.FabricaCancelacionCitasPaciente;
import es.uclm.esi.iso2.servidor.paciente.cancelaciones.ICancelacionCitasPacienteService;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Integración del CU05 con el CU04 (D-40, D-43): los dos servicios comparten las citas, como en
 * {@code AplicacionClienteWeb}. Si el paciente cancela una cita por el CU04, el CU05 no le programa ni le manda
 * recordatorios de esa cita, pero sí de las demás.
 */
@DisplayName("CU05 + CU04 - No se envían recordatorios de una cita que el paciente ha cancelado")
class RecordatoriosConCancelacionPacienteTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** Hoy a las 10:00: la consulta del CU04 es dentro de 4 días y la prueba dentro de 6. */
    private static final Clock RELOJ = Clock.fixed(LocalDate.of(2026, 12, 1).atTime(10, 0).atZone(ZONA).toInstant(), ZONA);
    /** Antelación que cubre las dos citas del paciente. */
    private static final int UNA_SEMANA = 7 * 24;
    private static final String PACIENTE = FabricaCancelacionCitasPaciente.PACIENTE_EJEMPLO;
    private static final String CONSULTA = FabricaCancelacionCitasPaciente.CITA_CONSULTA;
    private static final String PRUEBA = FabricaCancelacionCitasPaciente.CITA_PRUEBA;

    private NotificacionCitaRepositoryEnMemoria notificaciones;
    private EnvioNotificacionesSimulado envio;
    private ICancelacionCitasPacienteService cancelacion;
    private INotificacionRecordatoriosService recordatorios;

    @BeforeEach
    void setUp() {
        CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
        IPacienteRepository pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        cancelacion = FabricaCancelacionCitasPaciente.crearConDatosDeEjemplo(citas, new CancelacionRepositoryEnMemoria(),
                pacientes, RELOJ);
        notificaciones = new NotificacionCitaRepositoryEnMemoria();
        envio = new EnvioNotificacionesSimulado();
        recordatorios = FabricaNotificacionRecordatorios.crear(citas, pacientes, new SolicitudRepositoryEnMemoria(),
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), notificaciones, envio, RELOJ);
    }

    private boolean enviadoDe(String cita) {
        return envio.envios().stream().anyMatch(e -> e.notificacion().idCita().equals(cita));
    }

    @Test
    @DisplayName("cancelada antes de procesar: no se programa ni se envía; la otra cita sí")
    void canceladaAntesDeProcesar() {
        // Preparar
        cancelacion.solicitarCancelacion(PACIENTE, new DatosSolicitudCancelacion(CONSULTA, "No puedo ir"));
        // Ejecutar
        recordatorios.procesarRecordatoriosPendientes(UNA_SEMANA, CanalNotificacion.APP_MOVIL);
        // Comprobar
        assertAll(
                () -> assertTrue(notificaciones.buscarPorCita(CONSULTA).isEmpty()),
                () -> assertFalse(enviadoDe(CONSULTA)),
                () -> assertTrue(enviadoDe(PRUEBA)),
                () -> assertTrue(recordatorios.recibirRecordatorios(PACIENTE, PACIENTE).stream()
                        .noneMatch(r -> r.idCita().equals(CONSULTA))));
    }

    @Test
    @DisplayName("cancelada con el recordatorio ya programado: no se envía y el recordatorio queda anulado")
    void canceladaConRecordatorioProgramado() {
        // Preparar
        String id = recordatorios.programarRecordatorioSegunAntelacion(CONSULTA, UNA_SEMANA, CanalNotificacion.APP_MOVIL)
                .idNotificacion();
        cancelacion.solicitarCancelacion(PACIENTE, new DatosSolicitudCancelacion(CONSULTA, "No puedo ir"));
        // Ejecutar
        recordatorios.procesarRecordatoriosPendientes(UNA_SEMANA, CanalNotificacion.APP_MOVIL);
        // Comprobar
        assertAll(
                () -> assertFalse(enviadoDe(CONSULTA)),
                () -> assertEquals(EstadoNotificacion.CANCELADA, notificaciones.buscarPorId(id).orElseThrow().estado()),
                () -> assertTrue(recordatorios.recibirRecordatorios(PACIENTE, PACIENTE).stream()
                        .noneMatch(r -> r.idCita().equals(CONSULTA))));
    }
}
