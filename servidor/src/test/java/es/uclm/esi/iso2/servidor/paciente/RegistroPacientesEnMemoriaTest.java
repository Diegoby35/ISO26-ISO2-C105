package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Registro de pacientes en memoria")
class RegistroPacientesEnMemoriaTest {

    private final IRegistroPacientes registro = new RegistroPacientesEnMemoria(
            Map.of("PAC-1", Set.of("MED-1"), "PAC-3", Set.of("MED-1", "MED-2")));

    @Test
    @DisplayName("sabe qué pacientes existen")
    void existePaciente() {
        assertTrue(registro.existePaciente("PAC-1"));
        assertFalse(registro.existePaciente("PAC-99"));
        assertFalse(registro.existePaciente(null));
    }

    @Test
    @DisplayName("un paciente puede estar a cargo de varios médicos")
    void relacionAsistencial() {
        assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-1"));
        assertTrue(registro.esPacienteDelMedico("PAC-3", "MED-2"));
        assertFalse(registro.esPacienteDelMedico("PAC-1", "MED-2"));
        assertFalse(registro.esPacienteDelMedico("PAC-99", "MED-1"));
        assertFalse(registro.esPacienteDelMedico("PAC-1", null));
    }
}
