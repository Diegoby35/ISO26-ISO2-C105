package es.uclm.esi.iso2.servidor.paciente.encuestas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RealizacionRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.realizacion.RegistroRealizacion;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU09 - Responder encuesta de satisfacción (issues #43 y #94). Solo JUnit Jupiter:
 * repositorios en memoria reales, el control de acceso del paciente (D-39) y un reloj fijo. Los casos se agrupan
 * por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de
 * errores (ERR).
 */
@DisplayName("CU09 - Responder encuesta de satisfacción")
class EncuestaSatisfaccionServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 13, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private CitaRepositoryEnMemoria citas;
    private SolicitudRepositoryEnMemoria solicitudes;
    private RealizacionRepositoryEnMemoria realizaciones;
    private EncuestaRepositoryEnMemoria encuestas;
    private ControlAccesoPacienteRegistrado controlAcceso;
    private IEncuestaSatisfaccionService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        realizaciones = new RealizacionRepositoryEnMemoria();
        encuestas = new EncuestaRepositoryEnMemoria();
        controlAcceso = new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-2"))));
        servicio = new EncuestaSatisfaccionServiceImpl(controlAcceso, citas, solicitudes,
                CatalogoPruebasEnMemoria.conDatosDeEjemplo(), realizaciones, encuestas, RELOJ);
    }

    /** Prueba con solicitud del catálogo; si está realizada, con su registro de realización una hora después. */
    private void prueba(String id, String paciente, String codigo, LocalDateTime fecha, EstadoCita estado) {
        String idSolicitud = "SOL-" + id;
        solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, paciente, "MED-1", codigo, "Indicación",
                "Justificación", Prioridad.ORDINARIA, fecha.minusDays(10), EstadoSolicitud.REALIZADA));
        citas.guardar(new Cita(id, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-1", fecha, estado, idSolicitud));
        if (estado == EstadoCita.REALIZADA) {
            realizaciones.guardar(new RegistroRealizacion(id, idSolicitud, "MED-1", fecha.plusHours(1), "", true, true));
        }
    }

    private void realizada(String id) {
        prueba(id, PACIENTE, "RX-TORAX", AHORA.minusDays(2), EstadoCita.REALIZADA);
    }

    private static List<String> ids(List<PruebaEncuesta> pruebas) {
        return pruebas.stream().map(PruebaEncuesta::idPrueba).toList();
    }

    @Nested
    @DisplayName("CA1 - Solo se puede responder la encuesta de una prueba realizada")
    class SoloRealizadas {

        @Test
        @DisplayName("CE: lista solo sus pruebas realizadas, de la más reciente a la más antigua, con su tipo y fecha")
        void listado() {
            // Preparar
            prueba("P-ANTIGUA", PACIENTE, "ECO-ABD", AHORA.minusDays(30), EstadoCita.REALIZADA);
            prueba("P-RECIENTE", PACIENTE, "RX-TORAX", AHORA.minusDays(2), EstadoCita.REALIZADA);
            prueba("P-PROGRAMADA", PACIENTE, "RX-TORAX", AHORA.plusDays(5), EstadoCita.PROGRAMADA);
            citas.guardar(new Cita("C-CONSULTA", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.minusDays(1),
                    EstadoCita.REALIZADA));
            prueba("P-OTRO", OTRO_PACIENTE, "RX-TORAX", AHORA.minusDays(3), EstadoCita.REALIZADA);
            // Ejecutar
            ResultadoEncuestas resultado = servicio.consultarEncuestas(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, resultado.idPaciente()),
                    () -> assertEquals(List.of("P-RECIENTE", "P-ANTIGUA"), ids(resultado.pruebas())),
                    () -> assertEquals("Radiografía de tórax", resultado.pruebas().get(0).tipoPrueba()),
                    () -> assertEquals(AHORA.minusDays(2).plusHours(1), resultado.pruebas().get(0).fechaRealizacion()),
                    () -> assertEquals(List.of("P-RECIENTE", "P-ANTIGUA"), ids(resultado.porResponder())),
                    () -> assertTrue(resultado.respondidas().isEmpty()));
        }

        @Test
        @DisplayName("ERR: una prueba sin registro de realización usa la fecha de la cita; sin tipo conocido, un nombre genérico")
        void datosIncompletos() {
            // Preparar
            citas.guardar(new Cita("P-SIN-DATOS", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, null,
                    AHORA.minusDays(4), EstadoCita.REALIZADA));
            // Ejecutar
            PruebaEncuesta prueba = servicio.consultarEncuestas(PACIENTE).pruebas().get(0);
            // Comprobar
            assertAll(
                    () -> assertEquals(EncuestaSatisfaccionServiceImpl.PRUEBA_SIN_TIPO, prueba.tipoPrueba()),
                    () -> assertEquals(AHORA.minusDays(4), prueba.fechaRealizacion()));
        }

        @ParameterizedTest(name = "{0}")
        @EnumSource(value = EstadoCita.class, names = {"PROGRAMADA", "REPROGRAMADA", "CANCELADA"})
        @DisplayName("ERR: una prueba que no se ha realizado no se puede valorar")
        void noRealizada(EstadoCita estado) {
            // Preparar
            prueba("P-1", PACIENTE, "RX-TORAX", AHORA.plusDays(3), estado);
            // Ejecutar y comprobar
            assertThrows(IllegalStateException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("P-1", 5, null)));
            assertTrue(encuestas.obtenerTodas().isEmpty());
        }

        @Test
        @DisplayName("ERR: una consulta médica, aunque esté realizada, no tiene encuesta")
        void consulta() {
            // Preparar
            citas.guardar(new Cita("C-1", PACIENTE, TipoCita.CONSULTA, "MED-1", null, AHORA.minusDays(1),
                    EstadoCita.REALIZADA));
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("C-1", 5, null)));
        }
    }

    @Nested
    @DisplayName("CA2 - Se puntúa y se puede añadir un comentario opcional")
    class Puntuacion {

        @Test
        @DisplayName("CE: registra la puntuación y el comentario sin espacios alrededor, con el momento de la respuesta")
        void conComentario() {
            // Preparar
            realizada("P-1");
            // Ejecutar
            ResultadoRespuestaEncuesta resultado = servicio.responder(PACIENTE,
                    new DatosEncuesta(" P-1 ", 4, "  Muy amables  "));
            // Comprobar
            assertAll(
                    () -> assertEquals(new EncuestaSatisfaccion("P-1", PACIENTE, 4, "Muy amables", AHORA),
                            encuestas.buscarPorPrueba("P-1").orElseThrow()),
                    () -> assertTrue(resultado.prueba().respondida()),
                    () -> assertEquals(4, resultado.prueba().puntuacion()),
                    () -> assertEquals("Muy amables", resultado.prueba().comentario()),
                    () -> assertTrue(resultado.aviso().contains("Gracias")));
        }

        @Test
        @DisplayName("CE: el comentario es opcional (null, vacío o solo espacios se guarda como sin comentario)")
        void sinComentario() {
            // Preparar
            realizada("P-1");
            realizada("P-2");
            // Ejecutar
            servicio.responder(PACIENTE, new DatosEncuesta("P-1", 3, null));
            servicio.responder(PACIENTE, new DatosEncuesta("P-2", 3, "   "));
            // Comprobar
            assertAll(
                    () -> assertNull(encuestas.buscarPorPrueba("P-1").orElseThrow().comentario()),
                    () -> assertNull(encuestas.buscarPorPrueba("P-2").orElseThrow().comentario()));
        }

        @ParameterizedTest(name = "puntuación {0}")
        @ValueSource(ints = {1, 5})
        @DisplayName("VL: las puntuaciones 1 y 5 son válidas")
        void puntuacionEnLosLimites(int puntuacion) {
            // Preparar
            realizada("P-1");
            // Ejecutar
            ResultadoRespuestaEncuesta resultado = servicio.responder(PACIENTE, new DatosEncuesta("P-1", puntuacion, null));
            // Comprobar
            assertEquals(puntuacion, resultado.prueba().puntuacion());
        }

        @ParameterizedTest(name = "puntuación {0}")
        @ValueSource(ints = {0, 6, -1})
        @DisplayName("VL: las puntuaciones 0 y 6 (y negativas) no son válidas")
        void puntuacionFueraDeLimites(int puntuacion) {
            // Preparar
            realizada("P-1");
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("P-1", puntuacion, null)));
            assertTrue(encuestas.obtenerTodas().isEmpty());
        }

        @Test
        @DisplayName("VL: un comentario de 500 caracteres vale; de 501, no")
        void longitudDelComentario() {
            // Preparar
            realizada("P-1");
            realizada("P-2");
            String justo = "c".repeat(EncuestaSatisfaccionServiceImpl.MAX_COMENTARIO);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.responder(PACIENTE, new DatosEncuesta("P-1", 3, justo + "c"))),
                    () -> assertEquals(justo,
                            servicio.responder(PACIENTE, new DatosEncuesta("P-2", 3, justo)).prueba().comentario()));
        }

        @Test
        @DisplayName("ERR: sin datos, sin prueba o sin puntuación pide lo que falta")
        void faltanDatos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.responder(PACIENTE, null)),
                    () -> assertEquals("Indique la prueba que valora.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.responder(PACIENTE, new DatosEncuesta(" ", 3, null))).getMessage()),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> servicio.responder(PACIENTE, new DatosEncuesta(null, 3, null))),
                    () -> assertEquals("Puntúe la prueba de 1 a 5.", assertThrows(IllegalArgumentException.class,
                            () -> servicio.responder(PACIENTE, new DatosEncuesta("P-1", null, null))).getMessage()));
        }
    }

    @Nested
    @DisplayName("CA3 - Hay una única respuesta por prueba")
    class UnaPorPrueba {

        @Test
        @DisplayName("ERR: una prueba ya valorada no admite otra respuesta y se conserva la primera")
        void segundaRespuesta() {
            // Preparar
            realizada("P-1");
            servicio.responder(PACIENTE, new DatosEncuesta("P-1", 2, "Primera"));
            // Ejecutar
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("P-1", 5, "Segunda")));
            // Comprobar
            assertAll(
                    () -> assertTrue(error.getMessage().contains("Ya valoró esta prueba el 13/12/2026")),
                    () -> assertEquals(1, encuestas.obtenerTodas().size()),
                    () -> assertEquals("Primera", encuestas.buscarPorPrueba("P-1").orElseThrow().comentario()));
        }

        @Test
        @DisplayName("CE: tras responder, la prueba pasa de por responder a respondidas con su respuesta")
        void pasaARespondidas() {
            // Preparar
            realizada("P-1");
            realizada("P-2");
            servicio.responder(PACIENTE, new DatosEncuesta("P-1", 5, null));
            // Ejecutar
            ResultadoEncuestas resultado = servicio.consultarEncuestas(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("P-1"), ids(resultado.respondidas())),
                    () -> assertEquals(List.of("P-2"), ids(resultado.porResponder())),
                    () -> assertEquals(AHORA, resultado.respondidas().get(0).respondidaEn()));
        }

        @Test
        @DisplayName("ERR: 8 respuestas a la vez a la misma prueba registran solo una")
        void respuestasSimultaneas() throws Exception {
            // Preparar
            realizada("P-1");
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            List<Future<?>> tareas = new ArrayList<>();
            // Ejecutar
            for (int i = 0; i < 8; i++) {
                tareas.add(hilos.submit(() -> {
                    try {
                        servicio.responder(PACIENTE, new DatosEncuesta("P-1", 4, null));
                    } catch (IllegalStateException ignorada) {
                        // Las que llegan después de la primera fallan, como se espera
                    }
                }));
            }
            for (Future<?> tarea : tareas) {
                tarea.get();
            }
            hilos.shutdown();
            assertTrue(hilos.awaitTermination(5, TimeUnit.SECONDS));
            // Comprobar
            assertEquals(1, encuestas.obtenerTodas().size());
        }

        @Test
        @DisplayName("ERR: el registro rechaza una segunda respuesta, trata los identificadores vacíos y ordena por paciente")
        void registro() {
            // Preparar
            encuestas.anadir(new EncuestaSatisfaccion("P-1", PACIENTE, 3, null, AHORA.minusDays(2)));
            encuestas.anadir(new EncuestaSatisfaccion("P-2", PACIENTE, 4, null, AHORA.minusDays(1)));
            encuestas.anadir(new EncuestaSatisfaccion("P-3", OTRO_PACIENTE, 5, null, AHORA));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> encuestas.anadir(new EncuestaSatisfaccion("P-1", PACIENTE, 1, null, AHORA))),
                    () -> assertThrows(NullPointerException.class, () -> encuestas.anadir(null)),
                    () -> assertEquals(List.of("P-2", "P-1"), encuestas.buscarPorPaciente(" " + PACIENTE + " ")
                            .stream().map(EncuestaSatisfaccion::idPrueba).toList()),
                    () -> assertTrue(encuestas.buscarPorPaciente(null).isEmpty()),
                    () -> assertTrue(encuestas.buscarPorPaciente(" ").isEmpty()),
                    () -> assertTrue(encuestas.buscarPorPrueba(null).isEmpty()),
                    () -> assertTrue(encuestas.buscarPorPrueba(" ").isEmpty()),
                    () -> assertEquals(3, encuestas.obtenerTodas().size()));
        }
    }

    @Nested
    @DisplayName("Permisos (D-39)")
    class Permisos {

        @Test
        @DisplayName("ERR: quien no es paciente no consulta ni responde, aunque además falten datos")
        void noPaciente() {
            // Preparar
            realizada("P-1");
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarEncuestas("MED-1")),
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarEncuestas(null)),
                    () -> assertThrows(SecurityException.class,
                            () -> servicio.responder("MED-1", new DatosEncuesta("P-1", 5, null))),
                    () -> assertThrows(SecurityException.class, () -> servicio.responder("MED-1", null)));
            assertTrue(encuestas.obtenerTodas().isEmpty());
        }

        @Test
        @DisplayName("ERR: una prueba de otro paciente y una que no existe dan el mismo error, sin identificadores")
        void pruebaAjenaOInexistente() {
            // Preparar
            prueba("P-OTRO", OTRO_PACIENTE, "RX-TORAX", AHORA.minusDays(3), EstadoCita.REALIZADA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("P-OTRO", 5, null)));
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> servicio.responder(PACIENTE, new DatosEncuesta("P-NO", 5, null)));
            // Comprobar
            assertAll(
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertFalse(ajena.getMessage().contains("P-OTRO")),
                    () -> assertTrue(encuestas.obtenerTodas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("Fábrica y modelo")
    class FabricaYModelo {

        @Test
        @DisplayName("CE: la fábrica monta el paciente de ejemplo con una prueba por valorar y otra ya valorada")
        void fabrica() {
            // Preparar
            IEncuestaSatisfaccionService ejemplo = FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    new RealizacionRepositoryEnMemoria(), new EncuestaRepositoryEnMemoria(),
                    new RegistroPacientesEnMemoria(Map.of(FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO, Set.of("MED-1"),
                            FabricaEncuestaSatisfaccion.OTRO_PACIENTE_EJEMPLO, Set.of("MED-1"))),
                    CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ);
            // Ejecutar
            ResultadoEncuestas resultado = ejemplo.consultarEncuestas(FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaEncuestaSatisfaccion.PRUEBA_POR_VALORAR), ids(resultado.porResponder())),
                    () -> assertEquals(List.of(FabricaEncuestaSatisfaccion.PRUEBA_VALORADA), ids(resultado.respondidas())),
                    () -> assertEquals("Mamografía", resultado.porResponder().get(0).tipoPrueba()),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.responder(
                            FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO,
                            new DatosEncuesta(FabricaEncuestaSatisfaccion.PRUEBA_DE_OTRO_PACIENTE, 5, null))),
                    () -> assertThrows(IllegalStateException.class, () -> ejemplo.responder(
                            FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO,
                            new DatosEncuesta(FabricaEncuestaSatisfaccion.PRUEBA_PROGRAMADA, 5, null))),
                    () -> assertThrows(IllegalArgumentException.class, () -> ejemplo.responder(
                            FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO,
                            new DatosEncuesta(FabricaEncuestaSatisfaccion.CONSULTA_REALIZADA, 5, null))));
        }

        @Test
        @DisplayName("CE: la fábrica sin parámetros monta el servicio con el reloj del sistema")
        void fabricaPorDefecto() {
            // Ejecutar
            ResultadoEncuestas resultado = FabricaEncuestaSatisfaccion.crearConDatosDeEjemplo()
                    .consultarEncuestas(FabricaEncuestaSatisfaccion.PACIENTE_EJEMPLO);
            // Comprobar
            assertEquals(2, resultado.pruebas().size());
        }

        @Test
        @DisplayName("ERR: el servicio y los resultados rechazan datos obligatorios nulos o una puntuación fuera de 1 a 5")
        void obligatorios() {
            // Preparar
            LocalDateTime f = AHORA;
            PruebaEncuesta prueba = new PruebaEncuesta("P", "T", f, null, null, null);
            var catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(null, citas,
                            solicitudes, catalogo, realizaciones, encuestas, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            null, solicitudes, catalogo, realizaciones, encuestas, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            citas, null, catalogo, realizaciones, encuestas, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            citas, solicitudes, null, realizaciones, encuestas, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            citas, solicitudes, catalogo, null, encuestas, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            citas, solicitudes, catalogo, realizaciones, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccionServiceImpl(controlAcceso,
                            citas, solicitudes, catalogo, realizaciones, encuestas, null)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccion(null, "P", 3, null, f)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccion("X", null, 3, null, f)),
                    () -> assertThrows(NullPointerException.class, () -> new EncuestaSatisfaccion("X", "P", 3, null, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EncuestaSatisfaccion("X", "P", 0, null, f)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new EncuestaSatisfaccion("X", "P", 6, null, f)),
                    () -> assertThrows(NullPointerException.class, () -> new PruebaEncuesta(null, "T", f, null, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> new PruebaEncuesta("P", null, f, null, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> new PruebaEncuesta("P", "T", null, null, null, null)),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoEncuestas(null, List.of())),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoRespuestaEncuesta(null, "a")),
                    () -> assertThrows(NullPointerException.class, () -> new ResultadoRespuestaEncuesta(prueba, null)),
                    () -> assertFalse(prueba.respondida()));
        }
    }
}
