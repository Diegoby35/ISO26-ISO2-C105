package es.uclm.esi.iso2.servidor.administracion.pacientes;

import java.util.List;

import es.uclm.esi.iso2.servidor.paciente.FichaPaciente;

/**
 * Pacientes encontrados en una consulta del CU23, por apellidos y nombre. La lista no se puede modificar.
 *
 * @param pacientes fichas que cumplen el filtro; vacía si no hay ninguna
 */
public record ResultadoListadoPacientes(List<FichaPaciente> pacientes) {

    public ResultadoListadoPacientes {
        pacientes = List.copyOf(pacientes);
    }
}
