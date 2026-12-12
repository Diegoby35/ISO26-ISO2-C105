package es.uclm.esi.iso2.servidor.paciente.seguimiento;

import java.util.List;
import java.util.Objects;

/**
 * Plan de seguimiento de un paciente (CU10, D-44): primero los seguimientos activos y después los finalizados.
 *
 * @param idPaciente   paciente del plan
 * @param seguimientos pruebas de seguimiento; lista vacía si no tiene ninguna
 */
public record ResultadoPlanSeguimiento(String idPaciente, List<ResultadoSeguimiento> seguimientos) {

    public ResultadoPlanSeguimiento {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        seguimientos = List.copyOf(seguimientos);
    }
}
