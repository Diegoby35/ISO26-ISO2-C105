package es.uclm.esi.iso2.servidor.cancelacion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Registro de cancelaciones de citas (modelo compartido, D-30)")
class CancelacionRepositoryEnMemoriaTest {

    private static final LocalDateTime HOY = LocalDateTime.of(2026, 11, 30, 10, 0);

    private final CancelacionRepositoryEnMemoria registro = new CancelacionRepositoryEnMemoria();

    private static CancelacionCita cancelacion(String id, String cita, String paciente, LocalDateTime cuando) {
        return new CancelacionCita(id, cita, paciente, HOY.plusDays(3), cuando, "ADMVO-1",
                OrigenCancelacion.ADMINISTRATIVO, "Motivo");
    }

    @Nested
    @DisplayName("Modelo CancelacionCita")
    class Modelo {

        @Test
        @DisplayName("CE: quita los espacios de los textos")
        void normaliza() {
            // Ejecutar
            CancelacionCita c = new CancelacionCita(" CAN-1 ", " CITA-1 ", " PAC-1 ", HOY, HOY, " PAC-1 ",
                    OrigenCancelacion.PACIENTE, "  Me viene mal  ");
            // Comprobar
            assertAll(
                    () -> assertEquals("CAN-1", c.id()),
                    () -> assertEquals("CITA-1", c.idCita()),
                    () -> assertEquals("PAC-1", c.idUsuario()),
                    () -> assertEquals("Me viene mal", c.motivo()));
        }

        @Test
        @DisplayName("ERR: todos los campos son obligatorios")
        void obligatorios() {
            // Ejecutar y comprobar
            OrigenCancelacion o = OrigenCancelacion.ADMINISTRATIVO;
            assertAll(
                    () -> assertThrows(IllegalArgumentException.class, () -> new CancelacionCita(" ", "C", "P", HOY, HOY, "U", o, "M")),
                    () -> assertThrows(IllegalArgumentException.class, () -> new CancelacionCita("I", null, "P", HOY, HOY, "U", o, "M")),
                    () -> assertThrows(IllegalArgumentException.class, () -> new CancelacionCita("I", "C", "", HOY, HOY, "U", o, "M")),
                    () -> assertThrows(IllegalArgumentException.class, () -> new CancelacionCita("I", "C", "P", HOY, HOY, null, o, "M")),
                    () -> assertThrows(IllegalArgumentException.class, () -> new CancelacionCita("I", "C", "P", HOY, HOY, "U", o, " ")),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCita("I", "C", "P", null, HOY, "U", o, "M")),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCita("I", "C", "P", HOY, null, "U", o, "M")),
                    () -> assertThrows(NullPointerException.class, () -> new CancelacionCita("I", "C", "P", HOY, HOY, "U", null, "M")));
        }
    }

    @Nested
    @DisplayName("Repositorio en memoria")
    class Repositorio {

        @Test
        @DisplayName("CE: busca por cita y por paciente, este de la más reciente a la más antigua")
        void busquedas() {
            // Preparar
            CancelacionCita antigua = registro.anadir(cancelacion("CAN-1", "CITA-1", "PAC-1", HOY.minusDays(2)));
            CancelacionCita otra = registro.anadir(cancelacion("CAN-2", "CITA-2", "PAC-2", HOY.minusDays(1)));
            CancelacionCita reciente = registro.anadir(cancelacion("CAN-3", "CITA-3", "PAC-1", HOY));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertEquals(otra, registro.buscarPorCita(" CITA-2 ").orElseThrow()),
                    () -> assertEquals(List.of(reciente, antigua), registro.buscarPorPaciente(" PAC-1 ")),
                    () -> assertEquals(List.of(antigua, otra, reciente), registro.obtenerTodas()));
        }

        @Test
        @DisplayName("VL: búsquedas vacías, nulas o sin resultados devuelven vacío")
        void busquedasVacias() {
            // Preparar
            registro.anadir(cancelacion("CAN-1", "CITA-1", "PAC-1", HOY));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertTrue(registro.buscarPorCita(null).isEmpty()),
                    () -> assertTrue(registro.buscarPorCita(" ").isEmpty()),
                    () -> assertTrue(registro.buscarPorCita("CITA-9").isEmpty()),
                    () -> assertTrue(registro.buscarPorPaciente(null).isEmpty()),
                    () -> assertTrue(registro.buscarPorPaciente("").isEmpty()),
                    () -> assertTrue(registro.buscarPorPaciente("pac-1").isEmpty()));
        }

        @Test
        @DisplayName("ERR: no admite nulos, una cita solo se cancela una vez y la lista devuelta no se puede modificar")
        void soloAnadir() {
            // Preparar
            registro.anadir(cancelacion("CAN-1", "CITA-1", "PAC-1", HOY));
            // Ejecutar y comprobar
            assertAll(
                    () -> assertThrows(NullPointerException.class, () -> registro.anadir(null)),
                    () -> assertThrows(IllegalStateException.class,
                            () -> registro.anadir(cancelacion("CAN-2", "CITA-1", "PAC-1", HOY))),
                    () -> assertThrows(UnsupportedOperationException.class, () -> registro.obtenerTodas().clear()),
                    () -> assertEquals(1, registro.obtenerTodas().size()));
        }
    }
}
