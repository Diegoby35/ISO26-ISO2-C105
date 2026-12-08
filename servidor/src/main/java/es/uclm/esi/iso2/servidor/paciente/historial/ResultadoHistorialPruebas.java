package es.uclm.esi.iso2.servidor.paciente.historial;

import java.util.List;
import java.util.Objects;

/**
 * Historial de pruebas realizadas de un paciente (CU07), ordenado de la más reciente a la más antigua.
 *
 * @param idPaciente paciente del historial
 * @param pruebas    pruebas realizadas; lista vacía si no tiene ninguna
 */
public record ResultadoHistorialPruebas(String idPaciente, List<ResultadoPruebaRealizada> pruebas) {

    public ResultadoHistorialPruebas {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        pruebas = List.copyOf(pruebas);
    }
}
