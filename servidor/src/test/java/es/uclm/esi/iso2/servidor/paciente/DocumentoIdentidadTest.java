package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests del DNI/NIE del CU23 (D-21): formato, letra de control y normalización. */
@DisplayName("CU23 - Documento de identidad")
class DocumentoIdentidadTest {

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"12345678Z", "00000000T", "99999999R", "X0000000T", "Y0000000Z", "Z0000000M"})
    @DisplayName("CE y VL: acepta DNI (incluidos el menor y el mayor) y NIE con X, Y y Z")
    void documentosValidos(String texto) {
        // Ejecutar y comprobar
        assertEquals(texto, new DocumentoIdentidad(texto).valor());
    }

    @ParameterizedTest(name = "\"{0}\" se guarda como {1}")
    @CsvSource({"12345678z,12345678Z", "' 12.345.678-Z',''", "'12345678 - z ',12345678Z", "x-0000000-t,X0000000T"})
    @DisplayName("CE: quita espacios y guiones y pasa a mayúsculas; los puntos no se admiten")
    void normaliza(String texto, String esperado) {
        // Ejecutar y comprobar
        if (esperado.isEmpty()) {
            assertThrows(IllegalArgumentException.class, () -> new DocumentoIdentidad(texto));
        } else {
            assertEquals(new DocumentoIdentidad(esperado), new DocumentoIdentidad(texto));
        }
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"12345678A", "1234567Z", "123456789Z", "12345678", "A1234567L", "X0000000R", "Y0000000T",
            "1234567ÑZ", "X000000T", "ZZZZZZZZZ"})
    @DisplayName("ERR y VL: rechaza letra incorrecta, cifras de menos o de más y formatos no válidos")
    void documentosNoValidos(String texto) {
        // Ejecutar
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new DocumentoIdentidad(texto));
        // Comprobar
        assertTrue(error.getMessage().contains("no es válido"));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "   ", "- -"})
    @DisplayName("ERR: sin documento dice que es obligatorio")
    void sinDocumento(String texto) {
        // Ejecutar
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> new DocumentoIdentidad(texto));
        // Comprobar
        assertTrue(error.getMessage().contains("obligatorio"));
    }

    @Test
    @DisplayName("CE: normalizar un texto nulo da un texto vacío")
    void normalizarNulo() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("", DocumentoIdentidad.normalizar(null)),
                () -> assertEquals("AB1", DocumentoIdentidad.normalizar(" a-b 1")));
    }
}
