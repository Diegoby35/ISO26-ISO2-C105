package es.uclm.esi.iso2.servidor.auditoria;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Tests del modelo compartido de auditoría (CU35, D-22): la traza inmutable, el registro en memoria solo
 * de añadir y el punto único de registro {@link AuditoriaClinica}.
 */
@DisplayName("CU35 - Registro de accesos a datos clínicos")
class RegistroAccesosClinicosTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 23, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private AccesoClinicoRepositoryEnMemoria registro;
    private AuditoriaClinica auditoria;

    private static AccesoClinico traza(String id, String idPaciente, ResultadoAcceso resultado) {
        return new AccesoClinico(id, AHORA, "CU11", "MED-1", idPaciente, TipoRecursoClinico.SOLICITUD_PRUEBA,
                "SOL-1", OperacionClinica.CREAR, resultado);
    }

    @BeforeEach
    void setUp() {
        registro = new AccesoClinicoRepositoryEnMemoria();
        auditoria = new AuditoriaClinica(registro, RELOJ);
    }

    @Nested
    @DisplayName("CA1 - Se traza obligatoriamente cada acceso")
    class Registro {

        @Test
        @DisplayName("CE: registrar crea la traza con la hora del reloj y la añade al registro")
        void registrarAnadeLaTraza() {
            // Ejecutar
            AccesoClinico acceso = auditoria.registrar("CU25", "ADMVO-1", "PAC-1", TipoRecursoClinico.CITA, "CITA-1",
                    OperacionClinica.MODIFICAR, ResultadoAcceso.PERMITIDO);
            // Comprobar
            assertAll(
                    () -> assertEquals(AHORA, acceso.fechaHora()),
                    () -> assertTrue(acceso.id().startsWith("ACC-")),
                    () -> assertEquals("CU25", acceso.casoDeUso()),
                    () -> assertEquals(TipoRecursoClinico.CITA, acceso.recurso()),
                    () -> assertEquals(OperacionClinica.MODIFICAR, acceso.operacion()),
                    () -> assertFalse(acceso.denegado()),
                    () -> assertEquals(List.of(acceso), registro.obtenerTodas()));
        }

        @Test
        @DisplayName("ERR: sin usuario se guarda como desconocido; paciente y dato vacíos quedan a null")
        void datosVaciosDeLaTraza() {
            // Ejecutar
            AccesoClinico acceso = auditoria.registrar("CU14", " ", "  ", TipoRecursoClinico.SOLICITUD_PRUEBA, "",
                    OperacionClinica.CONSULTAR, ResultadoAcceso.DENEGADO);
            // Comprobar
            assertAll(
                    () -> assertEquals(AccesoClinico.USUARIO_DESCONOCIDO, acceso.idUsuario()),
                    () -> assertNull(acceso.idPaciente()),
                    () -> assertNull(acceso.idRecurso()),
                    () -> assertTrue(acceso.denegado()));
        }

        @Test
        @DisplayName("ERR: la traza exige caso de uso, recurso, operación y resultado")
        void camposObligatorios() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> auditoria.registrar(null, "U", "P",
                            TipoRecursoClinico.CITA, "C", OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO)),
                    () -> assertThrows(NullPointerException.class, () -> auditoria.registrar("CU25", "U", "P",
                            null, "C", OperacionClinica.CREAR, ResultadoAcceso.PERMITIDO)),
                    () -> assertThrows(NullPointerException.class, () -> auditoria.registrar("CU25", "U", "P",
                            TipoRecursoClinico.CITA, "C", null, ResultadoAcceso.PERMITIDO)),
                    () -> assertThrows(NullPointerException.class, () -> auditoria.registrar("CU25", "U", "P",
                            TipoRecursoClinico.CITA, "C", OperacionClinica.CREAR, null)),
                    () -> assertThrows(NullPointerException.class, () -> new AuditoriaClinica(null, RELOJ)),
                    () -> assertThrows(NullPointerException.class, () -> new AuditoriaClinica(registro, null)),
                    () -> assertTrue(registro.obtenerTodas().isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA2 - Se pueden consultar los accesos de un paciente concreto")
    class ConsultaPorPaciente {

        @Test
        @DisplayName("CE: busca las trazas de un paciente en orden de registro, ignorando los espacios de los extremos")
        void buscarPorPaciente() {
            // Preparar
            AccesoClinico primera = traza("A-1", "PAC-1", ResultadoAcceso.PERMITIDO);
            AccesoClinico otra = traza("A-2", "PAC-2", ResultadoAcceso.PERMITIDO);
            AccesoClinico segunda = traza("A-3", "PAC-1", ResultadoAcceso.DENEGADO);
            List.of(primera, otra, segunda).forEach(registro::anadir);
            // Ejecutar
            List<AccesoClinico> dePaciente = registro.buscarPorPaciente(" PAC-1 ");
            // Comprobar: el identificador se compara exacto, como en el resto de repositorios
            assertAll(
                    () -> assertEquals(List.of(primera, segunda), dePaciente),
                    () -> assertTrue(registro.buscarPorPaciente("pac-1").isEmpty()));
        }

        @Test
        @DisplayName("ERR: un paciente nulo, vacío o sin trazas no devuelve nada")
        void pacientesSinTrazas() {
            // Preparar
            registro.anadir(traza("A-1", "PAC-1", ResultadoAcceso.PERMITIDO));
            registro.anadir(traza("A-2", null, ResultadoAcceso.DENEGADO));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(registro.buscarPorPaciente(null).isEmpty()),
                    () -> assertTrue(registro.buscarPorPaciente(" ").isEmpty()),
                    () -> assertTrue(registro.buscarPorPaciente("PAC-99").isEmpty()));
        }
    }

    @Nested
    @DisplayName("CA3 - Trazabilidad estricta: nadie puede borrar los accesos")
    class Inmutabilidad {

        @Test
        @DisplayName("ERR: las listas devueltas no se pueden modificar")
        void listasNoModificables() {
            // Preparar
            registro.anadir(traza("A-1", "PAC-1", ResultadoAcceso.PERMITIDO));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(UnsupportedOperationException.class, () -> registro.obtenerTodas().clear()),
                    () -> assertThrows(UnsupportedOperationException.class,
                            () -> registro.buscarPorPaciente("PAC-1").remove(0)),
                    () -> assertEquals(1, registro.obtenerTodas().size()));
        }

        @Test
        @DisplayName("El contrato del registro no tiene ninguna operación para borrar ni modificar trazas")
        void contratoSoloDeAnadir() {
            // Ejecutar
            List<String> operaciones = Arrays.stream(IAccesoClinicoRepository.class.getDeclaredMethods())
                    .map(Method::getName).sorted().toList();
            // Comprobar
            assertEquals(List.of("anadir", "buscarPorPaciente", "obtenerTodas"), operaciones);
        }

        @Test
        @DisplayName("ERR: no se puede añadir una traza nula")
        void trazaNula() {
            // Ejecutar y comprobar
            assertThrows(NullPointerException.class, () -> registro.anadir(null));
        }
    }
}
