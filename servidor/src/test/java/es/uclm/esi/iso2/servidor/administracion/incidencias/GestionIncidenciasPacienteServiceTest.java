package es.uclm.esi.iso2.servidor.administracion.incidencias;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.administracion.citas.ControlAccesoAdministrativoEnMemoria;
import es.uclm.esi.iso2.servidor.cita.Cita;
import es.uclm.esi.iso2.servidor.cita.CitaRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.cita.EstadoCita;
import es.uclm.esi.iso2.servidor.cita.TipoCita;
import es.uclm.esi.iso2.servidor.incidencia.EstadoIncidencia;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPaciente;
import es.uclm.esi.iso2.servidor.incidencia.IncidenciaPacienteRepositoryEnMemoria;
import es.uclm.esi.iso2.servidor.incidencia.TipoIncidenciaPaciente;
import es.uclm.esi.iso2.servidor.paciente.incidencias.FabricaComunicacionIncidencias;

/**
 * Tests unitarios del CU08 - Comunicar incidencias, parte de Admisión (issues #42 y #92, D-53): ver la bandeja y
 * cerrar incidencias. Solo JUnit Jupiter, con repositorios en memoria reales y un reloj fijo.
 */
@DisplayName("CU08 - Gestión de las incidencias de los pacientes (Admisión)")
class GestionIncidenciasPacienteServiceTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private CitaRepositoryEnMemoria citas;
    private IncidenciaPacienteRepositoryEnMemoria incidencias;
    private IGestionIncidenciasPacienteService servicio;

    @BeforeEach
    void setUp() {
        citas = new CitaRepositoryEnMemoria();
        incidencias = new IncidenciaPacienteRepositoryEnMemoria();
        servicio = new GestionIncidenciasPacienteServiceImpl(
                new ControlAccesoAdministrativoEnMemoria(Set.of(ADMINISTRATIVO)), incidencias, citas, RELOJ);
    }

    private IncidenciaPaciente abierta(String id, String idCita, LocalDateTime cuando) {
        return incidencias.anadir(IncidenciaPaciente.abierta(id, "PAC-1", idCita, TipoIncidenciaPaciente.RETRASO,
                "Descripción " + id, cuando));
    }

    @Nested
    @DisplayName("CA1 - Admisión recibe las incidencias de los pacientes")
    class Bandeja {

        @Test
        @DisplayName("CE: ve las abiertas de la más antigua a la más reciente, con la descripción, el paciente y la cita")
        void abiertas() {
            // Preparar
            Cita cita = citas.guardar(new Cita("C-1", "PAC-1", TipoCita.PRUEBA_DIAGNOSTICA, null, "SALA-RX-1",
                    AHORA.minusDays(3), EstadoCita.REALIZADA));
            abierta("I-2", "C-1", AHORA.minusDays(1));
            abierta("I-1", "C-1", AHORA.minusDays(2));
            // Ejecutar
            ResultadoBandejaIncidencias bandeja = servicio.consultarIncidencias(ADMINISTRATIVO);
            // Comprobar
            IncidenciaAdmision primera = bandeja.abiertas().get(0);
            assertAll(
                    () -> assertEquals(List.of("I-1", "I-2"),
                            bandeja.abiertas().stream().map(IncidenciaAdmision::idIncidencia).toList()),
                    () -> assertTrue(bandeja.cerradas().isEmpty()),
                    () -> assertEquals("PAC-1", primera.idPaciente()),
                    () -> assertEquals("C-1", primera.idCita()),
                    () -> assertEquals(cita.getFechaHora(), primera.fechaHoraCita()),
                    () -> assertEquals(TipoCita.PRUEBA_DIAGNOSTICA, primera.tipoCita()),
                    () -> assertEquals("Descripción I-1", primera.descripcion()),
                    () -> assertEquals(EstadoIncidencia.ABIERTA, primera.estado()),
                    () -> assertNull(primera.respuesta()));
        }

        @Test
        @DisplayName("ERR: una incidencia cuya cita ya no está se muestra sin fecha ni tipo de cita")
        void sinCita() {
            // Preparar
            abierta("I-1", "C-NO", AHORA.minusDays(1));
            // Ejecutar
            IncidenciaAdmision incidencia = servicio.consultarIncidencias(ADMINISTRATIVO).abiertas().get(0);
            // Comprobar
            assertAll(
                    () -> assertNull(incidencia.fechaHoraCita()),
                    () -> assertNull(incidencia.tipoCita()));
        }

        @Test
        @DisplayName("CE: sin incidencias, la bandeja está vacía")
        void vacia() {
            // Ejecutar
            ResultadoBandejaIncidencias bandeja = servicio.consultarIncidencias(ADMINISTRATIVO);
            // Comprobar
            assertTrue(bandeja.abiertas().isEmpty() && bandeja.cerradas().isEmpty());
        }
    }

    @Nested
    @DisplayName("CA2 - La incidencia mantiene su estado (abierta o cerrada)")
    class Cerrar {

        @Test
        @DisplayName("CE: al cerrarla queda cerrada con la respuesta, quién y cuándo, y pasa a las cerradas")
        void cierra() {
            // Preparar
            abierta("I-1", "C-1", AHORA.minusDays(1));
            // Ejecutar
            IncidenciaAdmision cerrada = servicio.cerrarIncidencia(ADMINISTRATIVO,
                    new DatosCierreIncidencia(" I-1 ", "  Lo sentimos  "));
            ResultadoBandejaIncidencias bandeja = servicio.consultarIncidencias(ADMINISTRATIVO);
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoIncidencia.CERRADA, cerrada.estado()),
                    () -> assertEquals("Lo sentimos", cerrada.respuesta()),
                    () -> assertEquals(ADMINISTRATIVO, cerrada.idAdministrativo()),
                    () -> assertEquals(AHORA, cerrada.cerradaEn()),
                    () -> assertEquals("Descripción I-1", cerrada.descripcion()),
                    () -> assertTrue(bandeja.abiertas().isEmpty()),
                    () -> assertEquals(List.of("I-1"),
                            bandeja.cerradas().stream().map(IncidenciaAdmision::idIncidencia).toList()),
                    () -> assertEquals(EstadoIncidencia.CERRADA,
                            incidencias.buscarPorId("I-1").orElseThrow().estado()));
        }

        @Test
        @DisplayName("ERR: una incidencia ya cerrada no se vuelve a cerrar ni cambia su respuesta")
        void yaCerrada() {
            // Preparar
            abierta("I-1", "C-1", AHORA.minusDays(1));
            servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia("I-1", "Primera"));
            // Ejecutar
            IllegalStateException e = assertThrows(IllegalStateException.class,
                    () -> servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia("I-1", "Segunda")));
            // Comprobar
            assertAll(
                    () -> assertEquals("La incidencia ya está cerrada.", e.getMessage()),
                    () -> assertEquals("Primera", incidencias.buscarPorId("I-1").orElseThrow().respuesta()));
        }

        @Test
        @DisplayName("ERR: una incidencia que no existe")
        void noExiste() {
            // Ejecutar y comprobar
            assertEquals("La incidencia no existe.", assertThrows(IllegalArgumentException.class,
                    () -> servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia("I-NO", "R")))
                    .getMessage());
        }

        @Test
        @DisplayName("ERR: sin datos")
        void sinDatos() {
            // Ejecutar y comprobar
            assertEquals("Indique la incidencia y la respuesta para el paciente.", assertThrows(
                    IllegalArgumentException.class, () -> servicio.cerrarIncidencia(ADMINISTRATIVO, null)).getMessage());
        }

        @ParameterizedTest(name = "incidencia «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  "})
        @DisplayName("ERR: sin incidencia")
        void sinIncidencia(String id) {
            // Ejecutar y comprobar
            assertEquals("Indique la incidencia que quiere cerrar.", assertThrows(IllegalArgumentException.class,
                    () -> servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia(id, "R"))).getMessage());
        }

        @ParameterizedTest(name = "respuesta «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  "})
        @DisplayName("ERR: sin respuesta")
        void sinRespuesta(String respuesta) {
            // Preparar
            abierta("I-1", "C-1", AHORA.minusDays(1));
            // Ejecutar y comprobar
            assertEquals("Escriba la respuesta para el paciente.", assertThrows(IllegalArgumentException.class,
                    () -> servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia("I-1", respuesta)))
                    .getMessage());
        }

        @Test
        @DisplayName("VL: la respuesta admite 500 caracteres y rechaza 501")
        void respuestaLimite() {
            // Preparar
            abierta("I-1", "C-1", AHORA.minusDays(1));
            abierta("I-2", "C-1", AHORA.minusDays(1));
            // Ejecutar
            IncidenciaAdmision cerrada = servicio.cerrarIncidencia(ADMINISTRATIVO,
                    new DatosCierreIncidencia("I-1", "r".repeat(500)));
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> servicio.cerrarIncidencia(ADMINISTRATIVO, new DatosCierreIncidencia("I-2", "r".repeat(501))));
            // Comprobar
            assertAll(
                    () -> assertEquals(500, cerrada.respuesta().length()),
                    () -> assertEquals("La respuesta no puede superar los 500 caracteres.", e.getMessage()),
                    () -> assertEquals(EstadoIncidencia.ABIERTA, incidencias.buscarPorId("I-2").orElseThrow().estado()));
        }
    }

    @Nested
    @DisplayName("Permisos (D-05)")
    class Permisos {

        @ParameterizedTest(name = "usuario «{0}»")
        @NullSource
        @ValueSource(strings = {"", "PAC-1", "MED-1"})
        @DisplayName("ERR: quien no es de Admisión no ve ni cierra incidencias, antes de mirar los datos")
        void noAdministrativo(String usuario) {
            // Preparar
            abierta("I-1", "C-1", AHORA.minusDays(1));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals("Solo el personal de Admisión puede gestionar las incidencias de los pacientes.",
                            assertThrows(SecurityException.class, () -> servicio.consultarIncidencias(usuario))
                                    .getMessage()),
                    () -> assertThrows(SecurityException.class, () -> servicio.cerrarIncidencia(usuario, null)),
                    () -> assertEquals(EstadoIncidencia.ABIERTA, incidencias.buscarPorId("I-1").orElseThrow().estado()));
        }
    }

    @Nested
    @DisplayName("Fábrica con datos de ejemplo (D-08)")
    class Fabrica {

        @Test
        @DisplayName("CE: ADMVO-1 ve la incidencia abierta y la cerrada de ejemplo, sin repetirlas si ya estaban")
        void datosDeEjemplo() {
            // Preparar
            CitaRepositoryEnMemoria compartidas = new CitaRepositoryEnMemoria();
            IncidenciaPacienteRepositoryEnMemoria registro = new IncidenciaPacienteRepositoryEnMemoria();
            FabricaComunicacionIncidencias.guardarDatosDeEjemplo(compartidas, registro, RELOJ);
            // Ejecutar
            ResultadoBandejaIncidencias bandeja = FabricaGestionIncidenciasPaciente.crearConDatosDeEjemplo(
                    compartidas, registro, RELOJ).consultarIncidencias(FabricaGestionIncidenciasPaciente.ADMINISTRATIVO_EJEMPLO);
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of(FabricaComunicacionIncidencias.INCIDENCIA_ABIERTA),
                            bandeja.abiertas().stream().map(IncidenciaAdmision::idIncidencia).toList()),
                    () -> assertEquals(List.of(FabricaComunicacionIncidencias.INCIDENCIA_CERRADA),
                            bandeja.cerradas().stream().map(IncidenciaAdmision::idIncidencia).toList()),
                    () -> assertEquals(1, FabricaGestionIncidenciasPaciente.crearConDatosDeEjemplo()
                            .consultarIncidencias(FabricaGestionIncidenciasPaciente.ADMINISTRATIVO_EJEMPLO).abiertas()
                            .size()));
        }
    }
}
