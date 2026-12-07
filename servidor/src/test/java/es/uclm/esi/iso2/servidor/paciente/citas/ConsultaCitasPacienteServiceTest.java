package es.uclm.esi.iso2.servidor.paciente.citas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.catalogo.CatalogoPruebasEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.solicitud.EstadoSolicitud;
import es.uclm.esi.iso2.servidor.solicitud.Prioridad;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudPruebaDiagnostica;
import es.uclm.esi.iso2.servidor.solicitud.SolicitudRepositoryEnMemoria;

/**
 * Tests unitarios del CU01 - Consulta de citas programadas (issues #58 y #78). Solo JUnit Jupiter: repositorios
 * en memoria reales, el control de acceso del paciente (D-39) y un reloj fijo. Los casos se agrupan por criterio
 * de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de errores (ERR).
 */
@DisplayName("CU01 - Consulta de citas programadas")
class ConsultaCitasPacienteServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final String SIN_CITAS = "PAC-3";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 7, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private static final LocalDate HOY = AHORA.toLocalDate();

    private CitaRepositoryEnMemoria citas;
    private SolicitudRepositoryEnMemoria solicitudes;
    private IConsultaCitasPacienteService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        solicitudes = new SolicitudRepositoryEnMemoria();
        servicio = new ConsultaCitasPacienteServiceImpl(
                new ControlAccesoPacienteRegistrado(new RegistroPacientesEnMemoria(Map.of(
                        PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-2"), SIN_CITAS, Set.of("MED-1")))),
                citas, solicitudes, CatalogoPruebasEnMemoria.conDatosDeEjemplo(), RELOJ);
    }

    private void consulta(String id, String paciente, LocalDateTime fechaHora, EstadoCita estado) {
        citas.guardar(new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fechaHora, estado));
    }

    private void prueba(String id, String paciente, String codigo, LocalDateTime fechaHora, EstadoCita estado) {
        String idSolicitud = codigo == null ? null : "SOL-" + id;
        if (codigo != null) {
            solicitudes.guardar(new SolicitudPruebaDiagnostica(idSolicitud, paciente, "MED-1", codigo, "Indicación",
                    "Justificación", Prioridad.ORDINARIA, fechaHora.minusDays(5), EstadoSolicitud.CITADA));
        }
        citas.guardar(new Cita(id, paciente, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1", fechaHora, estado,
                idSolicitud));
    }

    private static List<String> ids(List<ResultadoCita> lista) {
        return lista.stream().map(ResultadoCita::idCita).toList();
    }

    private ResultadoCitasProgramadas todas() {
        return servicio.consultarCitas(PACIENTE, FiltroCitas.todas());
    }

    @Nested
    @DisplayName("CA1 - El paciente puede consultar el listado completo de sus citas")
    class Listado {

        @Test
        @DisplayName("CE: ve todas sus citas, en cualquier estado, y ninguna de otro paciente")
        void listadoCompleto() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            prueba("C-2", PACIENTE, "ECO-ABD", AHORA.plusDays(10), EstadoCita.REPROGRAMADA);
            prueba("C-3", PACIENTE, "RX-TORAX", AHORA.minusDays(20), EstadoCita.REALIZADA);
            consulta("C-4", PACIENTE, AHORA.plusDays(5), EstadoCita.CANCELADA);
            consulta("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoCitasProgramadas resultado = todas();
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, resultado.idPaciente()),
                    () -> assertEquals(4, resultado.total()),
                    () -> assertEquals(List.of("C-1", "C-2"), ids(resultado.proximas())),
                    () -> assertEquals(List.of("C-3"), ids(resultado.realizadas())),
                    () -> assertEquals(List.of("C-4"), ids(resultado.otras())));
        }

        @Test
        @DisplayName("CE: un paciente sin citas recibe un listado vacío, no un error")
        void sinCitas() {
            // Ejecutar
            ResultadoCitasProgramadas resultado = servicio.consultarCitas(SIN_CITAS, null);
            // Comprobar
            assertEquals(0, resultado.total());
        }

        @ParameterizedTest(name = "usuario \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "   ", "PAC-9", "MED-1", "ADMVO-1"})
        @DisplayName("ERR: rechaza a quien no es un paciente registrado")
        void soloPacientes(String usuario) {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.consultarCitas(usuario, FiltroCitas.todas()));
        }

        @Test
        @DisplayName("ERR: los permisos se comprueban antes que el filtro")
        void permisosAntesQueFiltro() {
            // Ejecutar y comprobar
            assertThrows(SecurityException.class, () -> servicio.consultarCitas("MED-1",
                    new FiltroCitas(HOY, HOY.minusDays(1), null, null)));
        }

        @Test
        @DisplayName("ERR: las listas del resultado no se pueden modificar")
        void listasInmutables() {
            // Preparar
            consulta("C-1", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            ResultadoCitasProgramadas resultado = todas();
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class, () -> resultado.proximas().clear());
        }
    }

    @Nested
    @DisplayName("CA2 - Se muestran la fecha, la hora, el lugar, el tipo de prueba y el estado de cada cita")
    class Datos {

        @Test
        @DisplayName("CE: una prueba muestra su tipo del catálogo y su sala; una consulta, su médico")
        void datosDeCadaCita() {
            // Preparar
            prueba("C-1", PACIENTE, "ECO-ABD", AHORA.plusDays(10), EstadoCita.REPROGRAMADA);
            consulta("C-2", PACIENTE, AHORA.plusDays(3), EstadoCita.PROGRAMADA);
            // Ejecutar
            List<ResultadoCita> proximas = todas().proximas();
            // Comprobar
            assertAll(
                    () -> assertEquals(new ResultadoCita("C-2", AHORA.plusDays(3), TipoCita.CONSULTA,
                            ConsultaCitasPacienteServiceImpl.CONSULTA, "Consulta del médico MED-1", EstadoCita.PROGRAMADA),
                            proximas.get(0)),
                    () -> assertEquals(new ResultadoCita("C-1", AHORA.plusDays(10), TipoCita.PRUEBA_DIAGNOSTICA,
                            "Ecografía abdominal", "Sala o equipo SALA-RX-1", EstadoCita.REPROGRAMADA), proximas.get(1)));
        }

        @Test
        @DisplayName("ERR: una prueba sin solicitud o con un tipo que no está en el catálogo sale como prueba genérica")
        void pruebaSinTipoConocido() {
            // Preparar
            prueba("C-1", PACIENTE, null, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            prueba("C-2", PACIENTE, "NO-EXISTE", AHORA.plusDays(2), EstadoCita.PROGRAMADA);
            // Ejecutar
            List<ResultadoCita> proximas = todas().proximas();
            // Comprobar
            assertAll(
                    () -> assertEquals(ConsultaCitasPacienteServiceImpl.PRUEBA_SIN_TIPO, proximas.get(0).tipoPrueba()),
                    () -> assertEquals(ConsultaCitasPacienteServiceImpl.PRUEBA_SIN_TIPO, proximas.get(1).tipoPrueba()));
        }

        @Test
        @DisplayName("ERR: una prueba que todavía no tiene sala sale con el lugar por asignar")
        void sinLugar() {
            // Preparar
            citas.guardar(new Cita("C-1", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, null, AHORA.plusDays(1)));
            // Ejecutar y comprobar
            assertEquals(ConsultaCitasPacienteServiceImpl.SIN_LUGAR, todas().proximas().get(0).lugar());
        }
    }

    @Nested
    @DisplayName("CA3 - El paciente identifica fácilmente las citas futuras y las ya realizadas")
    class Bloques {

        @Test
        @DisplayName("CE: próximas de la más cercana a la más lejana; realizadas y otras, de la más reciente a la más antigua")
        void orden() {
            // Preparar
            consulta("C-LEJOS", PACIENTE, AHORA.plusDays(30), EstadoCita.PROGRAMADA);
            consulta("C-CERCA", PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            prueba("R-ANTIGUA", PACIENTE, "RX-TORAX", AHORA.minusDays(60), EstadoCita.REALIZADA);
            prueba("R-RECIENTE", PACIENTE, "RX-TORAX", AHORA.minusDays(2), EstadoCita.REALIZADA);
            consulta("O-ANTIGUA", PACIENTE, AHORA.minusDays(40), EstadoCita.CANCELADA);
            consulta("O-RECIENTE", PACIENTE, AHORA.minusDays(3), EstadoCita.CANCELADA);
            // Ejecutar
            ResultadoCitasProgramadas resultado = todas();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("C-CERCA", "C-LEJOS"), ids(resultado.proximas())),
                    () -> assertEquals(List.of("R-RECIENTE", "R-ANTIGUA"), ids(resultado.realizadas())),
                    () -> assertEquals(List.of("O-RECIENTE", "O-ANTIGUA"), ids(resultado.otras())));
        }

        @Test
        @DisplayName("VL: una cita programada justo ahora es próxima; un minuto antes ya es pasada y va a otras")
        void limiteDeAhora() {
            // Preparar
            consulta("C-AHORA", PACIENTE, AHORA, EstadoCita.PROGRAMADA);
            consulta("C-ANTES", PACIENTE, AHORA.minusMinutes(1), EstadoCita.REPROGRAMADA);
            // Ejecutar
            ResultadoCitasProgramadas resultado = todas();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("C-AHORA"), ids(resultado.proximas())),
                    () -> assertEquals(List.of("C-ANTES"), ids(resultado.otras())));
        }

        @Test
        @DisplayName("CE: una cita cancelada futura no es próxima y una realizada nunca va a otras")
        void canceladaYRealizada() {
            // Preparar
            consulta("C-CANCELADA", PACIENTE, AHORA.plusDays(5), EstadoCita.CANCELADA);
            prueba("C-REALIZADA", PACIENTE, "MAMO", AHORA.minusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            ResultadoCitasProgramadas resultado = todas();
            // Comprobar
            assertAll(
                    () -> assertTrue(resultado.proximas().isEmpty()),
                    () -> assertEquals(List.of("C-REALIZADA"), ids(resultado.realizadas())),
                    () -> assertEquals(List.of("C-CANCELADA"), ids(resultado.otras())));
        }
    }

    @Nested
    @DisplayName("Filtros de fecha, tipo y estado")
    class Filtros {

        @BeforeEach
        void citas() {
            consulta("C-HOY", PACIENTE, HOY.atTime(18, 0), EstadoCita.PROGRAMADA);
            prueba("P-MANANA", PACIENTE, "ECO-ABD", HOY.plusDays(1).atTime(9, 0), EstadoCita.PROGRAMADA);
            prueba("P-AYER", PACIENTE, "RX-TORAX", HOY.minusDays(1).atTime(9, 0), EstadoCita.REALIZADA);
            consulta("C-SEMANA", PACIENTE, HOY.plusDays(7).atTime(9, 0), EstadoCita.CANCELADA);
        }

        private List<String> filtradas(FiltroCitas filtro) {
            ResultadoCitasProgramadas resultado = servicio.consultarCitas(PACIENTE, filtro);
            return Stream.of(resultado.proximas(), resultado.realizadas(), resultado.otras())
                    .flatMap(List::stream).map(ResultadoCita::idCita).sorted().toList();
        }

        @Test
        @DisplayName("VL: las fechas incluyen los días indicados")
        void porFechas() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("C-HOY", "P-MANANA"), filtradas(new FiltroCitas(HOY, HOY.plusDays(1), null, null))),
                    () -> assertEquals(List.of("C-HOY"), filtradas(new FiltroCitas(HOY, HOY, null, null))),
                    () -> assertEquals(List.of("C-HOY", "C-SEMANA", "P-MANANA"), filtradas(new FiltroCitas(HOY, null, null, null))),
                    () -> assertEquals(List.of("P-AYER"), filtradas(new FiltroCitas(null, HOY.minusDays(1), null, null))));
        }

        @Test
        @DisplayName("CE: filtra por tipo y por estado, y combina los criterios")
        void porTipoYEstado() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("C-HOY", "C-SEMANA"), filtradas(new FiltroCitas(null, null, TipoCita.CONSULTA, null))),
                    () -> assertEquals(List.of("P-AYER"), filtradas(new FiltroCitas(null, null, null, EstadoCita.REALIZADA))),
                    () -> assertEquals(List.of("P-MANANA"),
                            filtradas(new FiltroCitas(HOY, null, TipoCita.PRUEBA_DIAGNOSTICA, EstadoCita.PROGRAMADA))),
                    () -> assertEquals(List.of(), filtradas(new FiltroCitas(null, null, TipoCita.CONSULTA, EstadoCita.REALIZADA))));
        }

        @Test
        @DisplayName("VL y ERR: rechaza 'desde' posterior a 'hasta' (un día de diferencia)")
        void rangoInvertido() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.consultarCitas(PACIENTE, new FiltroCitas(HOY.plusDays(1), HOY, null, null)));
        }
    }

    @Nested
    @DisplayName("Fábrica y dependencias")
    class Fabrica {

        @Test
        @DisplayName("CE: los datos de ejemplo reparten las citas del paciente de ejemplo en los tres bloques")
        void datosDeEjemplo() {
            // Preparar
            IConsultaCitasPacienteService ejemplo = FabricaConsultaCitasPaciente.crearConDatosDeEjemplo(
                    new CitaRepositoryEnMemoria(), new SolicitudRepositoryEnMemoria(),
                    FabricaConsultaCitasPaciente.registroPacientesDeEjemplo(), CatalogoPruebasEnMemoria.conDatosDeEjemplo(),
                    RELOJ);
            // Ejecutar
            ResultadoCitasProgramadas resultado = ejemplo.consultarCitas(FabricaConsultaCitasPaciente.PACIENTE_EJEMPLO, null);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaConsultaCitasPaciente.CONSULTA_PROXIMA,
                            FabricaConsultaCitasPaciente.PRUEBA_REPROGRAMADA), ids(resultado.proximas())),
                    () -> assertEquals(List.of(FabricaConsultaCitasPaciente.PRUEBA_REALIZADA), ids(resultado.realizadas())),
                    () -> assertEquals(List.of(FabricaConsultaCitasPaciente.CONSULTA_CANCELADA,
                            FabricaConsultaCitasPaciente.PRUEBA_NO_REALIZADA), ids(resultado.otras())),
                    () -> assertEquals("Radiografía de tórax", resultado.realizadas().get(0).tipoPrueba()));
        }

        @Test
        @DisplayName("CE: la fábrica sin parámetros funciona con el paciente de ejemplo y rechaza a un médico")
        void fabricaSimple() {
            // Preparar
            IConsultaCitasPacienteService ejemplo = FabricaConsultaCitasPaciente.crearConDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(5, ejemplo.consultarCitas(FabricaConsultaCitasPaciente.PACIENTE_EJEMPLO, null).total()),
                    () -> assertEquals(1, ejemplo.consultarCitas(FabricaConsultaCitasPaciente.OTRO_PACIENTE_EJEMPLO, null).total()),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.consultarCitas("MED-1", null)));
        }

        @Test
        @DisplayName("ERR: el servicio no admite dependencias nulas ni un resultado incompleto")
        void nulos() {
            // Preparar
            ControlAccesoPacienteRegistrado acceso = new ControlAccesoPacienteRegistrado(
                    FabricaConsultaCitasPaciente.registroPacientesDeEjemplo());
            CatalogoPruebasEnMemoria catalogo = CatalogoPruebasEnMemoria.conDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaCitasPacienteServiceImpl(null, citas, solicitudes, catalogo, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaCitasPacienteServiceImpl(acceso, null, solicitudes, catalogo, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaCitasPacienteServiceImpl(acceso, citas, null, catalogo, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaCitasPacienteServiceImpl(acceso, citas, solicitudes, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ConsultaCitasPacienteServiceImpl(acceso, citas, solicitudes, catalogo, null)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCitasProgramadas(null, List.of(), List.of(), List.of())),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita(null, AHORA, TipoCita.CONSULTA, "x", "y", EstadoCita.PROGRAMADA)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita("C", null, TipoCita.CONSULTA, "x", "y", EstadoCita.PROGRAMADA)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita("C", AHORA, null, "x", "y", EstadoCita.PROGRAMADA)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita("C", AHORA, TipoCita.CONSULTA, null, "y", EstadoCita.PROGRAMADA)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita("C", AHORA, TipoCita.CONSULTA, "x", null, EstadoCita.PROGRAMADA)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new ResultadoCita("C", AHORA, TipoCita.CONSULTA, "x", "y", null)));
        }
    }
}
