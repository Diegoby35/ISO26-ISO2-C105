package es.uclm.esi.iso2.servidor.paciente.incidencias;

import java.util.List;
import java.util.Objects;

/**
 * Lo que ve el paciente en el CU08: sus citas, sus incidencias y el identificador de envío del formulario.
 *
 * @param idPaciente  paciente
 * @param citas       sus citas, de la más reciente a la más antigua
 * @param incidencias sus incidencias, de la más reciente a la más antigua
 * @param claveEnvio  identificador de envío nuevo para el formulario (D-35, D-53)
 */
public record ResultadoIncidenciasPaciente(
        String idPaciente,
        List<CitaIncidencia> citas,
        List<ResultadoIncidenciaPaciente> incidencias,
        String claveEnvio) {

    public ResultadoIncidenciasPaciente {
        Objects.requireNonNull(idPaciente, "El paciente es obligatorio");
        citas = List.copyOf(citas);
        incidencias = List.copyOf(incidencias);
        Objects.requireNonNull(claveEnvio, "El identificador de envío es obligatorio");
    }
}
