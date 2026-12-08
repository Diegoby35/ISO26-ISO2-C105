package es.uclm.esi.iso2.servidor.paciente.cancelaciones;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.cancelacion.CancelacionCita;
import es.uclm.esi.iso2.servidor.cancelacion.CancelacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cancelacion.OrigenCancelacion;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;

@DisplayName("CU04 - Solicitud de cancelación de citas programadas")
class CancelacionCitasPacienteServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    /** "Ahora" de los tests: 7 de diciembre de 2026 a las 10:00. */
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 10, 0);

    private final CitaRepositoryEnMemoria citas = new CitaRepositoryEnMemoria();
    private final CancelacionRepositoryEnMemoria cancelaciones = new CancelacionRepositoryEnMemoria();
    private final ICancelacionCitasPacienteService servicio = new CancelacionCitasPacienteServiceImpl(
            new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                    PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-1")))),
            citas, cancelaciones, Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private Cita cita(String id, String paciente, LocalDateTime fecha, EstadoCita estado) {
        Cita cita = new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fecha, estado);
        citas.guardar(cita);
        return cita;
    }

    private ResultadoSolicitudCancelacion cancelar(String idCita, String motivo) {
        return servicio.solicitarCancelacion(PACIENTE, new DatosSolicitudCancelacion(idCita, motivo));
    }

    @Nested
    @DisplayName("CA1 - El paciente solicita la cancelación de una cita programada")
    class Solicitud {

        @Test
        @DisplayName("CE: cancela una cita futura programada y la solicitud queda finalizada con el motivo")
        void cancelaCitaProgramada() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoSolicitudCancelacion resultado = cancelar(" CITA-1 ", "  No puedo ir ese día ");
            // Comprobar
            assertAll(
                    () -> assertEquals("CITA-1", resultado.idCita()),
                    () -> assertEquals(OrigenCancelacion.PACIENTE, resultado.origen()),
                    () -> assertEquals("No puedo ir ese día", resultado.motivo()),
                    () -> assertEquals(AHORA, resultado.fechaHoraCancelacion()),
                    () -> assertEquals(AHORA.plusDays(3), resultado.fechaHoraCita()),
                    () -> assertNotNull(resultado.aviso()),
                    () -> assertTrue(resultado.idCancelacion().startsWith("CAN-")));
        }

        @Test
        @DisplayName("CE: también se puede cancelar una cita reprogramada y una prueba diagnóstica")
        void reprogramadaYPrueba() {
            // Preparar
            cita("CITA-R", PACIENTE, AHORA.plusDays(1), EstadoCita.REPROGRAMADA);
            citas.guardar(new Cita("CITA-P", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "TAC-1", AHORA.plusDays(2),
                    EstadoCita.PROGRAMADA));
            // Ejecutar
            cancelar("CITA-R", "Motivo");
            cancelar("CITA-P", "Motivo");
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-R").orElseThrow().getEstado()),
                    () -> assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-P").orElseThrow().getEstado()));
        }

        @Test
        @DisplayName("VL: el motivo admite hasta 500 caracteres y rechaza 501")
        void longitudMotivo() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            cita("CITA-2", PACIENTE, AHORA.plusDays(2), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar("CITA-1", "m".repeat(501))),
                    () -> assertEquals(500, cancelar("CITA-2", "m".repeat(500)).motivo().length()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("CITA-1").orElseThrow().getEstado()));
        }

        @Test
        @DisplayName("VL: una cita dentro de un minuto todavía se puede cancelar")
        void citaInminente() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusMinutes(1), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertEquals("CITA-1", cancelar("CITA-1", "Imprevisto").idCita());
        }
    }

    @Nested
    @DisplayName("CA1 - Solo el paciente titular de la cita la puede cancelar")
    class Titularidad {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"  ", "PAC-99", "ADMVO-1"})
        @DisplayName("ERR: un usuario que no es paciente no consulta ni cancela (SecurityException)")
        void noPaciente(String usuario) {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarAgenda(usuario)),
                    () -> assertThrows(SecurityException.class, () -> servicio.solicitarCancelacion(usuario,
                            new DatosSolicitudCancelacion("CITA-1", "Motivo"))),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("CITA-1").orElseThrow().getEstado()));
        }

        @Test
        @DisplayName("ERR: el permiso se comprueba antes que los datos")
        void permisoAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.solicitarCancelacion("ADMVO-1", null));
        }

        @Test
        @DisplayName("ERR: la cita de otro paciente y una que no existe dan el mismo error y no cambian nada")
        void citaAjenaOInexistente() {
            // Preparar
            cita("CITA-AJENA", OTRO_PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class, () -> cancelar("CITA-AJENA", "Motivo"));
            SecurityException inexistente = assertThrows(SecurityException.class, () -> cancelar("CITA-NO", "Motivo"));
            // Comprobar
            assertAll(
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertFalse(ajena.getMessage().contains("CITA-AJENA")),
                    () -> assertEquals(EstadoCita.PROGRAMADA, citas.buscarPorId("CITA-AJENA").orElseThrow().getEstado()),
                    () -> assertTrue(cancelaciones.obtenerTodas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA2 - Se registra la cancelación y se actualiza el estado de la cita")
    class Registro {

        @Test
        @DisplayName("CE: la cita pasa a CANCELADA (no se borra) y queda una cancelación con origen PACIENTE")
        void registraCancelacion() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            cancelar("CITA-1", "Motivo");
            // Comprobar
            CancelacionCita registrada = cancelaciones.buscarPorCita("CITA-1").orElseThrow();
            assertAll(
                    () -> assertEquals(EstadoCita.CANCELADA, citas.buscarPorId("CITA-1").orElseThrow().getEstado()),
                    () -> assertEquals(PACIENTE, registrada.idUsuario()),
                    () -> assertEquals(PACIENTE, registrada.idPaciente()),
                    () -> assertEquals(OrigenCancelacion.PACIENTE, registrada.origen()),
                    () -> assertEquals("Motivo", registrada.motivo()));
        }

        @Test
        @DisplayName("CE: el hueco del médico y del paciente queda libre para otra cita")
        void liberaHueco() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            boolean ocupadoAntes = citas.existeConflictoDoctor("MED-1", AHORA.plusDays(3), null);
            // Ejecutar
            cancelar("CITA-1", "Motivo");
            // Comprobar
            assertAll(
                    () -> assertTrue(ocupadoAntes),
                    () -> assertFalse(citas.existeConflictoDoctor("MED-1", AHORA.plusDays(3), null)),
                    () -> assertFalse(citas.existeConflictoPaciente(PACIENTE, AHORA.plusDays(3), null)));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("ERR: sin cita o sin motivo no se cancela (IllegalArgumentException)")
        void datosObligatorios(String vacio) {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar(vacio, "Motivo")),
                    () -> assertThrows(IllegalArgumentException.class, () -> cancelar("CITA-1", vacio)),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.solicitarCancelacion(PACIENTE, null)),
                    () -> assertTrue(cancelaciones.obtenerTodas().isEmpty()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"CANCELADA", "REALIZADA"})
        @DisplayName("ERR: una cita cancelada o realizada no se cancela (IllegalStateException)")
        void estadoNoCancelable(String estado) {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.valueOf(estado));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-1", "Motivo")),
                    () -> assertTrue(cancelaciones.obtenerTodas().isEmpty()));
        }

        @Test
        @DisplayName("VL: una cita que empieza ahora mismo o que ya pasó no se cancela (IllegalStateException)")
        void citaPasada() {
            // Preparar
            cita("CITA-AHORA", PACIENTE, AHORA, EstadoCita.PROGRAMADA);
            cita("CITA-AYER", PACIENTE, AHORA.minusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-AHORA", "Motivo")),
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-AYER", "Motivo")));
        }

        @Test
        @DisplayName("ERR: cancelar dos veces la misma cita falla la segunda y deja una sola cancelación")
        void dobleCancelacion() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            cancelar("CITA-1", "Primera");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> cancelar("CITA-1", "Segunda")),
                    () -> assertEquals(1, cancelaciones.obtenerTodas().size()),
                    () -> assertEquals("Primera", cancelaciones.buscarPorCita("CITA-1").orElseThrow().motivo()));
        }

        @Test
        @DisplayName("ERR: con 8 solicitudes a la vez sobre la misma cita solo una la cancela")
        void solicitudesSimultaneas() throws Exception {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            CountDownLatch salida = new CountDownLatch(1);
            List<Future<Boolean>> resultados = new ArrayList<>();
            // Ejecutar
            for (int i = 0; i < 8; i++) {
                resultados.add(hilos.submit(() -> {
                    salida.await();
                    try {
                        cancelar("CITA-1", "Motivo");
                        return true;
                    } catch (IllegalStateException e) {
                        return false;
                    }
                }));
            }
            salida.countDown();
            int correctas = 0;
            for (Future<Boolean> resultado : resultados) {
                correctas += resultado.get(10, TimeUnit.SECONDS) ? 1 : 0;
            }
            hilos.shutdown();
            // Comprobar
            int total = correctas;
            assertAll(
                    () -> assertEquals(1, total),
                    () -> assertEquals(1, cancelaciones.obtenerTodas().size()));
        }
    }

    @Nested
    @DisplayName("CA3 - La cita cancelada sale de la agenda del paciente")
    class Agenda {

        @Test
        @DisplayName("CE: pendientes de la más próxima a la más lejana, sin pasadas, realizadas, canceladas ni ajenas")
        void pendientes() {
            // Preparar
            cita("CITA-LEJANA", PACIENTE, AHORA.plusDays(10), EstadoCita.PROGRAMADA);
            cita("CITA-PROXIMA", PACIENTE, AHORA.plusDays(1), EstadoCita.REPROGRAMADA);
            cita("CITA-PASADA", PACIENTE, AHORA.minusDays(1), EstadoCita.PROGRAMADA);
            cita("CITA-REALIZADA", PACIENTE, AHORA.minusDays(5), EstadoCita.REALIZADA);
            cita("CITA-CANCELADA", PACIENTE, AHORA.plusDays(4), EstadoCita.CANCELADA);
            cita("CITA-AJENA", OTRO_PACIENTE, AHORA.plusDays(2), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoAgendaPaciente agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, agenda.idPaciente()),
                    () -> assertEquals(List.of("CITA-PROXIMA", "CITA-LEJANA"),
                            agenda.pendientes().stream().map(ResultadoCitaPaciente::idCita).toList()),
                    () -> assertEquals("MED-1", agenda.pendientes().get(0).idDoctor()),
                    () -> assertEquals(EstadoCita.REPROGRAMADA, agenda.pendientes().get(0).estado()));
        }

        @Test
        @DisplayName("CE: tras cancelar, la cita deja las pendientes y aparece como solicitud finalizada")
        void canceladaSaleDePendientes() {
            // Preparar
            cita("CITA-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            cita("CITA-2", PACIENTE, AHORA.plusDays(5), EstadoCita.PROGRAMADA);
            // Ejecutar
            cancelar("CITA-1", "Motivo");
            ResultadoAgendaPaciente agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("CITA-2"),
                            agenda.pendientes().stream().map(ResultadoCitaPaciente::idCita).toList()),
                    () -> assertEquals(1, agenda.canceladas().size()),
                    () -> assertEquals("CITA-1", agenda.canceladas().get(0).idCita()),
                    () -> assertEquals("Motivo", agenda.canceladas().get(0).motivo()),
                    () -> assertNull(agenda.canceladas().get(0).aviso()));
        }

        @Test
        @DisplayName("CE: las canceladas por el administrativo salen sin su motivo interno, de la más reciente a la más antigua")
        void canceladasPorAdministrativo() {
            // Preparar
            cancelaciones.anadir(new CancelacionCita("CAN-A", "CITA-A", PACIENTE, AHORA.plusDays(1),
                    AHORA.minusDays(3), "ADMVO-1", OrigenCancelacion.ADMINISTRATIVO, "Nota interna"));
            cancelaciones.anadir(new CancelacionCita("CAN-B", "CITA-B", PACIENTE, AHORA.plusDays(2),
                    AHORA.minusDays(1), PACIENTE, OrigenCancelacion.PACIENTE, "Viaje"));
            cancelaciones.anadir(new CancelacionCita("CAN-C", "CITA-C", OTRO_PACIENTE, AHORA.plusDays(2),
                    AHORA.minusDays(1), OTRO_PACIENTE, OrigenCancelacion.PACIENTE, "Ajena"));
            // Ejecutar
            List<ResultadoSolicitudCancelacion> canceladas = servicio.consultarAgenda(PACIENTE).canceladas();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("CITA-B", "CITA-A"),
                            canceladas.stream().map(ResultadoSolicitudCancelacion::idCita).toList()),
                    () -> assertEquals("Viaje", canceladas.get(0).motivo()),
                    () -> assertNull(canceladas.get(1).motivo()),
                    () -> assertEquals(OrigenCancelacion.ADMINISTRATIVO, canceladas.get(1).origen()));
        }

        @Test
        @DisplayName("VL: un paciente sin citas tiene la agenda vacía, sin error")
        void agendaVacia() {
            // Ejecutar
            ResultadoAgendaPaciente agenda = servicio.consultarAgenda(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertTrue(agenda.pendientes().isEmpty()),
                    () -> assertTrue(agenda.canceladas().isEmpty()));
        }
    }

    @Test
    @DisplayName("ERR: el servicio exige todas sus dependencias")
    void dependenciasObligatorias() {
        // Preparar
        var control = new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of()));
        Clock reloj = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class,
                        () -> new CancelacionCitasPacienteServiceImpl(null, citas, cancelaciones, reloj)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CancelacionCitasPacienteServiceImpl(control, null, cancelaciones, reloj)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CancelacionCitasPacienteServiceImpl(control, citas, null, reloj)),
                () -> assertThrows(NullPointerException.class,
                        () -> new CancelacionCitasPacienteServiceImpl(control, citas, cancelaciones, null)));
    }
}
