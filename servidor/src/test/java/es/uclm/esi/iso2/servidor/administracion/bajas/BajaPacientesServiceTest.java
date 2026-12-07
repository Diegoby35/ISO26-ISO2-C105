package es.uclm.esi.iso2.servidor.administracion.bajas;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.administracion.pacientes.FabricaGestionPacientes;
import es.uclm.esi.iso2.servidor.administracion.pacientes.IGestionPacientesService;
import es.uclm.esi.iso2.servidor.paciente.IPacienteRepository;

/**
 * Tests unitarios del CU24 - Baja de un paciente (issues #47 y #125). Solo JUnit Jupiter: el control de acceso
 * es una lambda y el repositorio, el de memoria real con los pacientes de ejemplo del CU23. Los casos se agrupan
 * por criterio de aceptación (CA) y aplican clases de equivalencia (CE), valores límite (VL) y conjetura de
 * errores (ERR).
 */
@DisplayName("CU24 - Baja de un paciente")
class BajaPacientesServiceTest {

    private static final String ADMINISTRATIVO = "ADMVO-1";
    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);
    private static final Clock RELOJ = Clock.fixed(HOY.atTime(9, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private IPacienteRepository pacientes;
    private IBajaPacientesService service;

    @BeforeEach
    void setUp() {
        pacientes = FabricaGestionPacientes.repositorioDeEjemplo();
        service = new BajaPacientesServiceImpl(pacientes, Set.of(ADMINISTRATIVO)::contains, RELOJ);
    }

    private List<String> activos(String filtro) {
        return service.consultarPacientesActivos(ADMINISTRATIVO, filtro).pacientes().stream()
                .map(ResumenPaciente::idPaciente).toList();
    }

    private void assertSinBajas() {
        assertEquals(List.of("PAC-2", "PAC-3", "PAC-1"), activos(null));
    }

    @Nested
    @DisplayName("CA1 - Solo un usuario con credencial administrativa accede")
    class Permisos {

        @ParameterizedTest(name = "usuario \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "   ", "MED-1", "admvo-1"})
        @DisplayName("ERR: rechaza a quien no es administrativo en todas las operaciones y no cambia nada")
        void rechaza(String usuario) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.consultarPacientesActivos(usuario, null)),
                    () -> assertThrows(SecurityException.class, () -> service.consultarPaciente(usuario, "PAC-1")),
                    () -> assertThrows(SecurityException.class,
                            () -> service.darDeBaja(usuario, new DatosBaja("PAC-1", "Traslado"))));
            assertSinBajas();
        }

        @Test
        @DisplayName("ERR: los permisos se comprueban antes que los datos")
        void permisosAntesQueDatos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> service.darDeBaja("MED-1", null)),
                    () -> assertThrows(SecurityException.class, () -> service.consultarPaciente("MED-1", "PAC-9")));
        }

        @Test
        @DisplayName("CE: el identificador del administrativo se acepta con espacios alrededor")
        void conEspacios() {
            // Ejecutar y comprobar
            assertEquals(3, service.consultarPacientesActivos("  ADMVO-1 ", "").pacientes().size());
        }
    }

    @Nested
    @DisplayName("CA2 - Tras darlo de baja, el paciente ya no aparece en los listados de pacientes")
    class Baja {

        @Test
        @DisplayName("CE: guarda la baja con la fecha de hoy y el motivo limpio, y devuelve un aviso")
        void baja() {
            // Ejecutar
            ResultadoBajaPaciente resultado = service.darDeBaja(ADMINISTRATIVO, new DatosBaja(" PAC-3 ", "  Traslado  "));
            // Comprobar
            assertAll(
                    () -> assertEquals(new ResumenPaciente("PAC-3", "X0000000T", "Sofía", "Ejemplo Tres"), resultado.paciente()),
                    () -> assertEquals(HOY, resultado.fechaBaja()),
                    () -> assertEquals("Traslado", resultado.motivo()),
                    () -> assertTrue(resultado.aviso().contains("PAC-3")),
                    () -> assertEquals(HOY, pacientes.buscarBaja("PAC-3").orElseThrow().fecha()));
        }

        @Test
        @DisplayName("CE: el paciente de baja no sale en el listado del CU24 ni en el del CU23, ni buscándolo")
        void desapareceDeLosListados() {
            // Preparar
            IGestionPacientesService cu23 = FabricaGestionPacientes.crear(pacientes, RELOJ);
            // Ejecutar
            service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-3", "Traslado"));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("PAC-2", "PAC-1"), activos(null)),
                    () -> assertEquals(List.of(), activos("Sofía")),
                    () -> assertEquals(List.of("PAC-2", "PAC-1"), cu23.consultarPacientes(ADMINISTRATIVO, null)
                            .pacientes().stream().map(ficha -> ficha.idPaciente()).toList()));
        }

        @Test
        @DisplayName("CE: la ficha y su relación asistencial se conservan para el resto del sistema (D-12, D-21)")
        void conservaLaFicha() {
            // Ejecutar
            service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "Fallecimiento"));
            // Comprobar
            assertAll(
                    () -> assertTrue(pacientes.existePaciente("PAC-1")),
                    () -> assertTrue(pacientes.esPacienteDelMedico("PAC-1", "MED-1")),
                    () -> assertEquals("Ana", pacientes.buscarPorId("PAC-1").orElseThrow().nombre()),
                    () -> assertEquals(3, pacientes.buscarTodas().size()));
        }

        @Test
        @DisplayName("ERR: no da de baja dos veces al mismo paciente y conserva la primera baja")
        void bajaRepetida() {
            // Preparar
            service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "Primera"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "Segunda"))),
                    () -> assertThrows(IllegalStateException.class, () -> service.consultarPaciente(ADMINISTRATIVO, "PAC-1")));
            assertEquals("Primera", pacientes.buscarBaja("PAC-1").orElseThrow().motivo());
        }

        @Test
        @DisplayName("CE: con 8 bajas a la vez del mismo paciente solo se registra una")
        void bajasSimultaneas() throws InterruptedException {
            // Preparar
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            CountDownLatch salida = new CountDownLatch(1);
            AtomicInteger aceptadas = new AtomicInteger();
            AtomicInteger rechazadas = new AtomicInteger();
            // Ejecutar
            for (int i = 0; i < 8; i++) {
                String motivo = "Motivo " + i;
                hilos.submit(() -> {
                    salida.await();
                    try {
                        service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-2", motivo));
                        return aceptadas.incrementAndGet();
                    } catch (IllegalStateException e) {
                        return rechazadas.incrementAndGet();
                    }
                });
            }
            salida.countDown();
            hilos.shutdown();
            // Comprobar
            assertTrue(hilos.awaitTermination(10, TimeUnit.SECONDS));
            assertAll(
                    () -> assertEquals(1, aceptadas.get()),
                    () -> assertEquals(7, rechazadas.get()),
                    () -> assertEquals(List.of("PAC-3", "PAC-1"), activos(null)));
        }
    }

    @Nested
    @DisplayName("Datos de la baja")
    class Datos {

        @Test
        @DisplayName("VL: el motivo admite 500 caracteres")
        void motivoMaximo() {
            // Ejecutar
            ResultadoBajaPaciente resultado = service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "m".repeat(500)));
            // Comprobar
            assertEquals(500, resultado.motivo().length());
        }

        @ParameterizedTest(name = "motivo de {0} caracteres")
        @ValueSource(ints = {0, 501})
        @DisplayName("VL y ERR: rechaza un motivo vacío o de 501 caracteres y no da de baja")
        void motivoFueraDeLimites(int longitud) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> service.darDeBaja(ADMINISTRATIVO, new DatosBaja("PAC-1", "m".repeat(longitud))));
            assertSinBajas();
        }

        @ParameterizedTest(name = "paciente \"{0}\", motivo \"{1}\"")
        @CsvSource(value = {"NULO,Traslado", "'',Traslado", "'   ',Traslado", "PAC-9,Traslado", "PAC-1,NULO", "PAC-1,'   '"},
                nullValues = "NULO")
        @DisplayName("ERR: rechaza paciente ausente o inexistente y motivo ausente o en blanco, sin dar de baja")
        void datosNoValidos(String idPaciente, String motivo) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class,
                    () -> service.darDeBaja(ADMINISTRATIVO, new DatosBaja(idPaciente, motivo)));
            assertSinBajas();
        }

        @Test
        @DisplayName("ERR: rechaza que no lleguen los datos")
        void sinDatos() {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.darDeBaja(ADMINISTRATIVO, null));
        }
    }

    @Nested
    @DisplayName("Consulta antes de la baja")
    class Consulta {

        @ParameterizedTest(name = "\"{0}\" encuentra a {1}")
        @CsvSource({"pac-3,PAC-3", "SOFÍA,PAC-3", "x-0000000-t,PAC-3", "00000001r,PAC-2"})
        @DisplayName("CE: busca pacientes activos por identificador, nombre o documento")
        void buscar(String filtro, String esperado) {
            // Ejecutar y comprobar
            assertEquals(List.of(esperado), activos(filtro));
        }

        @Test
        @DisplayName("CE: si no hay ninguno devuelve una lista vacía, no un error")
        void sinResultados() {
            // Ejecutar y comprobar
            assertEquals(List.of(), activos("nadie"));
        }

        @Test
        @DisplayName("CE: la confirmación muestra al paciente, sin fecha, motivo ni aviso")
        void confirmacion() {
            // Ejecutar
            ResultadoBajaPaciente resultado = service.consultarPaciente(ADMINISTRATIVO, " PAC-2 ");
            // Comprobar
            assertAll(
                    () -> assertEquals("Luis", resultado.paciente().nombre()),
                    () -> assertNull(resultado.fechaBaja()),
                    () -> assertNull(resultado.motivo()),
                    () -> assertNull(resultado.aviso()),
                    () -> assertFalse(pacientes.buscarBaja("PAC-2").isPresent()));
        }

        @ParameterizedTest(name = "paciente \"{0}\"")
        @NullSource
        @ValueSource(strings = {"", "PAC-9"})
        @DisplayName("ERR: la confirmación rechaza un paciente ausente o inexistente")
        void confirmacionNoValida(String idPaciente) {
            // Ejecutar y comprobar
            assertThrows(IllegalArgumentException.class, () -> service.consultarPaciente(ADMINISTRATIVO, idPaciente));
        }

        @Test
        @DisplayName("ERR: el listado no se puede modificar")
        void listadoInmutable() {
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class,
                    () -> service.consultarPacientesActivos(ADMINISTRATIVO, null).pacientes().clear());
        }
    }

    @Nested
    @DisplayName("Fábrica")
    class Fabrica {

        @Test
        @DisplayName("CE: el administrativo de ejemplo ve los tres pacientes de ejemplo; un médico, no")
        void datosDeEjemplo() {
            // Preparar
            IBajaPacientesService ejemplo = FabricaBajaPacientes.crearConDatosDeEjemplo();
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(3, ejemplo.consultarPacientesActivos(FabricaBajaPacientes.ADMINISTRATIVO_EJEMPLO, null)
                            .pacientes().size()),
                    () -> assertThrows(SecurityException.class, () -> ejemplo.consultarPacientesActivos("MED-1", null)));
        }

        @Test
        @DisplayName("ERR: el servicio no admite dependencias nulas")
        void dependenciasNulas() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class,
                            () -> new BajaPacientesServiceImpl(null, Set.of(ADMINISTRATIVO)::contains, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new BajaPacientesServiceImpl(pacientes, null, RELOJ)),
                    () -> assertThrows(NullPointerException.class,
                            () -> new BajaPacientesServiceImpl(pacientes, Set.of(ADMINISTRATIVO)::contains, null)));
        }
    }
}
