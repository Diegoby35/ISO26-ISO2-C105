package es.uclm.esi.iso2.servidor.informe;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Tests del modelo compartido de informes (D-23): reglas del ciclo de vida y repositorio en memoria. */
@DisplayName("Informe - Modelo compartido")
class InformeTest {

    private static final LocalDateTime FECHA = LocalDateTime.of(2026, 11, 20, 10, 0);

    private static Informe borrador(String id, String idCita) {
        return Informe.primerBorrador(id, idCita, "SOL-1", "PAC-1", "Hallazgos", "Conclusión", "Recomendaciones",
                "MED-1", FECHA);
    }

    @Nested
    @DisplayName("Ciclo de vida")
    class CicloDeVida {

        @Test
        @DisplayName("ERR: la versión empieza en 1 y solo un informe firmado tiene fecha de firma")
        void invariantes() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> new Informe("INF-1", "CITA-1", null,
                            null, 0, null, EstadoInforme.BORRADOR, null, null, null, "MED-1", FECHA, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new Informe("INF-1", "CITA-1", null,
                            null, 1, null, EstadoInforme.FIRMADO, null, null, null, "MED-1", FECHA, null)),
                    () -> assertThrows(IllegalArgumentException.class, () -> new Informe("INF-1", "CITA-1", null,
                            null, 1, null, EstadoInforme.BORRADOR, null, null, null, "MED-1", FECHA, FECHA)),
                    () -> assertThrows(NullPointerException.class, () -> new Informe(null, "CITA-1", null,
                            null, 1, null, EstadoInforme.BORRADOR, null, null, null, "MED-1", FECHA, null)));
        }

        @Test
        @DisplayName("ERR: un firmado no se modifica, no se firma otra vez y un borrador no se versiona")
        void reglas() {
            // Preparar
            Informe firmado = borrador("INF-1", "CITA-1").firmar("MED-1", FECHA);
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(IllegalStateException.class,
                            () -> firmado.conContenido("a", "b", "c", "MED-1", FECHA)),
                    () -> assertThrows(IllegalStateException.class, () -> firmado.firmar("MED-1", FECHA)),
                    () -> assertThrows(IllegalStateException.class,
                            () -> borrador("INF-2", "CITA-1").nuevaVersion("INF-3", "MED-1", FECHA)),
                    () -> assertTrue(firmado.firmado()));
        }

        @Test
        @DisplayName("Un borrador está completo solo con los tres apartados con texto")
        void completo() {
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(borrador("INF-1", "CITA-1").completo()),
                    () -> assertFalse(borrador("INF-1", "CITA-1").conContenido(null, "b", "c", "MED-1", FECHA).completo()),
                    () -> assertFalse(borrador("INF-1", "CITA-1").conContenido("a", " ", "c", "MED-1", FECHA).completo()),
                    () -> assertFalse(borrador("INF-1", "CITA-1").conContenido("a", "b", null, "MED-1", FECHA).completo()));
        }
    }

    @Nested
    @DisplayName("Repositorio en memoria")
    class Repositorio {

        @Test
        @DisplayName("Busca por identificador y devuelve las versiones de una cita ordenadas")
        void buscar() {
            // Preparar
            InformeRepositoryEnMemoria repositorio = new InformeRepositoryEnMemoria();
            Informe v1 = borrador("INF-1", "CITA-1").firmar("MED-1", FECHA);
            Informe v2 = v1.nuevaVersion("INF-2", "MED-1", FECHA);
            repositorio.guardar(v2);
            repositorio.guardar(v1);
            repositorio.guardar(borrador("INF-9", "CITA-9"));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(List.of(v1, v2), repositorio.buscarPorCita("CITA-1")),
                    () -> assertEquals(Optional.of(v2), repositorio.buscarPorId("INF-2")),
                    () -> assertEquals(Optional.empty(), repositorio.buscarPorId(null)),
                    () -> assertEquals(List.of(), repositorio.buscarPorCita(null)),
                    () -> assertThrows(NullPointerException.class, () -> repositorio.guardar(null)));
        }
    }
}
