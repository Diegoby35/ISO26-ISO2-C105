package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests de la baja lógica de un paciente (CU24). */
@DisplayName("CU24 - Baja de un paciente (entidad)")
class BajaPacienteTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 7);

    @Test
    @DisplayName("CE: guarda el motivo sin espacios al principio ni al final")
    void motivoLimpio() {
        // Ejecutar
        BajaPaciente baja = new BajaPaciente("PAC-1", HOY, "  Traslado  ");
        // Comprobar
        assertEquals("Traslado", baja.motivo());
    }

    @Test
    @DisplayName("VL: el motivo admite 500 caracteres, pero no 501")
    void longitudDelMotivo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals(500, new BajaPaciente("PAC-1", HOY, "a".repeat(500)).motivo().length()),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> new BajaPaciente("PAC-1", HOY, "a".repeat(501))));
    }

    @ParameterizedTest(name = "motivo \"{0}\"")
    @ValueSource(strings = {"", "   "})
    @DisplayName("ERR: el motivo no puede estar vacío")
    void motivoVacio(String motivo) {
        // Ejecutar y comprobar
        assertThrows(IllegalArgumentException.class, () -> new BajaPaciente("PAC-1", HOY, motivo));
    }

    @Test
    @DisplayName("ERR: el paciente, la fecha y el motivo son obligatorios")
    void obligatorios() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(NullPointerException.class, () -> new BajaPaciente(null, HOY, "Motivo")),
                () -> assertThrows(NullPointerException.class, () -> new BajaPaciente("PAC-1", null, "Motivo")),
                () -> assertThrows(NullPointerException.class, () -> new BajaPaciente("PAC-1", HOY, null)));
    }
}
