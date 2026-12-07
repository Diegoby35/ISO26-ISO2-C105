package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests del filtro de búsqueda de las fichas de paciente que usan los listados del CU23 y del CU24. */
@DisplayName("CU23 y CU24 - Búsqueda de fichas de paciente")
class FichaPacienteTest {

    private static final FichaPaciente FICHA = new FichaPaciente("PAC-3", new DocumentoIdentidad("X0000000T"),
            "Sofía", "Ejemplo Tres", LocalDate.of(1990, 9, 23), "", "");

    @ParameterizedTest(name = "filtro \"{0}\"")
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("CE: sin filtro coincide cualquier ficha")
    void sinFiltro(String filtro) {
        // Ejecutar y comprobar
        assertTrue(FICHA.coincideCon(filtro));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"pac-3", "SOFÍA", "sofía ejemplo tres", " Tres ", "x-0000000-t", "0000000T"})
    @DisplayName("CE: coincide por identificador, nombre y apellidos o documento, sin distinguir mayúsculas")
    void coincide(String filtro) {
        // Ejecutar y comprobar
        assertTrue(FICHA.coincideCon(filtro));
    }

    @ParameterizedTest(name = "\"{0}\"")
    @ValueSource(strings = {"nadie", "--", "PAC-1", "Ana"})
    @DisplayName("ERR: no coincide con un texto que no está en la ficha")
    void noCoincide(String filtro) {
        // Ejecutar y comprobar
        assertFalse(FICHA.coincideCon(filtro));
    }
}
