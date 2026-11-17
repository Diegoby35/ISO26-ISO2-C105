package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.util.List;
import java.util.Optional;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/** Contrato del CU23 para consultar, dar de alta y modificar fichas de pacientes. */
public interface IGestionPacientesAdminService {

    List<FichaPaciente> consultarPacientes(String idUsuarioAdmin);

    Optional<FichaPaciente> consultarPaciente(String idUsuarioAdmin, String idPaciente);

    FichaPaciente darAlta(String idUsuarioAdmin, DatosFichaPaciente datos);

    FichaPaciente modificar(String idUsuarioAdmin, String idPaciente, DatosFichaPaciente datos);
}
