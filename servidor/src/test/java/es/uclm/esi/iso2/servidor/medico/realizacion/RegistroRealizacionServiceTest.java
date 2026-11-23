package es.uclm.esi.iso2.servidor.medico.realizacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.catalogo.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.catalogo.Modalidad;
import es.uclm.esi.iso2.servidor.catalogo.RequisitosPrueba;
import es.uclm.esi.iso2.servidor.catalogo.TipoPrueba;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.ICitaRepository;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.medico.solicitudes.IControlAccesoMedico;
import es.uclm.esi.iso2.servidor.realizacion.IRealizacionRepository;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.ISolicitudRepository;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests del servidor del CU20 (sub-issue #116), agrupados por criterio de aceptación de la issue #32.
 * Clases de equivalencia, valores límite (fecha futura, día de la cita, 1.000 caracteres) y conjetura de
 * errores. "Ahora" es siempre el 20/11/2026 a las 10:00 (reloj fijo).
 */
@DisplayName("CU20 - Registro de realización de la prueba")
class RegistroRealizacionServiceTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDate AYER = AHORA.toLocalDate().minusDays(1);
    private static final String MEDICO = "MED-1";

    /** Rx sin requisitos; TAC con preparación y consentimiento; RM solo con consentimiento. */
    private static final ICatalogoPruebas CATALOGO = new CatalogoPruebasEnMemoria(List.of(
            new TipoPrueba("RX", "Radiografía", Modalidad.RADIOGRAFIA, RequisitosPrueba.ninguno()),
            new TipoPrueba("TAC", "TAC con contraste", Modalidad.TAC,
                    new RequisitosPrueba("Ayuno de 6 horas", true, true, "")),
            new TipoPrueba("RM", "Resonancia", Modalidad.RESONANCIA, new RequisitosPrueba("", false, true, ""))));

    private final IControlAccesoMedico controlAcceso = MEDICO::equals;
    private ICitaRepository citas;
    private ISolicitudRepository solicitudes;
    private IRealizacionRepository realizaciones;
    private RegistroRealizacionServiceImpl servicio;

    @BeforeEach
    void preparar() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        realizaciones = new RealizacionRepositoryEnMemoria();
        servicio = new RegistroRealizacionServiceImpl(controlAcceso, citas, solicitudes, CATALOGO, realizaciones, RELOJ);
        solicitud("SOL-RX", "RX", EstadoSolicitud.CITADA);
        solicitud("SOL-TAC", "TAC", EstadoSolicitud.CITADA);
        solicitud("SOL-RM", "RM", EstadoSolicitud.PENDIENTE);
        cita("CITA-RX", EstadoCita.PROGRAMADA, "SOL-RX");
        cita("CITA-TAC", EstadoCita.PROGRAMADA, "SOL-TAC");
        cita("CITA-RM", EstadoCita.REPROGRAMADA, "SOL-RM");
    }

    private void solicitud(String id, String tipo, EstadoSolicitud estado) {
        solicitudes.guardar(new SolicitudPruebaDiagnostica(id, "PAC-1", MEDICO, tipo, "Indicación", "Justificación",
                Prioridad.ORDINARIA, AYER.minusDays(5).atTime(9, 0), estado));
    }

    private void cita(String id, EstadoCita estado, String idSolicitud) {
        citas.guardar(new Cita(id, "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", AYER.atTime(10, 0),
                estado, idSolicitud));
    }

    private static DatosRealizacion datos(String idCita, LocalDateTime fechaHora, String observaciones) {
        return new DatosRealizacion(idCita, fechaHora, observaciones, false, false);
    }

    private static DatosRealizacion datos(String idCita) {
        return datos(idCita, AYER.atTime(10, 30), "Sin incidencias");
    }

    private EstadoCita estadoCita(String idCita) {
        return citas.buscarPorId(idCita).orElseThrow().getEstado();
    }

    private EstadoSolicitud estadoSolicitud(String idSolicitud) {
        return solicitudes.buscarPorId(idSolicitud).orElseThrow().estado();
    }

    @Nested
    @DisplayName("Permisos: solo un médico autorizado")
    class Permisos {

        @Test
        @DisplayName("C01: un usuario nulo, en blanco o que no es médico no puede registrar ni consultar")
        void usuarioNoAutorizado() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.registrarRealizacion(null, datos("CITA-RX"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.registrarRealizacion("  ", datos("CITA-RX"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.registrarRealizacion("ADMVO-1", datos("CITA-RX"))),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarCita("ADMVO-1", "CITA-RX")),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-RX")));
        }

        @Test
        @DisplayName("C02: los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.registrarRealizacion("ADMVO-1", null));
        }
    }

    @Nested
    @DisplayName("Datos de la realización: fecha, hora y observaciones")
    class Datos {

        @Test
        @DisplayName("C03: faltan los datos o la fecha y hora")
        void datosObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO, null)),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-RX", null, null))));
        }

        @Test
        @DisplayName("C04 (VL): la fecha puede ser ahora mismo, pero no un minuto después")
        void fechaFutura() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA.plusMinutes(1), null))),
                    () -> assertEquals(EstadoCita.REALIZADA,
                            servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA, null)).estadoCita()));
        }

        @Test
        @DisplayName("C05 (VL): observaciones de 1.000 caracteres se aceptan y de 1.001 se rechazan")
        void longitudObservaciones() {
            // Preparar
            String limite = "a".repeat(IRegistroRealizacionService.MAX_OBSERVACIONES);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA, limite + "a"))),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-RX")),
                    () -> assertEquals(limite, servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA, limite))
                            .realizacion().observaciones()));
        }

        @Test
        @DisplayName("C06: las observaciones en blanco se guardan como null y las demás sin espacios")
        void observacionesNormalizadas() {
            // Ejecutar
            ResultadoRealizacion enBlanco = servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA, "   "));
            ResultadoRealizacion conTexto = servicio.registrarRealizacion(MEDICO,
                    new DatosRealizacion("CITA-RM", AHORA, "  Paciente nervioso ", false, true));
            // Comprobar
            assertAll(
                    () -> assertNull(enBlanco.realizacion().observaciones()),
                    () -> assertEquals("Paciente nervioso", conTexto.realizacion().observaciones()));
        }
    }

    @Nested
    @DisplayName("CA1: solo se puede registrar una prueba que tenga cita asignada")
    class CitaAsignada {

        @Test
        @DisplayName("C07: una cita nula, en blanco o que no existe se rechaza")
        void citaNoExiste() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos(null))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos(" "))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-NO-EXISTE"))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.consultarCita(MEDICO, null)));
        }

        @Test
        @DisplayName("C08: una cita de consulta no es una prueba diagnóstica")
        void citaDeConsulta() {
            // Preparar
            citas.guardar(new Cita("CITA-CONS", "PAC-1", TipoCita.CONSULTA, "MED-1", null, AYER.atTime(9, 0)));
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO, datos("CITA-CONS")));
        }

        @Test
        @DisplayName("C09: una cita sin solicitud, con una solicitud que no existe o de un tipo fuera del catálogo")
        void citaSinSolicitudValida() {
            // Preparar
            cita("CITA-SIN-SOL", EstadoCita.PROGRAMADA, null);
            cita("CITA-SOL-PERDIDA", EstadoCita.PROGRAMADA, "SOL-NO-EXISTE");
            solicitud("SOL-RARA", "ECO-DESCONOCIDA", EstadoSolicitud.CITADA);
            cita("CITA-TIPO-RARO", EstadoCita.PROGRAMADA, "SOL-RARA");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-SIN-SOL"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-SOL-PERDIDA"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.consultarCita(MEDICO, "CITA-TIPO-RARO")));
        }
    }

    @Nested
    @DisplayName("CA2: no se puede registrar dos veces la realización de la misma cita")
    class SinDuplicados {

        @Test
        @DisplayName("C10: un segundo registro se rechaza y no cambia el primero")
        void segundoRegistro() {
            // Preparar
            servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA.minusHours(1), "Primero"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA, "Segundo"))),
                    () -> assertEquals("Primero", realizaciones.buscarPorCita("CITA-RX").orElseThrow().observaciones()));
        }

        @Test
        @DisplayName("C11: una cita cancelada o con la solicitud cancelada no se puede realizar")
        void cancelada() {
            // Preparar
            cita("CITA-CANCELADA", EstadoCita.CANCELADA, "SOL-RX");
            solicitud("SOL-CANCELADA", "RX", EstadoSolicitud.CANCELADA);
            cita("CITA-SOL-CANCELADA", EstadoCita.PROGRAMADA, "SOL-CANCELADA");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-CANCELADA"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> servicio.registrarRealizacion(MEDICO, datos("CITA-SOL-CANCELADA"))),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-SOL-CANCELADA")));
        }

        @ParameterizedTest(name = "solicitud {0} con la cita programada: se rechaza")
        @EnumSource(value = EstadoSolicitud.class, names = {"REALIZADA", "INFORMADA", "CANCELADA"})
        @DisplayName("C22: solo se realiza una solicitud PENDIENTE o CITADA (D-20); con otro estado se rechaza y nada cambia")
        void estadoDeLaSolicitud(EstadoSolicitud estado) {
            // Preparar
            solicitud("SOL-" + estado, "RX", estado);
            cita("CITA-" + estado, EstadoCita.PROGRAMADA, "SOL-" + estado);
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarRealizacion(MEDICO, datos("CITA-" + estado)));
            // Comprobar
            assertAll(
                    () -> assertEquals("La solicitud de la prueba no se puede realizar; está " + estado, error.getMessage()),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-" + estado)),
                    () -> assertEquals(estado, estadoSolicitud("SOL-" + estado)),
                    () -> assertTrue(realizaciones.buscarPorCita("CITA-" + estado).isEmpty()));
        }

        @Test
        @DisplayName("C23: una cita cuya solicitud es de otro paciente es incoherente: no se abre ni se registra")
        void solicitudDeOtroPaciente() {
            // Preparar
            solicitudes.guardar(new SolicitudPruebaDiagnostica("SOL-OTRO", "PAC-2", MEDICO, "RX", "Indicación",
                    "Justificación", Prioridad.ORDINARIA, AYER.minusDays(5).atTime(9, 0), EstadoSolicitud.CITADA));
            cita("CITA-CRUZADA", EstadoCita.PROGRAMADA, "SOL-OTRO");
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.registrarRealizacion(MEDICO, datos("CITA-CRUZADA")));
            // Comprobar
            assertAll(
                    () -> assertEquals("La solicitud vinculada a la cita es de otro paciente", error.getMessage()),
                    () -> assertThrows(IllegalStateException.class, () -> servicio.consultarCita(MEDICO, "CITA-CRUZADA")),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-CRUZADA")),
                    () -> assertEquals(EstadoSolicitud.CITADA, estadoSolicitud("SOL-OTRO")));
        }

        @Test
        @DisplayName("C24: varias peticiones a la vez sobre la misma cita (y por dos instancias del servicio): solo una registra")
        void registrosALaVez() throws InterruptedException {
            // Preparar
            RegistroRealizacionServiceImpl otraInstancia = new RegistroRealizacionServiceImpl(controlAcceso, citas,
                    solicitudes, CATALOGO, realizaciones, RELOJ);
            int hilos = 8;
            ExecutorService ejecutor = Executors.newFixedThreadPool(hilos);
            CountDownLatch salida = new CountDownLatch(1);
            AtomicInteger correctas = new AtomicInteger();
            AtomicInteger rechazadas = new AtomicInteger();
            for (int i = 0; i < hilos; i++) {
                RegistroRealizacionServiceImpl instancia = i % 2 == 0 ? servicio : otraInstancia;
                String observaciones = "Hilo " + i;
                ejecutor.execute(() -> {
                    try {
                        salida.await();
                        instancia.registrarRealizacion(MEDICO, datos("CITA-RX", AHORA.minusHours(1), observaciones));
                        correctas.incrementAndGet();
                    } catch (IllegalStateException e) {
                        rechazadas.incrementAndGet();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            // Ejecutar
            salida.countDown();
            ejecutor.shutdown();
            assertTrue(ejecutor.awaitTermination(10, TimeUnit.SECONDS));
            // Comprobar
            assertAll(
                    () -> assertEquals(1, correctas.get()),
                    () -> assertEquals(hilos - 1, rechazadas.get()),
                    () -> assertEquals(EstadoCita.REALIZADA, estadoCita("CITA-RX")),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-RX")));
        }
    }

    @Nested
    @DisplayName("CA3: preparación previa y consentimiento confirmados cuando se exigen")
    class Requisitos {

        @Test
        @DisplayName("C12: sin confirmar la preparación o el consentimiento que exige el TAC, no se realiza")
        void faltaConfirmacion() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO,
                            new DatosRealizacion("CITA-TAC", AHORA, null, false, true))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO,
                            new DatosRealizacion("CITA-TAC", AHORA, null, true, false))),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO,
                            new DatosRealizacion("CITA-RM", AHORA, null, true, false))),
                    () -> assertEquals(EstadoCita.PROGRAMADA, estadoCita("CITA-TAC")),
                    () -> assertEquals(EstadoSolicitud.CITADA, estadoSolicitud("SOL-TAC")),
                    () -> assertTrue(realizaciones.buscarPorCita("CITA-TAC").isEmpty()));
        }

        @Test
        @DisplayName("C13: con las dos confirmaciones el TAC se realiza; la Rx no exige ninguna")
        void confirmado() {
            // Ejecutar
            ResultadoRealizacion tac = servicio.registrarRealizacion(MEDICO,
                    new DatosRealizacion("CITA-TAC", AHORA, null, true, true));
            ResultadoRealizacion rx = servicio.registrarRealizacion(MEDICO, datos("CITA-RX"));
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoCita.REALIZADA, tac.estadoCita()),
                    () -> assertEquals(EstadoCita.REALIZADA, rx.estadoCita()));
        }

        @Test
        @DisplayName("C14 (VL): la prueba puede realizarse el día de la cita, incluso antes de su hora, pero no el día anterior")
        void diaDeLaCita() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.registrarRealizacion(MEDICO,
                            datos("CITA-RX", AYER.minusDays(1).atTime(23, 59), null))),
                    () -> assertEquals(EstadoCita.REALIZADA, servicio.registrarRealizacion(MEDICO,
                            datos("CITA-RX", AYER.atTime(0, 0), null)).estadoCita()));
        }
    }

    @Nested
    @DisplayName("CA4: se guardan fecha, hora y observaciones y se devuelve el nuevo estado")
    class Guardado {

        @Test
        @DisplayName("C15: la cita y la solicitud pasan a REALIZADA y se guarda el registro completo")
        void registroCompleto() {
            // Preparar
            LocalDateTime fecha = AYER.atTime(10, 25);
            // Ejecutar
            ResultadoRealizacion resultado = servicio.registrarRealizacion(" MED-1 ",
                    new DatosRealizacion(" CITA-TAC ", fecha, "Contraste bien tolerado", true, true));
            // Comprobar
            RegistroRealizacion registro = realizaciones.buscarPorCita("CITA-TAC").orElseThrow();
            assertAll(
                    () -> assertEquals(EstadoCita.REALIZADA, estadoCita("CITA-TAC")),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-TAC")),
                    () -> assertEquals(new RegistroRealizacion("CITA-TAC", "SOL-TAC", MEDICO, fecha,
                            "Contraste bien tolerado", true, true), registro),
                    () -> assertEquals(registro, resultado.realizacion()),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, resultado.estadoSolicitud()),
                    () -> assertFalse(resultado.registrable()));
        }

        @Test
        @DisplayName("C16: una cita reprogramada con la solicitud aún PENDIENTE también se puede realizar")
        void reprogramadaYPendiente() {
            // Ejecutar
            servicio.registrarRealizacion(MEDICO, new DatosRealizacion("CITA-RM", AHORA, null, false, true));
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoCita.REALIZADA, estadoCita("CITA-RM")),
                    () -> assertEquals(EstadoSolicitud.REALIZADA, estadoSolicitud("SOL-RM")));
        }
    }

    @Nested
    @DisplayName("Consulta de la cita antes y después de registrar")
    class Consulta {

        @Test
        @DisplayName("C17: abrir una cita pendiente devuelve el tipo, los requisitos y que es registrable")
        void citaPendiente() {
            // Ejecutar
            ResultadoRealizacion tac = servicio.consultarCita(MEDICO, "CITA-TAC");
            ResultadoRealizacion rx = servicio.consultarCita(MEDICO, " CITA-RX ");
            // Comprobar
            assertAll(
                    () -> assertEquals("TAC con contraste", tac.nombreTipoPrueba()),
                    () -> assertEquals("TAC", tac.codigoTipoPrueba()),
                    () -> assertEquals("SALA-1", tac.idSalaOEquipo()),
                    () -> assertEquals(AYER.atTime(10, 0), tac.fechaHoraCita()),
                    () -> assertTrue(tac.requierePreparacion()),
                    () -> assertTrue(tac.requiereConsentimiento()),
                    () -> assertTrue(tac.registrable()),
                    () -> assertNull(tac.realizacion()),
                    () -> assertFalse(rx.requierePreparacion()),
                    () -> assertFalse(rx.requiereConsentimiento()),
                    () -> assertEquals(EstadoSolicitud.CITADA, rx.estadoSolicitud()));
        }

        @Test
        @DisplayName("C18: después de registrar, la consulta muestra la realización y ya no es registrable")
        void citaRealizada() {
            // Preparar
            servicio.registrarRealizacion(MEDICO, datos("CITA-RX"));
            // Ejecutar
            ResultadoRealizacion resultado = servicio.consultarCita(MEDICO, "CITA-RX");
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoCita.REALIZADA, resultado.estadoCita()),
                    () -> assertEquals("Sin incidencias", resultado.realizacion().observaciones()),
                    () -> assertFalse(resultado.registrable()));
        }

        @Test
        @DisplayName("C19: una cita cancelada se puede consultar pero no es registrable")
        void citaCancelada() {
            // Preparar
            cita("CITA-CANCELADA", EstadoCita.CANCELADA, "SOL-RX");
            // Ejecutar y comprobar
            assertFalse(servicio.consultarCita(MEDICO, "CITA-CANCELADA").registrable());
        }
    }

    @Nested
    @DisplayName("Construcción del servicio y de sus datos")
    class Construccion {

        @Test
        @DisplayName("C20: el servicio exige todas sus dependencias")
        void dependenciasObligatorias() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            null, citas, solicitudes, CATALOGO, realizaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            controlAcceso, null, solicitudes, CATALOGO, realizaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            controlAcceso, citas, null, CATALOGO, realizaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            controlAcceso, citas, solicitudes, null, realizaciones, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            controlAcceso, citas, solicitudes, CATALOGO, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new RegistroRealizacionServiceImpl(
                            controlAcceso, citas, solicitudes, CATALOGO, realizaciones, null)));
        }

        @Test
        @DisplayName("C21: un resultado sin preparación indicada no exige preparación; uno reprogramado es registrable")
        void resultadoSinPreparacion() {
            // Ejecutar
            ResultadoRealizacion resultado = new ResultadoRealizacion("C", AHORA, "S", "RX", "Rx", null, false,
                    EstadoCita.REPROGRAMADA, EstadoSolicitud.CITADA, null);
            // Comprobar
            assertAll(
                    () -> assertEquals("", resultado.preparacionPrevia()),
                    () -> assertFalse(resultado.requierePreparacion()),
                    () -> assertTrue(resultado.registrable()));
        }
    }
}
