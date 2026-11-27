package es.uclm.esi.iso2.servidor.cita;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import es.uclm.esi.iso2.servidor.configuracion.HorarioCitacion;
import es.uclm.esi.iso2.servidor.configuracion.IParametrosCitacion;

/**
 * Tests del solapamiento de citas con una duración estándar de franja (CU25, D-26) en el repositorio en
 * memoria. Una cita ocupa 15 minutos: dos citas activas del mismo recurso solapan si
 * {@code inicioExistente < finNueva && finExistente > inicioNueva}. Clases de equivalencia, valores límite
 * (14, 15 y 16 minutos de diferencia, antes y después) y conjetura de errores (nulos, espacios, mayúsculas).
 */
@DisplayName("CU25 (D-26) - Solapamiento de citas por franjas de 15 minutos")
class SolapamientoCitasTest {

    /** Cita existente: martes 1/12/2026 a las 10:00, de PAC-1, DOC-1 y SALA-1. */
    private static final LocalDateTime DIEZ = LocalDateTime.of(2026, 12, 1, 10, 0);

    private CitaRepositoryEnMemoria repo;

    @BeforeEach
    void preparar() {
        repo = new CitaRepositoryEnMemoria();
        repo.guardar(new Cita("C-1", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", DIEZ));
    }

    @Nested
    @DisplayName("Valores límite: una franja de 15 minutos ocupa de las 10:00 a las 10:15")
    class ValoresLimite {

        @ParameterizedTest(name = "nueva cita {0} min respecto a las 10:00: solapa = {1}")
        @CsvSource({
            "-16, false", "-15, false", "-14, true",
            "0, true", "5, true",
            "14, true", "15, false", "16, false"})
        @DisplayName("S01 - (VL) Sala: solapa si la nueva empieza a menos de 15 minutos de la existente")
        void sala(int minutos, boolean solapa) {
            // Ejecutar y comprobar
            assertEquals(solapa, repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(minutos), null));
        }

        @ParameterizedTest(name = "nueva cita {0} min respecto a las 10:00: solapa = {1}")
        @CsvSource({"-15, false", "-14, true", "14, true", "15, false"})
        @DisplayName("S02 - (VL) Doctor: la misma frontera de 15 minutos")
        void doctor(int minutos, boolean solapa) {
            // Ejecutar y comprobar
            assertEquals(solapa, repo.existeConflictoDoctor("DOC-1", DIEZ.plusMinutes(minutos), null));
        }

        @ParameterizedTest(name = "nueva cita {0} min respecto a las 10:00: solapa = {1}")
        @CsvSource({"-15, false", "-14, true", "14, true", "15, false"})
        @DisplayName("S03 - (VL) Paciente: la misma frontera de 15 minutos")
        void paciente(int minutos, boolean solapa) {
            // Ejecutar y comprobar
            assertEquals(solapa, repo.existeConflictoPaciente("PAC-1", DIEZ.plusMinutes(minutos), null));
        }
    }

    @Nested
    @DisplayName("Duración indicada al comprobar")
    class Duracion {

        @Test
        @DisplayName("S04 - Con una duración de 30 minutos, a las 10:20 solapa y a las 10:30 ya no")
        void duracionExplicita() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(20), 30, null)),
                    () -> assertFalse(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(30), 30, null)),
                    () -> assertTrue(repo.existeConflictoDoctor("DOC-1", DIEZ.plusMinutes(20), 30, null)),
                    () -> assertTrue(repo.existeConflictoPaciente("PAC-1", DIEZ.plusMinutes(20), 30, null)));
        }

        @ParameterizedTest(name = "duración {0}: se usa la de los parámetros (15 min)")
        @ValueSource(ints = {0, -5})
        @DisplayName("S05 - (ERR) Una duración de 0 o negativa se sustituye por la de los parámetros")
        void duracionNoValida(int duracion) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(14), duracion, null)),
                    () -> assertFalse(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(15), duracion, null)));
        }

        @Test
        @DisplayName("S06 - La duración por defecto de los parámetros es de 15 minutos y el repositorio la usa")
        void duracionDeLosParametros() {
            // Preparar: unos parámetros con franjas de 60 minutos
            IParametrosCitacion parametros = new IParametrosCitacion() {
                @Override
                public HorarioCitacion horario() {
                    return HorarioCitacion.sinRestricciones();
                }

                @Override
                public int duracionCitaMinutos() {
                    return 60;
                }
            };
            CitaRepositoryEnMemoria conHora = new CitaRepositoryEnMemoria(parametros);
            conHora.guardar(new Cita("C-2", "PAC-2", TipoCita.CONSULTA, "DOC-2", "SALA-2", DIEZ));
            IParametrosCitacion porDefecto = HorarioCitacion::sinRestricciones;
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(15, porDefecto.duracionCitaMinutos()),
                    () -> assertTrue(conHora.existeConflictoSala("SALA-2", DIEZ.plusMinutes(59), null)),
                    () -> assertFalse(conHora.existeConflictoSala("SALA-2", DIEZ.plusMinutes(60), null)));
        }

        @Test
        @DisplayName("S07 - (ERR) El repositorio exige parámetros de citación")
        void parametrosObligatorios() {
            // Ejecutar
            NullPointerException error = assertThrows(NullPointerException.class,
                    () -> new CitaRepositoryEnMemoria(null));
            // Comprobar
            assertEquals("Los parámetros de citación no pueden ser nulos", error.getMessage());
        }
    }

    @Nested
    @DisplayName("Qué citas cuentan")
    class CitasQueCuentan {

        @ParameterizedTest(name = "cita {0}: no ocupa la franja")
        @EnumSource(value = EstadoCita.class, names = {"CANCELADA", "REALIZADA"})
        @DisplayName("S08 - Una cita cancelada o realizada no ocupa su franja")
        void citaNoActiva(EstadoCita estado) {
            // Preparar
            repo.limpiar();
            repo.guardar(new Cita("C-9", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", DIEZ, estado));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(repo.existeConflictoSala("SALA-1", DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoDoctor("DOC-1", DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoPaciente("PAC-1", DIEZ, null)));
        }

        @Test
        @DisplayName("S09 - Una cita reprogramada sigue ocupando su franja")
        void citaReprogramada() {
            // Preparar
            repo.limpiar();
            repo.guardar(new Cita("C-9", "PAC-1", TipoCita.CONSULTA, "DOC-1", "SALA-1", DIEZ, EstadoCita.REPROGRAMADA));
            // Ejecutar y comprobar
            assertTrue(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(10), null));
        }

        @Test
        @DisplayName("S10 - Al reprogramar, la propia cita no cuenta como conflicto")
        void excluirLaPropiaCita() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(repo.existeConflictoSala("SALA-1", DIEZ.plusMinutes(5), "C-1")),
                    () -> assertFalse(repo.existeConflictoDoctor("DOC-1", DIEZ.plusMinutes(5), "C-1")),
                    () -> assertFalse(repo.existeConflictoPaciente("PAC-1", DIEZ.plusMinutes(5), "C-1")));
        }

        @Test
        @DisplayName("S11 - Otro recurso a la misma hora no es conflicto")
        void otroRecurso() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(repo.existeConflictoSala("SALA-2", DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoDoctor("DOC-2", DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoPaciente("PAC-2", DIEZ, null)));
        }
    }

    @Nested
    @DisplayName("Conjetura de errores en los datos")
    class DatosRaros {

        @Test
        @DisplayName("S12 - Los identificadores se comparan sin espacios y sin distinguir mayúsculas")
        void identificadoresNormalizados() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(repo.existeConflictoSala("  sala-1 ", DIEZ, null)),
                    () -> assertTrue(repo.existeConflictoDoctor(" doc-1", DIEZ, null)),
                    () -> assertTrue(repo.existeConflictoPaciente("pac-1  ", DIEZ, null)));
        }

        @ParameterizedTest(name = "identificador [{0}]: sin conflicto")
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        @DisplayName("S13 - (ERR) Un identificador nulo, vacío o en blanco no da conflicto")
        void identificadorVacio(String id) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(repo.existeConflictoSala(id, DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoDoctor(id, DIEZ, null)),
                    () -> assertFalse(repo.existeConflictoPaciente(id, DIEZ, null)));
        }

        @Test
        @DisplayName("S14 - (ERR) Una fecha nula no da conflicto")
        void fechaNula() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertFalse(repo.existeConflictoSala("SALA-1", null, null)),
                    () -> assertFalse(repo.existeConflictoDoctor("DOC-1", null, null)),
                    () -> assertFalse(repo.existeConflictoPaciente("PAC-1", null, null)));
        }
    }

    @Nested
    @DisplayName("Búsquedas del repositorio")
    class Busquedas {

        @Test
        @DisplayName("S15 - Busca por doctor y por sala sin espacios ni mayúsculas; vacío o nulo da lista vacía")
        void buscarPorRecurso() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(1, repo.buscarPorDoctor(" doc-1 ").size()),
                    () -> assertEquals(1, repo.buscarPorSalaOEquipo("sala-1").size()),
                    () -> assertEquals(List.of(), repo.buscarPorDoctor(null)),
                    () -> assertEquals(List.of(), repo.buscarPorSalaOEquipo(" ")),
                    () -> assertEquals(List.of(), repo.buscarPorPaciente("")),
                    () -> assertTrue(repo.buscarPorId(null).isEmpty()),
                    () -> assertTrue(repo.buscarPorId("  ").isEmpty()));
        }

        @Test
        @DisplayName("S16 - obtenerTodas devuelve las citas y limpiar las borra")
        void obtenerTodasYLimpiar() {
            // Ejecutar
            int antes = repo.obtenerTodas().size();
            repo.limpiar();
            // Comprobar
            assertAll(
                    () -> assertEquals(1, antes),
                    () -> assertTrue(repo.obtenerTodas().isEmpty()));
        }
    }
}
