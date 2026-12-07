package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

/** Tests del repositorio compartido de fichas de paciente (CU23, D-21). */
@DisplayName("CU23 - Repositorio de fichas de paciente")
class PacienteRepositoryEnMemoriaTest {

    private static final LocalDate NACIMIENTO = LocalDate.of(1990, 1, 1);

    private PacienteRepositoryEnMemoria repositorio;

    private static FichaPaciente ficha(String id, String documento, String nombre, String apellidos) {
        return new FichaPaciente(id, new DocumentoIdentidad(documento), nombre, apellidos, NACIMIENTO, null, null);
    }

    @BeforeEach
    void setUp() {
        repositorio = new PacienteRepositoryEnMemoria(Map.of("PAC-1", Set.of("MED-1"), "PAC-SIN-FICHA", Set.of("MED-1")));
        repositorio.darDeAlta(ficha("PAC-1", "00000000T", "Ana", "Zamora"));
    }

    @Nested
    @DisplayName("Alta y modificación")
    class Escritura {

        @Test
        @DisplayName("CE: un alta se puede buscar y el listado sale por apellidos y nombre")
        void alta() {
            // Ejecutar
            repositorio.darDeAlta(ficha("PAC-2", "00000001R", "Luis", "alonso"));
            repositorio.darDeAlta(ficha("PAC-3", "12345678Z", "Eva", "Alonso"));
            // Comprobar
            assertEquals(List.of("PAC-3", "PAC-2", "PAC-1"),
                    repositorio.buscarTodas().stream().map(FichaPaciente::idPaciente).toList());
        }

        @Test
        @DisplayName("ERR: rechaza un identificador o un documento repetidos y no cambia nada")
        void altaRepetida() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> repositorio.darDeAlta(ficha("PAC-1", "00000001R", "Otra", "Persona"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> repositorio.darDeAlta(ficha("PAC-9", "00000000-t", "Otra", "Persona"))));
            assertEquals(1, repositorio.buscarTodas().size());
        }

        @Test
        @DisplayName("CE: modificar sustituye la ficha y admite conservar su propio documento")
        void modificar() {
            // Ejecutar
            repositorio.modificar(ficha("PAC-1", "00000000T", "Ana María", "Zamora"));
            // Comprobar
            assertEquals("Ana María", repositorio.buscarPorId("PAC-1").orElseThrow().nombre());
        }

        @Test
        @DisplayName("ERR: no modifica un paciente que no existe ni con el documento de otro")
        void modificarNoValido() {
            // Preparar
            repositorio.darDeAlta(ficha("PAC-2", "00000001R", "Luis", "Alonso"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> repositorio.modificar(ficha("PAC-9", "12345678Z", "Nadie", "Nadie"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> repositorio.modificar(ficha("PAC-2", "00000000T", "Luis", "Alonso"))),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.modificar(null)),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.darDeAlta(null)));
            assertEquals("00000001R", repositorio.buscarPorId("PAC-2").orElseThrow().documento().valor());
        }

        @Test
        @DisplayName("CE: con 8 altas a la vez del mismo documento solo entra una")
        void altasSimultaneas() throws InterruptedException {
            // Preparar
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            CountDownLatch salida = new CountDownLatch(1);
            AtomicInteger aceptadas = new AtomicInteger();
            AtomicInteger rechazadas = new AtomicInteger();
            // Ejecutar
            for (int i = 0; i < 8; i++) {
                String id = "PAC-H" + i;
                hilos.submit(() -> {
                    salida.await();
                    try {
                        repositorio.darDeAlta(ficha(id, "12345678Z", "Eva", "Ruiz"));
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
                    () -> assertEquals(2, repositorio.buscarTodas().size()));
        }
    }

    @Nested
    @DisplayName("Consulta y relación asistencial (D-11)")
    class Lectura {

        @Test
        @DisplayName("CE y ERR: existe quien tiene ficha; nulos y desconocidos no existen")
        void existencia() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repositorio.existePaciente("PAC-1")),
                    () -> assertFalse(repositorio.existePaciente("PAC-9")),
                    () -> assertFalse(repositorio.existePaciente(null)),
                    () -> assertEquals(Optional.empty(), repositorio.buscarPorId(null)),
                    () -> assertEquals(Optional.empty(), repositorio.buscarPorId("PAC-9")));
        }

