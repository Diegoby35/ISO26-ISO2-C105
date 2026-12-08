package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("CU07 - Control de acceso simulado del paciente")
class ControlAccesoPacienteRegistradoTest {

    private final ControlAccesoPacienteRegistrado control = new ControlAccesoPacienteRegistrado(
            new RegistroPacientesEnMemoria(Map.of("PAC-1", Set.of("MED-1"))));

    @Test
    @DisplayName("CE: un usuario con ficha de paciente es paciente")
    void pacienteRegistrado() {
        // Ejecutar y comprobar
        assertTrue(control.esPaciente("PAC-1"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "PAC-99", "MED-1", "pac-1"})
    @DisplayName("ERR: vacío, desconocido, otro rol o con otras mayúsculas no es paciente")
    void noPaciente(String usuario) {
        // Ejecutar y comprobar
        assertFalse(control.esPaciente(usuario));
    }

    @Test
    @DisplayName("ERR: sin registro de pacientes no se puede crear")
    void sinRegistro() {
        // Ejecutar y comprobar
        assertThrows(NullPointerException.class, () -> new ControlAccesoPacienteRegistrado(null));
    }
}
