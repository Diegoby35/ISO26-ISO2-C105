package es.uclm.esi.iso2.servidor.administracion.pacientes;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;
import es.uclm.esi.iso2.servidor.paciente.PacienteRepositoryEnMemoria;

@DisplayName("CU23 servidor - Alta y modificación de fichas de paciente")
class GestionPacientesAdminServiceTest {

    private static final String ADMIN = "ADM-1";
    private static final LocalDate HOY = LocalDate.of(2026, 11, 17);
    private PacienteRepositoryEnMemoria repositorio;
    private GestionPacientesAdminServiceImpl servicio;

    @BeforeEach
    void setUp() {
        repositorio = new PacienteRepositoryEnMemoria(Map.of("PAC-1", Set.of("MED-1")));
        repositorio.darAlta(new FichaPaciente(
                "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", ""));
        servicio = new GestionPacientesAdminServiceImpl(
                repositorio,
                idUsuario -> ADMIN.equals(idUsuario),
                Clock.fixed(Instant.parse("2026-11-17T00:00:00Z"), ZoneOffset.UTC));
    }

    @Nested
    @DisplayName("Criterios CA1 y CA2: alta y modificación")
    class AltaYModificacion {

        @Test
        @DisplayName("Dar de alta normaliza el documento y registra una ficha consultable")
        void altaPaciente() {
            // Preparar
            DatosFichaPaciente datos = datos("00000001r", "Luis", "Nuevo", LocalDate.of(1990, 4, 12));

            // Ejecutar
            FichaPaciente paciente = servicio.darAlta(ADMIN, datos);

            // Comprobar
            assertAll(
                    () -> assertTrue(paciente.idPaciente().startsWith("PAC-")),
                    () -> assertEquals("00000001R", paciente.documentoIdentidad()),
                    () -> assertEquals(paciente, servicio.consultarPaciente(ADMIN, paciente.idPaciente()).orElseThrow()),
                    () -> assertTrue(repositorio.existePaciente(paciente.idPaciente())));
        }

        @Test
        @DisplayName("Modificar conserva el identificador y actualiza la ficha compartida")
        void modificarPaciente() {
            // Ejecutar
            FichaPaciente modificada = servicio.modificar(
                    ADMIN, "PAC-1", datos("00000002w", "Ana María", "Ejemplo", LocalDate.of(1980, 1, 1)));

            // Comprobar
            assertAll(
                    () -> assertEquals("PAC-1", modificada.idPaciente()),
                    () -> assertEquals("Ana María", repositorio.buscarPorId("PAC-1").orElseThrow().nombre()),
                    () -> assertTrue(repositorio.esPacienteDelMedico("PAC-1", "MED-1")));
        }
    }

    @Nested
    @DisplayName("Criterio CA3: autorización administrativa")
    class Autorizacion {

        @Test
        @DisplayName("Un usuario no administrativo no puede consultar, crear ni modificar fichas")
        void rechazaUsuarioNoAdministrativo() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(SecurityException.class, () -> servicio.consultarPacientes("MED-1")),
                    () -> assertThrows(SecurityException.class, () -> servicio.darAlta("MED-1", null)),
                    () -> assertThrows(SecurityException.class, () ->
                            servicio.modificar("MED-1", "PAC-1", null)));
        }
    }

    @Nested
    @DisplayName("Validación de datos e identidad")
    class Validacion {

        @Test
        @DisplayName("Rechaza DNI/NIE inválido, campos obligatorios vacíos y fechas futuras")
        void rechazaDatosInvalidos() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () ->
                            servicio.darAlta(ADMIN, datos("12345678A", "Luis", "Nuevo", HOY))),
                    () -> assertThrows(IllegalArgumentException.class, () ->
                            servicio.darAlta(ADMIN, datos("00000001R", " ", "Nuevo", HOY))),
                    () -> assertThrows(IllegalArgumentException.class, () ->
                            servicio.darAlta(ADMIN, datos("00000001R", "Luis", "Nuevo", HOY.plusDays(1)))));
        }

        @Test
        @DisplayName("Impide duplicar un documento de identidad y no permite modificar fichas inexistentes")
        void identidadUnicaYPacienteExistente() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () ->
                            servicio.darAlta(ADMIN, datos("00000000t", "Otra", "Persona", HOY))),
                    () -> assertThrows(IllegalArgumentException.class, () ->
                            servicio.modificar(ADMIN, "PAC-404",
                                    datos("00000001R", "Otra", "Persona", HOY))));

            FichaPaciente segundo = servicio.darAlta(ADMIN,
                    datos("00000001R", "Otra", "Persona", HOY));
            assertThrows(IllegalStateException.class, () ->
                    servicio.modificar(ADMIN, segundo.idPaciente(),
                            datos("00000000T", "Otra", "Persona", HOY)));
        }

        @Test
        @DisplayName("Los campos de contacto son opcionales pero se validan cuando se informan")
        void validaContactoOpcional() {
            // Ejecutar y comprobar
            FichaPaciente sinContacto = servicio.darAlta(
                    ADMIN, new DatosFichaPaciente("00000001R", "Luis", "Nuevo", HOY, null, null));
            assertAll(
                    () -> assertEquals("", sinContacto.telefono()),
                    () -> assertEquals("", sinContacto.correo()),
                    () -> assertThrows(IllegalArgumentException.class, () -> servicio.darAlta(ADMIN,
                            new DatosFichaPaciente("00000002W", "Eva", "Nueva", HOY, "x", "correo-invalido"))));
        }
    }

    private static DatosFichaPaciente datos(String documento, String nombre, String apellidos, LocalDate nacimiento) {
        return new DatosFichaPaciente(documento, nombre, apellidos, nacimiento, "", "");
    }
}
