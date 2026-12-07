package es.uclm.esi.iso2.servidor.administracion.bajas;

import java.util.List;

/**
 * Pacientes activos que cumplen el filtro (CU24), por apellidos y nombre. La lista no se puede modificar.
 *
 * @param pacientes pacientes sin baja; vacía si no hay ninguno
 */
public record ResultadoPacientesActivos(List<ResumenPaciente> pacientes) {

    public ResultadoPacientesActivos {
        pacientes = List.copyOf(pacientes);
    }
}
