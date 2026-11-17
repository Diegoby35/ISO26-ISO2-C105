package es.uclm.esi.iso2.servidor.paciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Repositorio compartido de pacientes")
class PacienteRepositoryEnMemoriaTest {

    @Test
    @DisplayName("La ficha y las relaciones asistenciales se conservan al actualizar")
    void fichaYRelacionesCompartidas() {
        // Preparar
        PacienteRepositoryEnMemoria repositorio =
                new PacienteRepositoryEnMemoria(Map.of("PAC-1", Set.of("MED-1")));
        FichaPaciente ficha = new FichaPaciente(
                "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", "");
        repositorio.darAlta(ficha);

        // Ejecutar
        repositorio.actualizar(new FichaPaciente(
                "PAC-1", "00000000T", "Ana María", "Ejemplo", LocalDate.of(1980, 1, 1), "", ""));

        // Comprobar
        assertEquals("Ana María", repositorio.buscarPorId("PAC-1").orElseThrow().nombre());
        assertEquals("PAC-1", repositorio.buscarPorDocumentoIdentidad("00000000t").orElseThrow().idPaciente());
        assertTrue(repositorio.esPacienteDelMedico("PAC-1", "MED-1"));
    }

    @Test
    @DisplayName("No admite documentos duplicados ni actualizaciones de fichas inexistentes")
    void identidadUnica() {
        // Preparar
        PacienteRepositoryEnMemoria repositorio = new PacienteRepositoryEnMemoria(Map.of());
        repositorio.darAlta(new FichaPaciente(
                "PAC-1", "00000000T", "Ana", "Ejemplo", LocalDate.of(1980, 1, 1), "", ""));

        // Ejecutar y comprobar
        assertThrows(IllegalStateException.class, () -> repositorio.darAlta(new FichaPaciente(
                "PAC-2", "00000000T", "Otra", "Persona", LocalDate.of(1985, 1, 1), "", "")));
        assertThrows(IllegalArgumentException.class, () -> repositorio.actualizar(new FichaPaciente(
                "PAC-2", "00000001R", "Otra", "Persona", LocalDate.of(1985, 1, 1), "", "")));
        assertFalse(repositorio.existePaciente("PAC-2"));
    }
}