        @Test
        @DisplayName("CE: está a cargo del médico solo si hay relación y ficha")
        void relacionAsistencial() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repositorio.esPacienteDelMedico("PAC-1", "MED-1")),
                    () -> assertFalse(repositorio.esPacienteDelMedico("PAC-1", "MED-2")),
                    () -> assertFalse(repositorio.esPacienteDelMedico("PAC-1", null)),
                    () -> assertFalse(repositorio.esPacienteDelMedico("PAC-SIN-FICHA", "MED-1")),
                    () -> assertFalse(repositorio.esPacienteDelMedico(null, "MED-1")));
        }

        @Test
        @DisplayName("ERR: el listado no se puede modificar")
        void listadoInmutable() {
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class, () -> repositorio.buscarTodas().clear());
        }
    }

    @Nested
    @DisplayName("Baja lógica (CU24)")
    class Baja {

        private static final LocalDate HOY = LocalDate.of(2026, 12, 7);

        @Test
        @DisplayName("CE: la ficha de baja se conserva y sigue existiendo, pero no sale entre las activas")
        void bajaConservaLaFicha() {
            // Preparar
            repositorio.darDeAlta(ficha("PAC-2", "00000001R", "Luis", "Alonso"));
            // Ejecutar
            repositorio.darDeBaja(new BajaPaciente("PAC-1", HOY, "  Traslado a otra comunidad  "));
            // Comprobar
            assertAll(
                    () -> assertEquals(List.of("PAC-2"),
                            repositorio.buscarActivas().stream().map(FichaPaciente::idPaciente).toList()),
                    () -> assertEquals(List.of("PAC-2", "PAC-1"),
                            repositorio.buscarTodas().stream().map(FichaPaciente::idPaciente).toList()),
                    () -> assertTrue(repositorio.existePaciente("PAC-1")),
                    () -> assertTrue(repositorio.esPacienteDelMedico("PAC-1", "MED-1")),
                    () -> assertEquals("Zamora", repositorio.buscarPorId("PAC-1").orElseThrow().apellidos()),
                    () -> assertEquals(new BajaPaciente("PAC-1", HOY, "Traslado a otra comunidad"),
                            repositorio.buscarBaja("PAC-1").orElseThrow()),
                    () -> assertEquals(Optional.empty(), repositorio.buscarBaja("PAC-2")),
                    () -> assertEquals(Optional.empty(), repositorio.buscarBaja(null)));
        }

        @Test
        @DisplayName("ERR: no da de baja a quien no existe ni dos veces al mismo, y no cambia la baja")
        void bajaNoValida() {
            // Preparar
            repositorio.darDeBaja(new BajaPaciente("PAC-1", HOY, "Primera"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> repositorio.darDeBaja(new BajaPaciente("PAC-9", HOY, "Motivo"))),
                    () -> assertThrows(IllegalStateException.class,
                            () -> repositorio.darDeBaja(new BajaPaciente("PAC-1", HOY.plusDays(1), "Segunda"))),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.darDeBaja(null)));
            assertEquals("Primera", repositorio.buscarBaja("PAC-1").orElseThrow().motivo());
        }

        @Test
        @DisplayName("ERR: la ficha de baja no se modifica y su DNI/NIE no se puede volver a dar de alta")
        void fichaDeBajaBloqueada() {
            // Preparar
            repositorio.darDeBaja(new BajaPaciente("PAC-1", HOY, "Fallecimiento"));
            // Ejecutar
            IllegalStateException modificar = assertThrows(IllegalStateException.class,
                    () -> repositorio.modificar(ficha("PAC-1", "00000000T", "Otra", "Zamora")));
            IllegalStateException alta = assertThrows(IllegalStateException.class,
                    () -> repositorio.darDeAlta(ficha("PAC-2", "00000000T", "Ana", "Zamora")));
            // Comprobar
            assertAll(
                    () -> assertTrue(modificar.getMessage().contains("dado de baja")),
                    () -> assertTrue(alta.getMessage().contains("dado de baja")),
                    () -> assertEquals("Ana", repositorio.buscarPorId("PAC-1").orElseThrow().nombre()),
                    () -> assertEquals(1, repositorio.buscarTodas().size()));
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
                        repositorio.darDeBaja(new BajaPaciente("PAC-1", HOY, motivo));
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
                    () -> assertTrue(repositorio.buscarActivas().isEmpty()));
        }

        @Test
        @DisplayName("ERR: el listado de activas no se puede modificar")
        void activasInmutable() {
            // Ejecutar y comprobar
            assertThrows(UnsupportedOperationException.class, () -> repositorio.buscarActivas().clear());
        }
    }

    @Test
    @DisplayName("ERR: una ficha necesita identificador, documento, nombre, apellidos y fecha de nacimiento")
    void fichaIncompleta() {
        // Preparar
        DocumentoIdentidad documento = new DocumentoIdentidad("12345678Z");
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new FichaPaciente(null, documento, "A", "B", NACIMIENTO, "", "")),
                () -> assertThrows(NullPointerException.class, () -> new FichaPaciente("P", null, "A", "B", NACIMIENTO, "", "")),
                () -> assertThrows(NullPointerException.class, () -> new FichaPaciente("P", documento, null, "B", NACIMIENTO, "", "")),
                () -> assertThrows(NullPointerException.class, () -> new FichaPaciente("P", documento, "A", null, NACIMIENTO, "", "")),
                () -> assertThrows(NullPointerException.class, () -> new FichaPaciente("P", documento, "A", "B", null, "", "")),
                () -> assertEquals("", new FichaPaciente("P", documento, "A", "B", NACIMIENTO, null, null).telefono()));
    }
}
