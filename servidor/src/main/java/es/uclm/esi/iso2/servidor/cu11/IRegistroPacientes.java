package es.uclm.esi.iso2.servidor.cu11;

/** Consulta de pacientes y de su relación asistencial (futura integración con admisión / HCE, D-04). */
public interface IRegistroPacientes {

    boolean existePaciente(String idPaciente);

    /** Indica si el paciente está a cargo del médico (relación asistencial registrada). */
    boolean esPacienteDelMedico(String idPaciente, String idMedico);
}
