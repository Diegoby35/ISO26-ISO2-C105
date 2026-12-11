package es.uclm.esi.iso2.servidor.incidencia;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests del modelo de las incidencias de los pacientes y de su registro en memoria (CU08, D-53). */
@DisplayName("CU08 - Incidencias de los pacientes y su registro en memoria")
class IncidenciaPacienteRepositoryEnMemoriaTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 11, 10, 0);

    private final IncidenciaPacienteRepositoryEnMemoria registro = new IncidenciaPacienteRepositoryEnMemoria();

    private static IncidenciaPaciente abierta(String id, String paciente, LocalDateTime cuando) {
        return IncidenciaPaciente.abierta(id, paciente, "C-1", TipoIncidenciaPaciente.OTRA, "D", cuando);
    }

    @Nested
    @DisplayName("Modelo")
    class Modelo {

        @Test
        @DisplayName("ERR: una incidencia abierta no puede tener datos de cierre, ni una cerrada le pueden faltar")
        void coherencia() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.ABIERTA, null, "R", null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.ABIERTA, "A", null, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.ABIERTA, null, null, AHORA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.CERRADA, null, "R", AHORA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.CERRADA, "A", null, AHORA)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new IncidenciaPaciente("I", "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA, EstadoIncidencia.CERRADA, "A", "R", null)),
                    () -> assertThrows(NullPointerException.class, () -> IncidenciaPaciente.abierta(null, "P", "C",
                            TipoIncidenciaPaciente.OTRA, "D", AHORA)));
        }

        @Test
        @DisplayName("CE: cerrar conserva los datos de la incidencia y añade los de cierre; cerrarla otra vez falla")
        void cerrar() {
            // Preparar
            IncidenciaPaciente incidencia = abierta("I-1", "P", AHORA);
            // Ejecutar
            IncidenciaPaciente cerrada = incidencia.cerrar("A", "R", AHORA.plusHours(1));
            // Comprobar
            assertAll(
                    () -> assertEquals(EstadoIncidencia.CERRADA, cerrada.estado()),
                    () -> assertEquals(incidencia.descripcion(), cerrada.descripcion()),
                    () -> assertEquals("R", cerrada.respuesta()),
                    () -> assertThrows(IllegalStateException.class, () -> cerrada.cerrar("A", "R", AHORA)),
                    () -> assertEquals("Abierta", EstadoIncidencia.ABIERTA.etiqueta()),
                    () -> assertEquals("Retraso o espera", TipoIncidenciaPaciente.RETRASO.etiqueta()));
        }
    }

    @Nested
    @DisplayName("Registro")
    class Registro {

        @Test
        @DisplayName("CE: ordena las del paciente de la más reciente a la más antigua, las abiertas al revés y las cerradas por cierre")
        void orden() {
            // Preparar
            registro.anadir(abierta("I-1", "P", AHORA.minusDays(3)));
            registro.anadir(abierta("I-2", "P", AHORA.minusDays(1)));
            registro.anadir(abierta("I-3", "OTRO", AHORA.minusDays(2)));
            registro.anadir(abierta("I-4", "P", AHORA.minusDays(4)).cerrar("A", "R", AHORA.minusDays(3)));
            registro.anadir(abierta("I-5", "P", AHORA.minusDays(5)).cerrar("A", "R", AHORA.minusDays(1)));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of("I-2", "I-1", "I-4", "I-5"), ids(registro.buscarPorPaciente(" P "))),
                    () -> assertEquals(List.of("I-1", "I-3", "I-2"), ids(registro.buscarAbiertas())),
                    () -> assertEquals(List.of("I-5", "I-4"), ids(registro.buscarCerradas())));
        }

        @Test
        @DisplayName("ERR: no admite dos con el mismo identificador ni actualizar una que no existe")
        void altaYActualizacion() {
            // Preparar
            registro.anadir(abierta("I-1", "P", AHORA));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class, () -> registro.anadir(abierta("I-1", "P", AHORA))),
                    () -> assertThrows(IllegalArgumentException.class,
                            () -> registro.actualizar(abierta("I-NO", "P", AHORA))),
                    () -> assertThrows(NullPointerException.class, () -> registro.anadir(null)),
                    () -> assertThrows(NullPointerException.class, () -> registro.actualizar(null)),
                    () -> assertEquals(EstadoIncidencia.CERRADA, registro.actualizar(
                            abierta("I-1", "P", AHORA).cerrar("A", "R", AHORA)).estado()),
                    () -> assertEquals(EstadoIncidencia.CERRADA, registro.buscarPorId(" I-1 ").orElseThrow().estado()));
        }

        @ParameterizedTest(name = "paciente «{0}»")
        @NullSource
        @ValueSource(strings = {"", "  "})
        @DisplayName("ERR: buscar sin identificador devuelve vacío")
        void sinIdentificador(String id) {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(registro.buscarPorPaciente(id).isEmpty()),
                    () -> assertTrue(registro.buscarPorId(id).isEmpty()));
        }

        @Test
        @DisplayName("CE: un identificador de envío solo se reserva una vez, y liberado se puede volver a usar")
        void claves() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(registro.reservarClaveEnvio("K")),
                    () -> assertFalse(registro.reservarClaveEnvio(" K ")),
                    () -> assertFalse(registro.reservarClaveEnvio(null)),
                    () -> assertFalse(registro.reservarClaveEnvio(" ")),
                    () -> {
                        registro.liberarClaveEnvio(" K ");
                        registro.liberarClaveEnvio(null);
                        assertTrue(registro.reservarClaveEnvio("K"));
                    });
        }
    }

    private static List<String> ids(List<IncidenciaPaciente> lista) {
        return lista.stream().map(IncidenciaPaciente::id).toList();
    }
}
