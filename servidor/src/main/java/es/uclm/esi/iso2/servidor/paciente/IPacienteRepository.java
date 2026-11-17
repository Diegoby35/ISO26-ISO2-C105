package es.uclm.esi.iso2.servidor.paciente;

import java.util.List;
import java.util.Optional;

/** Repositorio compartido de fichas de paciente y relaciones asistenciales. */
public interface IPacienteRepository extends IRegistroPacientes {

    Optional<FichaPaciente> buscarPorId(String idPaciente);

    Optional<FichaPaciente> buscarPorDocumentoIdentidad(String documentoIdentidad);

    List<FichaPaciente> buscarTodos();

    FichaPaciente darAlta(FichaPaciente ficha);

    FichaPaciente actualizar(FichaPaciente ficha);
}
