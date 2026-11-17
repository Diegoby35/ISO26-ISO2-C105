package es.uclm.esi.iso2.servidor.paciente;

import java.util.Map;
import java.util.Set;

/**
 * Registro de pacientes simulado, en lugar de la integración con admisión / HCE (D-04).
 * Asocia cada paciente con los médicos que lo tienen a cargo (D-11).
 */
public class RegistroPacientesEnMemoria implements IRegistroPacientes {

    private final Map<String, Set<String>> medicosDePaciente;

    /** @param medicosDePaciente para cada id de paciente, los ids de los médicos que lo tienen a cargo */
    public RegistroPacientesEnMemoria(Map<String, Set<String>> medicosDePaciente) {
        this.medicosDePaciente = Map.copyOf(medicosDePaciente);
    }

    @Override
    public boolean existePaciente(String idPaciente) {
        return idPaciente != null && medicosDePaciente.containsKey(idPaciente);
    }

    @Override
    public boolean esPacienteDelMedico(String idPaciente, String idMedico) {
        return existePaciente(idPaciente) && idMedico != null
                && medicosDePaciente.get(idPaciente).contains(idMedico);
    }
}
