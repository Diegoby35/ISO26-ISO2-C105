package es.uclm.esi.iso2.servidor.paciente.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.notificacion.AvisoAdmisionSimulado;
import es.uclm.esi.iso2.servidor.notificacion.AvisoIncidenciaAdmision;
import es.uclm.esi.iso2.servidor.paciente.ControlAccesoPacienteRegistrado;
import es.uclm.esi.iso2.servidor.paciente.RegistroPacientesEnMemoria;
import es.uclm.esi.iso2.servidor.paciente.historial.FabricaHistorialPruebas;

/**
 * Tests unitarios del CU08 - Comunicar incidencias, parte del paciente (issues #42 y #92, D-53). Solo JUnit Jupiter:
 * repositorios en memoria reales, el control de acceso del paciente (D-39), el aviso a Admisión simulado y un reloj
 * fijo. Los casos se agrupan por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite
 * (VL) y conjetura de errores (ERR).
 */
@DisplayName("CU08 - Comunicar incidencias (paciente)")
class ComunicacionIncidenciasServiceTest {

    private static final String PACIENTE = "PAC-1";
    private static final String OTRO_PACIENTE = "PAC-2";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private CitaRepositoryEnMemoria citas;
    private IncidenciaPacienteRepositoryEnMemoria incidencias;
    private AvisoAdmisionSimulado admision;
    private IComunicacionIncidenciasService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        incidencias = new IncidenciaPacienteRepositoryEnMemoria();
        admision = new AvisoAdmisionSimulado();
        servicio = new ComunicacionIncidenciasServiceImpl(new ControlAccesoPacienteRegistrado(
                new RegistroPacientesEnMemoria(Map.of(PACIENTE, Set.of("MED-1"), OTRO_PACIENTE, Set.of("MED-2")))),
                citas, incidencias, admision, RELOJ);
    }

    private Cita cita(String id, String paciente, LocalDateTime fechaHora, EstadoCita estado) {
        return citas.guardar(new Cita(id, paciente, TipoCita.CONSULTA, "MED-1", null, fechaHora, estado));
    }

    private static DatosIncidenciaPaciente datos(String idCita, String descripcion, String clave) {
        return new DatosIncidenciaPaciente(idCita, TipoIncidenciaPaciente.RETRASO, descripcion, clave);
    }

    @Nested
    @DisplayName("CA1 - Se notifica a Admisión cada incidencia comunicada por un paciente")
    class Comunicar {

        @Test
        @DisplayName("CE: lista todas sus citas (de la más reciente a la más antigua) con el lugar y un identificador de envío")
        void consulta() {
            // Preparar
            cita("C-PASADA", PACIENTE, AHORA.minusDays(3), EstadoCita.REALIZADA);
            cita("C-FUTURA", PACIENTE, AHORA.plusDays(2), EstadoCita.PROGRAMADA);
            citas.guardar(new Cita("C-PRUEBA", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, null, AHORA.minusDays(1),
                    EstadoCita.CANCELADA));
            citas.guardar(new Cita("C-SALA", PACIENTE, TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                    AHORA.minusDays(5), EstadoCita.REALIZADA));
            cita("C-OTRO", OTRO_PACIENTE, AHORA.plusDays(1), EstadoCita.PROGRAMADA);
            // Ejecutar
            ResultadoIncidenciasPaciente resultado = servicio.consultarIncidencias(PACIENTE);
            // Comprobar
            assertAll(
                    () -> assertEquals(PACIENTE, resultado.idPaciente()),
                    () -> assertEquals(List.of("C-FUTURA", "C-PRUEBA", "C-PASADA", "C-SALA"),
                            resultado.citas().stream().map(CitaIncidencia::idCita).toList()),
                    () -> assertEquals("Consulta del médico MED-1", resultado.citas().get(0).lugar()),
                    () -> assertEquals(ComunicacionIncidenciasServiceImpl.SIN_LUGAR, resultado.citas().get(1).lugar()),
                    () -> assertEquals("Sala o equipo SALA-RX-1", resultado.citas().get(3).lugar()),
                    () -> assertTrue(resultado.incidencias().isEmpty()),
                    () -> assertTrue(!resultado.claveEnvio().isBlank()));
        }

        @Test
        @DisplayName("CE: cada consulta da un identificador de envío distinto")
        void claveNueva() {
            // Ejecutar
            String primera = servicio.consultarIncidencias(PACIENTE).claveEnvio();
            String segunda = servicio.consultarIncidencias(PACIENTE).claveEnvio();
            // Comprobar
            assertNotEquals(primera, segunda);
        }

        @Test
        @DisplayName("CE: la incidencia queda abierta, se guarda con la fecha del servidor y se avisa a Admisión sin la descripción")
        void comunica() {
            // Preparar
            Cita cita = cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(PACIENTE,
                    new DatosIncidenciaPaciente(" C-1 ", TipoIncidenciaPaciente.ATENCION, "  Me trataron mal  ", "K1"));
            // Comprobar
            IncidenciaPaciente guardada = incidencias.buscarPorId(resultado.idIncidencia()).orElseThrow();
            List<AvisoIncidenciaAdmision> avisos = admision.avisos();
            assertAll(
                    () -> assertTrue(resultado.idIncidencia().startsWith("INCP-")),
                    () -> assertEquals("C-1", resultado.idCita()),
                    () -> assertEquals(cita.getFechaHora(), resultado.fechaHoraCita()),
                    () -> assertEquals("Me trataron mal", resultado.descripcion()),
                    () -> assertEquals(EstadoIncidencia.ABIERTA, resultado.estado()),
                    () -> assertEquals(AHORA, resultado.comunicadaEn()),
                    () -> assertNull(resultado.respuesta()),
                    () -> assertEquals(ComunicacionIncidenciasServiceImpl.AVISO_COMUNICADA, resultado.aviso()),
                    () -> assertEquals(PACIENTE, guardada.idPaciente()),
                    () -> assertEquals(1, avisos.size()),
                    () -> assertEquals(new AvisoIncidenciaAdmision(resultado.idIncidencia(),
                            TipoIncidenciaPaciente.ATENCION, AHORA), avisos.get(0)));
        }

        @ParameterizedTest(name = "cita {0}")
        @EnumSource(EstadoCita.class)
        @DisplayName("CE: se puede comunicar una incidencia de una cita suya en cualquier estado")
        void cualquierEstado(EstadoCita estado) {
            // Preparar
            cita("C-1", PACIENTE, AHORA.plusDays(1), estado);
            // Ejecutar
            ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(PACIENTE, datos("C-1", "D", "K1"));
            // Comprobar
            assertEquals("C-1", resultado.idCita());
        }

        @ParameterizedTest(name = "tipo {0}")
        @EnumSource(TipoIncidenciaPaciente.class)
        @DisplayName("CE: se acepta cada tipo de incidencia del catálogo")
        void cadaTipo(TipoIncidenciaPaciente tipo) {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(PACIENTE,
                    new DatosIncidenciaPaciente("C-1", tipo, "D", "K1"));
            // Comprobar
            assertEquals(tipo, resultado.tipo());
        }

        @Test
        @DisplayName("CE: dos incidencias iguales con formularios distintos se comunican las dos y se avisa dos veces")
        void dosIguales() {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            servicio.comunicarIncidencia(PACIENTE, datos("C-1", "Igual", "K1"));
            servicio.comunicarIncidencia(PACIENTE, datos("C-1", "Igual", "K2"));
            // Comprobar
            assertAll(
                    () -> assertEquals(2, incidencias.buscarPorPaciente(PACIENTE).size()),
                    () -> assertEquals(2, admision.avisos().size()));
        }

        @Test
        @DisplayName("ERR: el mismo formulario enviado dos veces se rechaza y no avisa otra vez")
        void dobleEnvio() {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            servicio.comunicarIncidencia(PACIENTE, datos("C-1", "D", "K1"));
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-1", "D", " K1 ")));
            // Comprobar
            assertAll(
                    () -> assertTrue(e.getMessage().contains("se envió dos veces")),
                    () -> assertEquals(1, incidencias.buscarPorPaciente(PACIENTE).size()),
                    () -> assertEquals(1, admision.avisos().size()));
        }

        @Test
        @DisplayName("ERR: si el aviso a Admisión falla, no se guarda y el mismo formulario sirve para reintentar")
        void avisoFalla() {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            IllegalStateException caida = new IllegalStateException("canal caído");
            IComunicacionIncidenciasService sinAviso = new ComunicacionIncidenciasServiceImpl(
                    usuario -> true, citas, incidencias, aviso -> { throw caida; }, RELOJ);
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> sinAviso.comunicarIncidencia(PACIENTE, datos("C-1", "D", "K1")));
            ResultadoIncidenciaPaciente reintento = servicio.comunicarIncidencia(PACIENTE, datos("C-1", "D", "K1"));
            // Comprobar
            assertAll(
                    () -> assertTrue(e.getMessage().contains("No se ha podido avisar a Admisión")),
                    () -> assertSame(caida, e.getCause()),
                    () -> assertEquals(List.of(reintento.idIncidencia()),
                            incidencias.buscarPorPaciente(PACIENTE).stream().map(IncidenciaPaciente::id).toList()));
        }

        @Test
        @DisplayName("ERR: si guardar falla después del aviso, se relanza el error y se libera el identificador de envío")
        void guardarFalla() {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            IllegalStateException fallo = new IllegalStateException("disco lleno");
            IncidenciaPacienteRepositoryEnMemoria registroQueFalla = new IncidenciaPacienteRepositoryEnMemoria() {
                @Override
                public IncidenciaPaciente anadir(IncidenciaPaciente incidencia) {
                    throw fallo;
                }
            };
            IComunicacionIncidenciasService conFallo = new ComunicacionIncidenciasServiceImpl(usuario -> true, citas,
                    registroQueFalla, admision, RELOJ);
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> conFallo.comunicarIncidencia(PACIENTE, datos("C-1", "D", "K1")));
            // Comprobar
            assertAll(
                    () -> assertSame(fallo, e),
                    () -> assertTrue(registroQueFalla.reservarClaveEnvio("K1")));
        }
    }

    @Nested
    @DisplayName("CA2 - La incidencia mantiene su estado (abierta o cerrada)")
    class Estado {

        @Test
        @DisplayName("CE: el paciente ve sus incidencias, de la más reciente a la más antigua, con su estado y la respuesta")
        void verEstado() {
            // Preparar
            cita("C-1", PACIENTE, AHORA.minusDays(4), EstadoCita.REALIZADA);
            incidencias.anadir(IncidenciaPaciente.abierta("I-1", PACIENTE, "C-1", TipoIncidenciaPaciente.RETRASO,
                    "Antigua", AHORA.minusDays(3)).cerrar("ADMVO-1", "Resuelta", AHORA.minusDays(2)));
            incidencias.anadir(IncidenciaPaciente.abierta("I-2", PACIENTE, "C-1", TipoIncidenciaPaciente.OTRA,
                    "Nueva", AHORA.minusDays(1)));
            incidencias.anadir(IncidenciaPaciente.abierta("I-3", OTRO_PACIENTE, "C-X", TipoIncidenciaPaciente.OTRA,
                    "De otro", AHORA.minusHours(1)));
            // Ejecutar
            List<ResultadoIncidenciaPaciente> lista = servicio.consultarIncidencias(PACIENTE).incidencias();
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("I-2", "I-1"),
                            lista.stream().map(ResultadoIncidenciaPaciente::idIncidencia).toList()),
                    () -> assertEquals(EstadoIncidencia.ABIERTA, lista.get(0).estado()),
                    () -> assertEquals(EstadoIncidencia.CERRADA, lista.get(1).estado()),
                    () -> assertEquals("Resuelta", lista.get(1).respuesta()),
                    () -> assertEquals(AHORA.minusDays(2), lista.get(1).cerradaEn()),
                    () -> assertEquals(AHORA.minusDays(4), lista.get(1).fechaHoraCita()),
                    () -> assertNull(lista.get(0).aviso()));
        }

        @Test
        @DisplayName("ERR: si la cita ya no está en el sistema, la incidencia se muestra sin su fecha")
        void citaDesaparecida() {
            // Preparar
            incidencias.anadir(IncidenciaPaciente.abierta("I-1", PACIENTE, "C-BORRADA", TipoIncidenciaPaciente.OTRA,
                    "D", AHORA.minusDays(1)));
            // Ejecutar
            ResultadoIncidenciaPaciente incidencia = servicio.consultarIncidencias(PACIENTE).incidencias().get(0);
            // Comprobar
            assertNull(incidencia.fechaHoraCita());
        }
    }

    @Nested
    @DisplayName("Permisos (D-05, D-39)")
    class Permisos {

        @ParameterizedTest(name = "usuario «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  ", "MED-1", "PAC-99"})
        @DisplayName("ERR: quien no es un paciente no consulta ni comunica, antes de mirar los datos")
        void noPaciente(String usuario) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("Solo un paciente identificado puede comunicar incidencias.", assertThrows(
                            SecurityException.class, () -> servicio.consultarIncidencias(usuario)).getMessage()),
                    () -> assertThrows(SecurityException.class, () -> servicio.comunicarIncidencia(usuario, null)));
        }

        @Test
        @DisplayName("ERR: una cita de otro paciente y una que no existe dan el mismo error y no avisan")
        void citaAjena() {
            // Preparar
            cita("C-OTRO", OTRO_PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
            // Ejecutar
            SecurityException ajena = assertThrows(SecurityException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-OTRO", "D", "K1")));
            SecurityException inexistente = assertThrows(SecurityException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-NO", "D", "K2")));
            // Comprobar
            assertAll(
                    () -> assertEquals("La cita no existe o no es suya.", ajena.getMessage()),
                    () -> assertEquals(ajena.getMessage(), inexistente.getMessage()),
                    () -> assertTrue(admision.avisos().isEmpty()),
                    () -> assertTrue(incidencias.reservarClaveEnvio("K1")));
        }
    }

    @Nested
    @DisplayName("Datos del formulario")
    class Datos {

        @BeforeEach
        void citaDelPaciente() {
            cita("C-1", PACIENTE, AHORA.minusDays(1), EstadoCita.REALIZADA);
        }

        @Test
        @DisplayName("ERR: sin datos")
        void sinDatos() {
            // Ejecutar y comprobar
            assertEquals("Indique la cita, el tipo de incidencia y qué ha pasado.", assertThrows(
                    IllegalArgumentException.class, () -> servicio.comunicarIncidencia(PACIENTE, null)).getMessage());
        }

        @ParameterizedTest(name = "cita «{0}»")
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("ERR: sin cita")
        void sinCita(String idCita) {
            // Ejecutar y comprobar
            assertEquals("Indique la cita a la que se refiere la incidencia.", assertThrows(
                    IllegalArgumentException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos(idCita, "D", "K1"))).getMessage());
        }

        @Test
        @DisplayName("ERR: sin tipo")
        void sinTipo() {
            // Ejecutar y comprobar
            assertEquals("Indique el tipo de incidencia.", assertThrows(IllegalArgumentException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, new DatosIncidenciaPaciente("C-1", null, "D", "K1")))
                    .getMessage());
        }

        @ParameterizedTest(name = "descripción «{0}»")
        @NullSource
        @ValueSource(strings = {"", "   "})
        @DisplayName("ERR: sin descripción")
        void sinDescripcion(String descripcion) {
            // Ejecutar y comprobar
            assertEquals("Cuente qué ha pasado en la descripción.", assertThrows(IllegalArgumentException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-1", descripcion, "K1"))).getMessage());
        }

        @Test
        @DisplayName("VL: la descripción admite 1.000 caracteres (sin contar los espacios de los extremos)")
        void descripcionLimite() {
            // Ejecutar
            ResultadoIncidenciaPaciente resultado = servicio.comunicarIncidencia(PACIENTE,
                    datos("C-1", "  " + "a".repeat(1000) + "  ", "K1"));
            // Comprobar
            assertEquals(1000, resultado.descripcion().length());
        }

        @Test
        @DisplayName("VL: la descripción de 1.001 caracteres se rechaza")
        void descripcionLarga() {
            // Ejecutar y comprobar
            assertEquals("La descripción no puede superar los 1000 caracteres.", assertThrows(
                    IllegalArgumentException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-1", "a".repeat(1001), "K1"))).getMessage());
        }

        @ParameterizedTest(name = "identificador «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  "})
        @DisplayName("ERR: sin identificador de envío")
        void sinClave(String clave) {
            // Ejecutar y comprobar
            assertTrue(assertThrows(IllegalArgumentException.class,
                    () -> servicio.comunicarIncidencia(PACIENTE, datos("C-1", "D", clave))).getMessage()
                    .startsWith("Falta el identificador de envío"));
        }
    }

    @Nested
    @DisplayName("Fábrica con datos de ejemplo (D-08)")
    class Fabrica {

        @Test
        @DisplayName("CE: PAC-3 tiene sus citas de ejemplo, una incidencia abierta y otra cerrada")
        void datosDeEjemplo() {
            // Preparar
            CitaRepositoryEnMemoria compartidas = new CitaRepositoryEnMemoria();
            IncidenciaPacienteRepositoryEnMemoria registro = new IncidenciaPacienteRepositoryEnMemoria();
            IComunicacionIncidenciasService ejemplo = FabricaComunicacionIncidencias.crearConDatosDeEjemplo(
                    compartidas, registro, FabricaHistorialPruebas.registroPacientesDeEjemplo(),
                    new AvisoAdmisionSimulado(), RELOJ);
            // Ejecutar
            ResultadoIncidenciasPaciente resultado = ejemplo.consultarIncidencias(
                    FabricaComunicacionIncidencias.PACIENTE_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaComunicacionIncidencias.CONSULTA_FUTURA,
                                    FabricaComunicacionIncidencias.CONSULTA_PASADA),
                            resultado.citas().stream().map(CitaIncidencia::idCita).toList()),
                    () -> assertEquals(List.of(FabricaComunicacionIncidencias.INCIDENCIA_ABIERTA,
                                    FabricaComunicacionIncidencias.INCIDENCIA_CERRADA),
                            resultado.incidencias().stream().map(ResultadoIncidenciaPaciente::idIncidencia).toList()),
                    () -> assertEquals(EstadoIncidencia.CERRADA, resultado.incidencias().get(1).estado()),
                    () -> assertEquals(FabricaComunicacionIncidencias.OTRO_PACIENTE_EJEMPLO, compartidas
                            .buscarPorId(FabricaComunicacionIncidencias.CITA_DE_OTRO_PACIENTE).orElseThrow()
                            .getIdPaciente()));
        }

        @Test
        @DisplayName("CE: guardar los datos de ejemplo dos veces no los repite, y la variante sin argumentos arranca")
        void sinRepetir() {
            // Preparar
            CitaRepositoryEnMemoria compartidas = new CitaRepositoryEnMemoria();
            IncidenciaPacienteRepositoryEnMemoria registro = new IncidenciaPacienteRepositoryEnMemoria();
            // Ejecutar
            FabricaComunicacionIncidencias.guardarDatosDeEjemplo(compartidas, registro, RELOJ);
            FabricaComunicacionIncidencias.guardarDatosDeEjemplo(compartidas, registro, RELOJ);
            // Comprobar
            assertAll(
                    () -> assertEquals(2, registro.buscarPorPaciente(FabricaComunicacionIncidencias.PACIENTE_EJEMPLO)
                            .size()),
                    () -> assertEquals(2, FabricaComunicacionIncidencias.crearConDatosDeEjemplo()
                            .consultarIncidencias(FabricaComunicacionIncidencias.PACIENTE_EJEMPLO).incidencias()
                            .size()));
        }
    }
}
